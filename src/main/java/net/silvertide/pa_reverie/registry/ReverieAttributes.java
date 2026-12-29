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
    public static final Holder<Attribute> BORE_EXTRA_BUDGET = register("bore_extra_budget", 1024.0);
    public static final Holder<Attribute> BORE_RUBBLE_SACK = register("bore_rubble_sack", 1.0);
    public static final Holder<Attribute> BORE_STRIKE_REFUND_SECONDS = register("bore_strike_refund_seconds", 600.0);
    public static final Holder<Attribute> BORE_EXTRA_SECONDS = register("bore_extra_seconds", 60.0);
    public static final Holder<Attribute> BORE_EXTRA_RADIUS = register("bore_extra_radius", 3.0);
    public static final Holder<Attribute> BORE_DEEPSLATE_SPECIALIZATION =
            register("bore_deepslate_specialization", 1.0);
    public static final Holder<Attribute> SHATTER_EXTRA_ORES = register("shatter_extra_ores", 64.0);
    public static final Holder<Attribute> SHATTER_EXTRA_CHARGES = register("shatter_extra_charges", 8.0);
    public static final Holder<Attribute> SHATTER_AFTERSHOCK = register("shatter_aftershock", 4.0);
    public static final Holder<Attribute> SHATTER_SPLINTER_CHANCE = register("shatter_splinter_chance", 1.0);
    public static final Holder<Attribute> SHATTER_FAULT_LINE = register("shatter_fault_line", 1.0);
    public static final Holder<Attribute> SHATTER_TO_INVENTORY = register("shatter_to_inventory", 1.0);
    public static final Holder<Attribute> SOUNDING_CERTAIN_RANGE = register("sounding_certain_range", 32.0);
    public static final Holder<Attribute> SOUNDING_OUTER_RANGE = register("sounding_outer_range", 32.0);
    public static final Holder<Attribute> SOUNDING_OUTER_CHANCE = register("sounding_outer_chance", 1.0);
    public static final Holder<Attribute> HEART_OF_THE_VEIN_FEED_RADIUS =
            register("heart_of_the_vein_feed_radius", 16.0);
    public static final Holder<Attribute> HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE =
            register("heart_of_the_vein_seconds_per_fed_ore", 30.0);
    public static final Holder<Attribute> GRIT_CAPACITY = register("grit_capacity", 1024.0);
    public static final Holder<Attribute> GRIT_EARN_BONUS = register("grit_earn_bonus", 2.0);
    public static final Holder<Attribute> GRIT_FIND_CHANCE = register("grit_find_chance", 1.0);
    public static final Holder<Attribute> GRIT_FIND_RARITY = register("grit_find_rarity", 8.0);
    public static final Holder<Attribute> GRIT_LOOSE_EARTH_CHANCE = register("grit_loose_earth_chance", 1.0);
    public static final Holder<Attribute> GRIT_UNDERMINE = register("grit_undermine", 8.0);
    public static final Holder<Attribute> GRIT_CRUMBLING_FINISH = register("grit_crumbling_finish", 0.25);
    public static final Holder<Attribute> BURROW_PORPOISE = register("burrow_porpoise", 1.0);
    public static final Holder<Attribute> BURROW_MOMENTUM = register("burrow_momentum", 1.0);
    public static final Holder<Attribute> BURROW_CLEAN_ENTRY = register("burrow_clean_entry", 64.0);
    public static final Holder<Attribute> BURROW_NOSE_FOR_FINDS = register("burrow_nose_for_finds", 32.0);
    public static final Holder<Attribute> BURROW_MOLE_RUN = register("burrow_mole_run", 10.0);
    public static final Holder<Attribute> BURROW_EARTH_EFFICIENCY = register("burrow_earth_efficiency", 0.9);
    public static final Holder<Attribute> BURROW_STONE_EFFICIENCY = register("burrow_stone_efficiency", 0.9);
    public static final Holder<Attribute> BURROW_DEEPSLATE = register("burrow_deepslate", 1.0);
    public static final Holder<Attribute> GROUNDSENSE_LAVA = register("groundsense_lava", 1.0);
    public static final Holder<Attribute> GROUNDSENSE_ECHO = register("groundsense_echo", 1.0);
    public static final Holder<Attribute> GROUNDSENSE_TREMOR = register("groundsense_tremor", 1.0);
    public static final Holder<Attribute> GRIT_READ_THE_SOIL = register("grit_read_the_soil", 4.0);
    public static final Holder<Attribute> EXCAVATE_CLEAN_SWEEP = register("excavate_clean_sweep", 1.0);
    public static final Holder<Attribute> EXCAVATE_KEEN_SPADE = register("excavate_keen_spade", 1.0);
    public static final Holder<Attribute> EXCAVATE_BOULDER_BREAKER = register("excavate_boulder_breaker", 1.0);
    public static final Holder<Attribute> BACKFILL_CAUSEWAY = register("backfill_causeway", 60.0);
    public static final Holder<Attribute> BACKFILL_SOFT_LANDING = register("backfill_soft_landing", 1.0);
    public static final Holder<Attribute> BACKFILL_RESTORATION = register("backfill_restoration", 1.0);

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
