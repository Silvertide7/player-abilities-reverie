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
import net.silvertide.pa_reverie.registry.ReverieEffects;
import net.silvertide.player_abilities.api.AbilityAPI;
import org.slf4j.Logger;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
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

    private static final class StealthState {
        private long lastCombatTick = Long.MIN_VALUE / 2;
        private int fadeOutProgressTicks;
        private boolean stealthed;
        private int stealthedLevel;
        private boolean appliedStealthEffect;
    }

    private StealthEventHandlers() {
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
            state.stealthedLevel = level;
            refreshStealthEffect(player, state);
            applyShadowSight(player, level);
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
            enterStealth(player, state, level, stealth.sneakingSpeedBonus(level));
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        if (event.getEntity() instanceof ServerPlayer victim) {
            breakStealth(victim, true);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            StealthState attackerState = STATES.get(attacker.getUUID());
            if (attackerState != null && attackerState.stealthed
                    && isDirectMelee(event.getSource(), attacker) && isBehind(event.getEntity(), attacker)) {
                float backstabMultiplier = ReverieAbilities.STEALTH.get().backstabMultiplier(attackerState.stealthedLevel);
                event.setAmount(event.getAmount() * backstabMultiplier);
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
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        event.getEntity().removeEffect(ReverieEffects.SHADOW_SIGHT);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            breakStealth(player, false);
            STATES.remove(player.getUUID());
        }
    }

    private static boolean isInCombat(ServerPlayer player, StealthState state) {
        return player.server.getTickCount() - state.lastCombatTick < COMBAT_LOCKOUT_TICKS;
    }

    private static void enterStealth(ServerPlayer player, StealthState state, int level, float sneakingSpeedBonus) {
        state.stealthed = true;
        state.stealthedLevel = level;
        state.fadeOutProgressTicks = 0;
        refreshStealthEffect(player, state);
        applyShadowSight(player, level);
        applySneakingSpeedBonus(player, sneakingSpeedBonus);
    }

    private static void applyShadowSight(ServerPlayer player, int level) {
        int amplifier = level - 1;
        MobEffectInstance current = player.getEffect(ReverieEffects.SHADOW_SIGHT);
        if (current == null || current.getAmplifier() != amplifier) {
            player.removeEffect(ReverieEffects.SHADOW_SIGHT);
            player.addEffect(new MobEffectInstance(ReverieEffects.SHADOW_SIGHT,
                    MobEffectInstance.INFINITE_DURATION, amplifier, false, false, false));
        }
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
        StealthState state = STATES.computeIfAbsent(player.getUUID(), uuid -> new StealthState());
        if (recordCombat) {
            state.lastCombatTick = player.server.getTickCount();
        }
        state.fadeOutProgressTicks = 0;
        if (!state.stealthed) {
            return;
        }
        state.stealthed = false;
        MobEffectInstance current = player.getEffect(stealthEffect());
        if (state.appliedStealthEffect && current != null && current.getDuration() <= STEALTH_EFFECT_DURATION_TICKS) {
            player.removeEffect(stealthEffect());
        }
        state.appliedStealthEffect = false;
        player.removeEffect(ReverieEffects.SHADOW_SIGHT);
        AttributeInstance sneakingSpeed = player.getAttribute(Attributes.SNEAKING_SPEED);
        if (sneakingSpeed != null) {
            sneakingSpeed.removeModifier(SNEAKING_SPEED_MODIFIER_ID);
        }
    }

    private static void refreshStealthEffect(ServerPlayer player, StealthState state) {
        MobEffectInstance current = player.getEffect(stealthEffect());
        boolean ownEffectRunningOut = state.appliedStealthEffect && current != null
                && current.getDuration() < STEALTH_EFFECT_REFRESH_BELOW_TICKS;
        if (current == null || ownEffectRunningOut) {
            player.addEffect(new MobEffectInstance(stealthEffect(), STEALTH_EFFECT_DURATION_TICKS, 0, false, false, true));
            state.appliedStealthEffect = true;
        }
    }

    private static Holder<MobEffect> stealthEffect() {
        if (stealthEffect == null) {
            Optional<Holder.Reference<MobEffect>> relicsVanishing = BuiltInRegistries.MOB_EFFECT.getHolder(RELICS_VANISHING_ID);
            if (relicsVanishing.isPresent()) {
                stealthEffect = relicsVanishing.get();
            } else {
                LOGGER.warn("Stealth could not find mob effect {}; falling back to minecraft:invisibility", RELICS_VANISHING_ID);
                stealthEffect = MobEffects.INVISIBILITY;
            }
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
