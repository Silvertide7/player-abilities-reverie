package net.silvertide.pa_reverie.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pa_reverie.PAReverie;

public final class ReverieAttributes {
    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(BuiltInRegistries.ATTRIBUTE, PAReverie.MOD_ID);

    public static final Holder<Attribute> MOMENTUM_HOLD_SECONDS = register("momentum_hold_seconds", 30.0);
    public static final Holder<Attribute> MOMENTUM_SURGE_CHANCE = register("momentum_surge_chance", 1.0);
    public static final Holder<Attribute> FELLING_BLOW_CHARGES = register("felling_blow_charges", 3.0);
    public static final Holder<Attribute> FELLING_BLOW_EXTRA_LOGS = register("felling_blow_extra_logs", 64.0);
    public static final Holder<Attribute> FELLING_BLOW_REFUND = register("felling_blow_refund", 10.0);
    public static final Holder<Attribute> SPLIT_THE_GRAIN_CHANCE = register("split_the_grain_chance", 1.0);
    public static final Holder<Attribute> CANOPY_LEAP_CHARGES = register("canopy_leap_charges", 3.0);
    public static final Holder<Attribute> CANOPY_LEAP_LOG_RECOVERY = register("canopy_leap_log_recovery", 10.0);
    public static final Holder<Attribute> CANOPY_LEAP_RANGE = register("canopy_leap_range", 32.0);
    public static final Holder<Attribute> WOODSONG_RADIUS = register("woodsong_radius", 24.0);
    public static final Holder<Attribute> WOODSONG_YIELD = register("woodsong_yield", 2.0);
    public static final Holder<Attribute> WOODSONG_MOMENTUM = register("woodsong_momentum", 10.0);
    public static final Holder<Attribute> WOODSONG_TREE_CAPACITY = register("woodsong_tree_capacity", 16.0);
    public static final Holder<Attribute> KEEN_EDGE_CHANCE = register("keen_edge_chance", 1.0);
    public static final Holder<Attribute> GLINT_CAPACITY = register("glint_capacity", 8.0);
    public static final Holder<Attribute> GLINT_YIELD = register("glint_yield", 8.0);
    public static final Holder<Attribute> GLINT_LIFETIME_SECONDS = register("glint_lifetime_seconds", 120.0);
    public static final Holder<Attribute> GLINT_CHANCE = register("glint_chance", 1.0);
    public static final Holder<Attribute> GLINT_TIER_CHANCE = register("glint_tier_chance", 1.0);
    public static final Holder<Attribute> GLINT_FLARE_CHANCE = register("glint_flare_chance", 1.0);
    public static final Holder<Attribute> GLINT_PITY_PER_MISS = register("glint_pity_per_miss", 1.0);

    private ReverieAttributes() {
    }

    private static Holder<Attribute> register(String id, double maxValue) {
        return ATTRIBUTES.register(id,
                () -> new RangedAttribute("attribute." + PAReverie.MOD_ID + "." + id, 0.0, 0.0, maxValue)
                        .setSyncable(true));
    }

    public static void register(IEventBus modEventBus) {
        ATTRIBUTES.register(modEventBus);
        modEventBus.addListener(ReverieAttributes::addToPlayers);
    }

    private static void addToPlayers(EntityAttributeModificationEvent event) {
        ATTRIBUTES.getEntries().forEach(attribute -> event.add(EntityType.PLAYER, attribute));
    }
}
