package net.silvertide.pa_reverie.event;

import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.StealthAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class StealthEventHandlers {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final ResourceLocation RELICS_VANISHING_ID = ResourceLocation.fromNamespaceAndPath("relics", "vanishing");
    private static final ResourceLocation SNEAKING_SPEED_MODIFIER_ID = PAReverie.id("stealth_sneaking_speed");
    private static final int COMBAT_LOCKOUT_TICKS = 100;
    private static final int DETECTION_INTERVAL_TICKS = 5;
    private static final int FADE_OUT_CHECK_INTERVAL_TICKS = 10;
    private static final int STEALTH_EFFECT_DURATION_TICKS = 10;
    private static final int STEALTH_EFFECT_REFRESH_BELOW_TICKS = 5;
    private static final double DETECTION_FACING_DOT_THRESHOLD = 0.5;
    private static final double BACKSTAB_BEHIND_DOT_THRESHOLD = -0.3;

    private static final Map<UUID, StealthState> STATES = new HashMap<>();
    private static Holder<MobEffect> stealthEffect;

    private StealthEventHandlers() {
    }

    private static final class StealthState {
        private long lastCombatTick = Long.MIN_VALUE / 2;
        private int fadeOutProgressTicks;
        private boolean stealthed;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        StealthAbility stealth = ReverieAbilities.STEALTH.get();
        int level = AbilityAPI.getPassiveLevel(player, stealth);
        StealthState state = STATES.get(player.getUUID());
        if (level == 0 || player.isSpectator()) {
            if (state != null) {
                state.fadeOutProgressTicks = 0;
                if (state.stealthed) {
                    breakStealth(player, true);
                }
            }
            return;
        }
        if (state == null) {
            state = new StealthState();
            STATES.put(player.getUUID(), state);
        }
        if (!player.isCrouching()) {
            if (state.stealthed) {
                breakStealth(player, false);
            }
            state.fadeOutProgressTicks = 0;
            return;
        }
        if (state.stealthed) {
            refreshStealthEffect(player);
            applySneakingSpeedBonus(player, stealth.sneakingSpeedBonus(level));
            if (player.tickCount % DETECTION_INTERVAL_TICKS == 0 && isDetectedByNearbyEnemy(player, stealth.detectionRadiusBlocks(level))) {
                breakStealth(player, true);
            }
            return;
        }
        state.fadeOutProgressTicks++;
        if (state.fadeOutProgressTicks % FADE_OUT_CHECK_INTERVAL_TICKS != 0) {
            return;
        }
        if (isInCombat(player, state) || player.level().getMaxLocalRawBrightness(player.blockPosition()) > stealth.maxLightLevel(level)) {
            state.fadeOutProgressTicks = 0;
            return;
        }
        if (state.fadeOutProgressTicks >= stealth.fadeOutTicks(level)) {
            enterStealth(player, state, stealth.sneakingSpeedBonus(level));
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) {
            breakStealth(victim, true);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            if (isStealthed(attacker) && isDirectMelee(event.getSource(), attacker) && isBehind(event.getEntity(), attacker)) {
                StealthAbility stealth = ReverieAbilities.STEALTH.get();
                event.setAmount(event.getAmount() * stealth.backstabMultiplier(AbilityAPI.getPassiveLevel(attacker, stealth)));
            }
            breakStealth(attacker, true);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            breakStealth(player, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            breakStealth(player, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            breakStealth(player, true);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            breakStealth(player, false);
            STATES.remove(player.getUUID());
        }
    }

    private static boolean isStealthed(ServerPlayer player) {
        StealthState state = STATES.get(player.getUUID());
        return state != null && state.stealthed;
    }

    private static boolean isInCombat(ServerPlayer player, StealthState state) {
        return player.server.getTickCount() - state.lastCombatTick < COMBAT_LOCKOUT_TICKS;
    }

    private static void enterStealth(ServerPlayer player, StealthState state, float sneakingSpeedBonus) {
        state.stealthed = true;
        state.fadeOutProgressTicks = 0;
        refreshStealthEffect(player);
        applySneakingSpeedBonus(player, sneakingSpeedBonus);
    }

    private static void applySneakingSpeedBonus(ServerPlayer player, float sneakingSpeedBonus) {
        AttributeInstance sneakingSpeed = player.getAttribute(Attributes.SNEAKING_SPEED);
        if (sneakingSpeed == null) {
            return;
        }
        AttributeModifier current = sneakingSpeed.getModifier(SNEAKING_SPEED_MODIFIER_ID);
        if (current == null || current.amount() != sneakingSpeedBonus) {
            sneakingSpeed.addOrUpdateTransientModifier(new AttributeModifier(
                    SNEAKING_SPEED_MODIFIER_ID, sneakingSpeedBonus, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void breakStealth(ServerPlayer player, boolean recordCombat) {
        StealthState state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        if (recordCombat) {
            state.lastCombatTick = player.server.getTickCount();
        }
        state.fadeOutProgressTicks = 0;
        if (!state.stealthed) {
            return;
        }
        state.stealthed = false;
        MobEffectInstance current = player.getEffect(stealthEffect());
        if (current != null && isAppliedByStealth(current)) {
            player.removeEffect(stealthEffect());
        }
        AttributeInstance sneakingSpeed = player.getAttribute(Attributes.SNEAKING_SPEED);
        if (sneakingSpeed != null) {
            sneakingSpeed.removeModifier(SNEAKING_SPEED_MODIFIER_ID);
        }
    }

    private static void refreshStealthEffect(ServerPlayer player) {
        MobEffectInstance current = player.getEffect(stealthEffect());
        if (current == null || current.getDuration() < STEALTH_EFFECT_REFRESH_BELOW_TICKS) {
            player.addEffect(new MobEffectInstance(stealthEffect(), STEALTH_EFFECT_DURATION_TICKS, 0, false, false, true));
        }
    }

    private static boolean isAppliedByStealth(MobEffectInstance instance) {
        return instance.getDuration() <= STEALTH_EFFECT_DURATION_TICKS && !instance.isVisible() && instance.showIcon();
    }

    private static Holder<MobEffect> stealthEffect() {
        if (stealthEffect == null) {
            stealthEffect = BuiltInRegistries.MOB_EFFECT.getHolder(RELICS_VANISHING_ID)
                    .<Holder<MobEffect>>map(holder -> holder)
                    .orElseGet(() -> {
                        LOGGER.warn("Stealth could not find mob effect {}; falling back to minecraft:invisibility", RELICS_VANISHING_ID);
                        return MobEffects.INVISIBILITY;
                    });
        }
        return stealthEffect;
    }

    private static boolean isDetectedByNearbyEnemy(ServerPlayer player, int detectionRadius) {
        double radiusSquared = (double) detectionRadius * detectionRadius;
        return !player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(detectionRadius),
                mob -> mob instanceof Enemy && mob.isAlive()
                        && mob.distanceToSqr(player) <= radiusSquared
                        && isFacing(mob, player)
                        && mob.hasLineOfSight(player)).isEmpty();
    }

    private static boolean isFacing(Mob mob, ServerPlayer player) {
        Vec3 mobToPlayer = player.getEyePosition().subtract(mob.getEyePosition()).normalize();
        return mob.getViewVector(1.0f).dot(mobToPlayer) > DETECTION_FACING_DOT_THRESHOLD;
    }

    private static boolean isDirectMelee(DamageSource source, ServerPlayer attacker) {
        return source.getDirectEntity() == attacker
                && source.is(DamageTypes.PLAYER_ATTACK);
    }

    private static boolean isBehind(LivingEntity target, ServerPlayer attacker) {
        Vec3 targetLook = target.getViewVector(1.0f).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 targetToAttacker = attacker.position().subtract(target.position()).multiply(1.0, 0.0, 1.0).normalize();
        return targetLook.dot(targetToAttacker) < BACKSTAB_BEHIND_DOT_THRESHOLD;
    }
}
