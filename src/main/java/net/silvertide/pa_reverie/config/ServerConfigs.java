package net.silvertide.pa_reverie.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ServerConfigs {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.DoubleValue FEAST_OF_LIFE_HEALTH_PER_NUTRITION;
    public static final ModConfigSpec.DoubleValue FEAST_OF_LIFE_ABSORPTION_PER_SATURATION;
    public static final ModConfigSpec.DoubleValue FEAST_OF_LIFE_QUALITY_BONUS_PER_LEVEL;
    public static final ModConfigSpec.IntValue TIMBER_MAX_LOGS_LEVEL_1;
    public static final ModConfigSpec.IntValue TIMBER_MAX_LOGS_LEVEL_2;
    public static final ModConfigSpec.IntValue TIMBER_MAX_LOGS_LEVEL_3;
    public static final ModConfigSpec.IntValue TIMBER_COOLDOWN_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue TIMBER_COOLDOWN_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue TIMBER_COOLDOWN_SECONDS_LEVEL_3;
    public static final ModConfigSpec.IntValue TIMBER_FELL_DURATION_TICKS;
    public static final ModConfigSpec.IntValue TIMBER_DELIVER_LOGS_MIN_LEVEL;
    public static final ModConfigSpec.DoubleValue TIMBER_XP_FRACTION;
    public static final ModConfigSpec.DoubleValue TIMBER_MIN_COOLDOWN_FRACTION;
    public static final ModConfigSpec.DoubleValue FELLERS_MOMENTUM_AXE_SPEED_PER_STACK;
    public static final ModConfigSpec.IntValue SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_1;
    public static final ModConfigSpec.IntValue SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_2;
    public static final ModConfigSpec.IntValue SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_3;
    public static final ModConfigSpec.DoubleValue SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_1;
    public static final ModConfigSpec.DoubleValue SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_2;
    public static final ModConfigSpec.DoubleValue SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_3;
    public static final ModConfigSpec.IntValue SPLIT_THE_GRAIN_DELIVER_LOGS_MIN_LEVEL;
    public static final ModConfigSpec.DoubleValue KEEN_EDGE_SPARE_CHANCE_LEVEL_1;
    public static final ModConfigSpec.DoubleValue KEEN_EDGE_SPARE_CHANCE_LEVEL_2;
    public static final ModConfigSpec.DoubleValue BOUNTIFUL_CUT_CHANCE_AT_FULL_LEVEL_1;
    public static final ModConfigSpec.DoubleValue BOUNTIFUL_CUT_CHANCE_PER_STACK_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODPILE_MIN_STACKS;
    public static final ModConfigSpec.DoubleValue WOODPILE_PICKUP_RADIUS;
    public static final ModConfigSpec.IntValue WOODPILE_PICKUP_INTERVAL_TICKS;
    public static final ModConfigSpec.IntValue WOODSONG_COOLDOWN_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue WOODSONG_COOLDOWN_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODSONG_COOLDOWN_SECONDS_LEVEL_3;
    public static final ModConfigSpec.IntValue WOODSONG_BASE_RADIUS_LEVEL_1;
    public static final ModConfigSpec.IntValue WOODSONG_BASE_RADIUS_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODSONG_BASE_RADIUS_LEVEL_3;
    public static final ModConfigSpec.IntValue WOODSONG_MIN_LOGS_PER_TREE_LEVEL_1;
    public static final ModConfigSpec.IntValue WOODSONG_MIN_LOGS_PER_TREE_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODSONG_MIN_LOGS_PER_TREE_LEVEL_3;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_LOGS_PER_TREE_LEVEL_1;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_LOGS_PER_TREE_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_LOGS_PER_TREE_LEVEL_3;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_TREES_LEVEL_1;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_TREES_LEVEL_2;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_TREES_LEVEL_3;
    public static final ModConfigSpec.IntValue WOODSONG_MIN_LEAVES_PER_TREE;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_LEAVES_PER_TREE;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_BONUS_STICKS_PER_TREE;
    public static final ModConfigSpec.IntValue WOODSONG_MAX_BONUS_SAPLINGS_PER_TREE;
    public static final ModConfigSpec.DoubleValue WOODSONG_XP_FRACTION_LEVEL_1;
    public static final ModConfigSpec.DoubleValue WOODSONG_XP_FRACTION_LEVEL_2;
    public static final ModConfigSpec.DoubleValue WOODSONG_XP_FRACTION_LEVEL_3;
    public static final ModConfigSpec.DoubleValue GLINT_CHANCE_LEVEL_1;
    public static final ModConfigSpec.DoubleValue GLINT_CHANCE_LEVEL_2;
    public static final ModConfigSpec.DoubleValue GLINT_CHANCE_LEVEL_3;
    public static final ModConfigSpec.IntValue GLINT_LIFETIME_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue GLINT_LIFETIME_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue GLINT_LIFETIME_SECONDS_LEVEL_3;
    public static final ModConfigSpec.DoubleValue GLINT_HIGHER_TIER_CHANCE_LEVEL_1;
    public static final ModConfigSpec.DoubleValue GLINT_HIGHER_TIER_CHANCE_LEVEL_2;
    public static final ModConfigSpec.DoubleValue GLINT_HIGHER_TIER_CHANCE_LEVEL_3;
    public static final ModConfigSpec.IntValue GLINT_FLARE_TICKS;
    public static final ModConfigSpec.IntValue GLINT_FLARE_TIER_BONUS;
    public static final ModConfigSpec.IntValue GLINT_STRIKE_EXTRA_FORTUNE_LEVELS_PER_TIER;
    public static final ModConfigSpec.IntValue GLINT_STRIKE_MINIMUM_COUNT_PER_DROP;
    public static final ModConfigSpec.IntValue GLINT_STRIKE_EXTRA_EXPERIENCE_PER_TIER;
    public static final ModConfigSpec.DoubleValue GLINT_STRIKE_EXTRA_PMMO_XP_FRACTION_PER_TIER;
    public static final ModConfigSpec.IntValue GLINT_MAX_VEIN_SCAN_BLOCKS;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ROLLS_AT_TIER_3;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ROLLS_AT_TIER_4;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ROLLS_AT_TIER_5;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ROLLS_AT_FABLED_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ROLLS_FOR_A_FLARE;
    public static final ModConfigSpec.IntValue GLINT_BONUS_EXPERIENCE_BOTTLES_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_EXPERIENCE_BOTTLES_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_WHETSTONE_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_WHETSTONE_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_PMMO_SURGE_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_PMMO_SURGE_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_MINERS_RUSH_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_MINERS_RUSH_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ORE_BLOOM_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ORE_BLOOM_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ECHO_GLINT_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ECHO_GLINT_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_GEM_POCKET_WEIGHT;
    public static final ModConfigSpec.IntValue GLINT_BONUS_GEM_POCKET_LOWEST_TIER;
    public static final ModConfigSpec.IntValue GLINT_BONUS_MOST_EXPERIENCE_BOTTLES;
    public static final ModConfigSpec.DoubleValue GLINT_BONUS_WHETSTONE_REPAIR_FRACTION;
    public static final ModConfigSpec.DoubleValue GLINT_BONUS_PMMO_SURGE_FRACTION;
    public static final ModConfigSpec.IntValue GLINT_BONUS_MINERS_RUSH_SECONDS;
    public static final ModConfigSpec.IntValue GLINT_BONUS_MINERS_RUSH_HASTE_LEVEL;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ORE_BLOOM_RADIUS;
    public static final ModConfigSpec.IntValue GLINT_BONUS_ORE_BLOOM_BLOCKS;
    public static final ModConfigSpec.IntValue BORE_COOLDOWN_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue BORE_COOLDOWN_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue BORE_COOLDOWN_SECONDS_LEVEL_3;
    public static final ModConfigSpec.IntValue BORE_CHARGES_LEVEL_1;
    public static final ModConfigSpec.IntValue BORE_CHARGES_LEVEL_2;
    public static final ModConfigSpec.IntValue BORE_CHARGES_LEVEL_3;
    public static final ModConfigSpec.IntValue BORE_BUDGET_LEVEL_1;
    public static final ModConfigSpec.IntValue BORE_BUDGET_LEVEL_2;
    public static final ModConfigSpec.IntValue BORE_BUDGET_LEVEL_3;
    public static final ModConfigSpec.IntValue BORE_RADIUS;
    public static final ModConfigSpec.IntValue BORE_DURATION_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue BORE_DURATION_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue BORE_DURATION_SECONDS_LEVEL_3;
    public static final ModConfigSpec.DoubleValue BORE_HARDEST_BLOCK;
    public static final ModConfigSpec.IntValue SHATTER_COOLDOWN_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue SHATTER_COOLDOWN_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue SHATTER_COOLDOWN_SECONDS_LEVEL_3;
    public static final ModConfigSpec.IntValue SHATTER_CHARGES_LEVEL_1;
    public static final ModConfigSpec.IntValue SHATTER_CHARGES_LEVEL_2;
    public static final ModConfigSpec.IntValue SHATTER_CHARGES_LEVEL_3;
    public static final ModConfigSpec.IntValue SHATTER_MAX_ORES_LEVEL_1;
    public static final ModConfigSpec.IntValue SHATTER_MAX_ORES_LEVEL_2;
    public static final ModConfigSpec.IntValue SHATTER_MAX_ORES_LEVEL_3;
    public static final ModConfigSpec.IntValue SHATTER_GLINT_MAX_ORES_MULTIPLIER;
    public static final ModConfigSpec.DoubleValue SHATTER_GLINT_COOLDOWN_REFUND_FRACTION;
    public static final ModConfigSpec.IntValue SHATTER_MOST_ORES_IN_ONE_SHATTER;
    public static final ModConfigSpec.IntValue SOUNDING_COOLDOWN_SECONDS_LEVEL_1;
    public static final ModConfigSpec.IntValue SOUNDING_COOLDOWN_SECONDS_LEVEL_2;
    public static final ModConfigSpec.IntValue SOUNDING_COOLDOWN_SECONDS_LEVEL_3;
    public static final ModConfigSpec.IntValue SOUNDING_CERTAIN_RANGE_LEVEL_1;
    public static final ModConfigSpec.IntValue SOUNDING_CERTAIN_RANGE_LEVEL_2;
    public static final ModConfigSpec.IntValue SOUNDING_CERTAIN_RANGE_LEVEL_3;
    public static final ModConfigSpec.IntValue SOUNDING_OUTER_RANGE_LEVEL_1;
    public static final ModConfigSpec.IntValue SOUNDING_OUTER_RANGE_LEVEL_2;
    public static final ModConfigSpec.IntValue SOUNDING_OUTER_RANGE_LEVEL_3;
    public static final ModConfigSpec.IntValue SOUNDING_PULSES_LEVEL_1;
    public static final ModConfigSpec.IntValue SOUNDING_PULSES_LEVEL_2;
    public static final ModConfigSpec.IntValue SOUNDING_PULSES_LEVEL_3;
    public static final ModConfigSpec.DoubleValue GRIT_PER_BLOCK_DUG;
    public static final ModConfigSpec.DoubleValue EXCAVATE_GRIT_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue BACKFILL_GRIT_PER_BLOCK;
    public static final ModConfigSpec.DoubleValue BURROW_GRIT_PER_SECOND;
    public static final ModConfigSpec.DoubleValue BURROW_GRIT_PER_SECOND_IN_STONE;
    public static final ModConfigSpec.DoubleValue BURROW_GRIT_PER_SECOND_IN_DEEPSLATE;
    public static final ModConfigSpec.IntValue GROUNDSENSE_GRIT_LEVEL_1;
    public static final ModConfigSpec.IntValue GROUNDSENSE_GRIT_LEVEL_2;
    public static final ModConfigSpec.IntValue GROUNDSENSE_GRIT_LEVEL_3;
    public static final ModConfigSpec.DoubleValue GRIT_SURVEY_BONUS_PER_BLOCK_DUG;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_FEWEST_BLOCKS_FOR_FINDS;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_MOST_BLOCKS_LEVEL_1;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_MOST_BLOCKS_LEVEL_2;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_MOST_BLOCKS_LEVEL_3;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_1;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_2;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_3;
    public static final ModConfigSpec.IntValue GRIT_SURVEY_MOST_BLOCKS_AWAY;
    public static final ModConfigSpec.DoubleValue GRIT_SURVEY_FIND_CHANCE;
    public static final ModConfigSpec.DoubleValue GRIT_SURVEY_JACKPOT_CHANCE;
    public static final ModConfigSpec.IntValue GRIT_LOOSE_EARTH_SECONDS;
    public static final ModConfigSpec.IntValue GRIT_CAVE_IN_MOST_BLOCKS;
    public static final ModConfigSpec.DoubleValue GRIT_CRUMBLED_BLOCK_XP_FRACTION;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_1;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_2;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_3;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_1;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_2;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_3;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_1;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_2;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_3;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_1;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_2;
    public static final ModConfigSpec.IntValue HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_3;
    public static final ModConfigSpec.IntValue SHATTER_CHARGE_TICKS;

    static {
        BUILDER.push("Player Abilities Reverie - Feast of Life");

        BUILDER.comment("Health restored per point of the eaten food's nutrition. Final heal = nutrition x this x level potency x quality bonus, then scaled by ability power.");
        FEAST_OF_LIFE_HEALTH_PER_NUTRITION = BUILDER.defineInRange("feastOfLifeHealthPerNutrition", 1.0, 0.0, 100.0);

        BUILDER.comment("Absorption granted per point of the eaten food's saturation modifier. Final absorption = saturation x this x level potency x quality bonus, then scaled by ability power.");
        FEAST_OF_LIFE_ABSORPTION_PER_SATURATION = BUILDER.defineInRange("feastOfLifeAbsorptionPerSaturation", 3.0, 0.0, 100.0);

        BUILDER.comment("Per-quality-tier bonus from Quality API. Multiplier = 1 + (quality tier level x this), applied to both heal and absorption.");
        FEAST_OF_LIFE_QUALITY_BONUS_PER_LEVEL = BUILDER.defineInRange("feastOfLifeQualityBonusPerLevel", 0.25, 0.0, 10.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Felling Blow");

        BUILDER.comment("Largest tree, in logs, that Felling Blow will fell at each ability level. A bigger tree is refused.");
        TIMBER_MAX_LOGS_LEVEL_1 = BUILDER.defineInRange("timberMaxLogsLevel1", 32, 1, 4096);
        TIMBER_MAX_LOGS_LEVEL_2 = BUILDER.defineInRange("timberMaxLogsLevel2", 48, 1, 4096);
        TIMBER_MAX_LOGS_LEVEL_3 = BUILDER.defineInRange("timberMaxLogsLevel3", 64, 1, 4096);

        BUILDER.comment("Felling Blow cooldown in seconds at each ability level, for a tree exactly as large as timberMaxLogs at that level. A smaller tree gets a shorter cooldown (see timberMinCooldownFraction). A larger tree, reachable through pa_reverie:felling_blow_extra_logs, gets the full cooldown.");
        TIMBER_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("timberCooldownSecondsLevel1", 240, 0, 86400);
        TIMBER_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("timberCooldownSecondsLevel2", 210, 0, 86400);
        TIMBER_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("timberCooldownSecondsLevel3", 180, 0, 86400);

        BUILDER.comment("Shortest a small tree's cooldown can get, as a share of the level's cooldown, from 0 to 1. 1 stops small trees from getting a shorter cooldown.");
        TIMBER_MIN_COOLDOWN_FRACTION = BUILDER.defineInRange("timberMinCooldownFraction", 0.25, 0.0, 1.0);

        BUILDER.comment("How long, in ticks, a tree takes to come down from top to bottom.");
        TIMBER_FELL_DURATION_TICKS = BUILDER.defineInRange("timberFellDurationTicks", 20, 2, 200);

        BUILDER.comment("Lowest ability level at which felled logs go straight to the player. Below it they drop where each log stood. Set to 4 to never deliver.");
        TIMBER_DELIVER_LOGS_MIN_LEVEL = BUILDER.defineInRange("timberDeliverLogsMinLevel", 3, 1, 4);

        BUILDER.comment("With Project MMO loaded, the share of the normal block-break XP each felled log grants, from 0 to 1. 1 is the same as chopping by hand, 0 grants none.");
        TIMBER_XP_FRACTION = BUILDER.defineInRange("timberXpFraction", 0.5, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Feller's Momentum");

        BUILDER.comment("Added to realmsofreverie:axe_speed for each stack of Feller's Momentum. Max stacks, hold time and decay are set per level in the ability's datapack JSON.");
        FELLERS_MOMENTUM_AXE_SPEED_PER_STACK = BUILDER.defineInRange("fellersMomentumAxeSpeedPerStack", 0.03, 0.0, 10.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Split the Grain");

        BUILDER.comment("Extra logs every chop breaks at full Feller's Momentum, at each ability level.");
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_1 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel1", 0, 0, 16);
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_2 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel2", 1, 0, 16);
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_3 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel3", 1, 0, 16);

        BUILDER.comment("Chance, from 0 to 1, that a chop at full Feller's Momentum breaks one log beyond the guaranteed ones, at each ability level.");
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_1 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel1", 0.5, 0.0, 1.0);
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_2 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel2", 0.0, 0.0, 1.0);
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_3 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel3", 0.5, 0.0, 1.0);

        BUILDER.comment("Lowest ability level at which echoed logs go straight to the player. Below it they drop where each log stood. Set to 4 to never deliver.");
        SPLIT_THE_GRAIN_DELIVER_LOGS_MIN_LEVEL = BUILDER.defineInRange("splitTheGrainDeliverLogsMinLevel", 3, 1, 4);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Keen Edge");

        BUILDER.comment("Chance, from 0 to 1, that breaking a log at full Feller's Momentum costs the axe no durability, at each ability level.");
        KEEN_EDGE_SPARE_CHANCE_LEVEL_1 = BUILDER.defineInRange("keenEdgeSpareChanceLevel1", 0.2, 0.0, 1.0);
        KEEN_EDGE_SPARE_CHANCE_LEVEL_2 = BUILDER.defineInRange("keenEdgeSpareChanceLevel2", 0.4, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Bountiful Cut");

        BUILDER.comment("Level 1: chance, from 0 to 1, that a log chopped by hand at full Feller's Momentum drops one extra copy of its drops.");
        BOUNTIFUL_CUT_CHANCE_AT_FULL_LEVEL_1 = BUILDER.defineInRange("bountifulCutChanceAtFullLevel1", 0.2, 0.0, 1.0);

        BUILDER.comment("Level 2: extra-drop chance per Feller's Momentum stack, capped at 1. Also rolls for logs split by Split the Grain, never for logs Felling Blow fells.");
        BOUNTIFUL_CUT_CHANCE_PER_STACK_LEVEL_2 = BUILDER.defineInRange("bountifulCutChancePerStackLevel2", 0.03, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Woodpile");

        BUILDER.comment("Fewest Feller's Momentum stacks at which logs chopped by hand go straight to the inventory, and (level 2) nearby pa_reverie:woodpile_pickups items are pulled in.");
        WOODPILE_MIN_STACKS = BUILDER.defineInRange("woodpileMinStacks", 5, 1, 10);

        BUILDER.comment("Level 2: radius in blocks around the player within which pa_reverie:woodpile_pickups items are pulled in.");
        WOODPILE_PICKUP_RADIUS = BUILDER.defineInRange("woodpilePickupRadius", 6.0, 0.0, 32.0);

        BUILDER.comment("Level 2: ticks between scans for nearby pa_reverie:woodpile_pickups items.");
        WOODPILE_PICKUP_INTERVAL_TICKS = BUILDER.defineInRange("woodpilePickupIntervalTicks", 10, 1, 200);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Woodsong");

        BUILDER.comment("Woodsong cooldown in seconds at each ability level.");
        WOODSONG_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("woodsongCooldownSecondsLevel1", 300, 0, 86400);
        WOODSONG_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("woodsongCooldownSecondsLevel2", 240, 0, 86400);
        WOODSONG_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("woodsongCooldownSecondsLevel3", 180, 0, 86400);

        BUILDER.comment("Woodsong scan radius in blocks at each ability level, before ability power and pa_reverie:woodsong_radius. The final radius is capped at 40.");
        WOODSONG_BASE_RADIUS_LEVEL_1 = BUILDER.defineInRange("woodsongBaseRadiusLevel1", 8, 4, 40);
        WOODSONG_BASE_RADIUS_LEVEL_2 = BUILDER.defineInRange("woodsongBaseRadiusLevel2", 14, 4, 40);
        WOODSONG_BASE_RADIUS_LEVEL_3 = BUILDER.defineInRange("woodsongBaseRadiusLevel3", 20, 4, 40);

        BUILDER.comment("Most trees one song counts at each ability level. The song reaches the nearest trees first and stops counting once it hits this.");
        WOODSONG_MAX_TREES_LEVEL_1 = BUILDER.defineInRange("woodsongMaxTreesLevel1", 12, 1, 1024);
        WOODSONG_MAX_TREES_LEVEL_2 = BUILDER.defineInRange("woodsongMaxTreesLevel2", 18, 1, 1024);
        WOODSONG_MAX_TREES_LEVEL_3 = BUILDER.defineInRange("woodsongMaxTreesLevel3", 24, 1, 1024);

        BUILDER.comment("Fewest logs each tree gives at each ability level, before pa_reverie:woodsong_yield.");
        WOODSONG_MIN_LOGS_PER_TREE_LEVEL_1 = BUILDER.defineInRange("woodsongMinLogsPerTreeLevel1", 2, 0, 64);
        WOODSONG_MIN_LOGS_PER_TREE_LEVEL_2 = BUILDER.defineInRange("woodsongMinLogsPerTreeLevel2", 3, 0, 64);
        WOODSONG_MIN_LOGS_PER_TREE_LEVEL_3 = BUILDER.defineInRange("woodsongMinLogsPerTreeLevel3", 3, 0, 64);

        BUILDER.comment("Most logs each tree gives at each ability level, before pa_reverie:woodsong_yield. A value below the minimum is treated as the minimum.");
        WOODSONG_MAX_LOGS_PER_TREE_LEVEL_1 = BUILDER.defineInRange("woodsongMaxLogsPerTreeLevel1", 4, 0, 64);
        WOODSONG_MAX_LOGS_PER_TREE_LEVEL_2 = BUILDER.defineInRange("woodsongMaxLogsPerTreeLevel2", 5, 0, 64);
        WOODSONG_MAX_LOGS_PER_TREE_LEVEL_3 = BUILDER.defineInRange("woodsongMaxLogsPerTreeLevel3", 6, 0, 64);

        BUILDER.comment("Fewest and most leaves each tree gives. A maximum below the minimum is treated as the minimum.");
        WOODSONG_MIN_LEAVES_PER_TREE = BUILDER.defineInRange("woodsongMinLeavesPerTree", 1, 0, 64);
        WOODSONG_MAX_LEAVES_PER_TREE = BUILDER.defineInRange("woodsongMaxLeavesPerTree", 3, 0, 64);

        BUILDER.comment("Most bonus sticks and saplings each tree can give. The total is rolled from 0 up to this times the number of trees.");
        WOODSONG_MAX_BONUS_STICKS_PER_TREE = BUILDER.defineInRange("woodsongMaxBonusSticksPerTree", 3, 0, 64);
        WOODSONG_MAX_BONUS_SAPLINGS_PER_TREE = BUILDER.defineInRange("woodsongMaxBonusSaplingsPerTree", 2, 0, 64);

        BUILDER.comment("With Project MMO loaded, the share of the logs' block-break XP that Woodsong grants at each ability level, from 0 to 1. 0 grants none.");
        WOODSONG_XP_FRACTION_LEVEL_1 = BUILDER.defineInRange("woodsongXpFractionLevel1", 0.6, 0.0, 1.0);
        WOODSONG_XP_FRACTION_LEVEL_2 = BUILDER.defineInRange("woodsongXpFractionLevel2", 0.8, 0.0, 1.0);
        WOODSONG_XP_FRACTION_LEVEL_3 = BUILDER.defineInRange("woodsongXpFractionLevel3", 1.0, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Glint");

        BUILDER.comment("Chance, from 0 to 1, that mining a pa_reverie:glint_ores block with a pickaxe makes another ore of its vein glint, at each ability level, before pa_reverie:glint_chance.");
        GLINT_CHANCE_LEVEL_1 = BUILDER.defineInRange("glintChanceLevel1", 0.2, 0.0, 1.0);
        GLINT_CHANCE_LEVEL_2 = BUILDER.defineInRange("glintChanceLevel2", 0.3, 0.0, 1.0);
        GLINT_CHANCE_LEVEL_3 = BUILDER.defineInRange("glintChanceLevel3", 0.35, 0.0, 1.0);

        BUILDER.comment("Seconds a glint lasts before it fades, at each ability level, before pa_reverie:glint_lifetime_seconds. At level 3 the outline shows through walls.");
        GLINT_LIFETIME_SECONDS_LEVEL_1 = BUILDER.defineInRange("glintLifetimeSecondsLevel1", 10, 1, 600);
        GLINT_LIFETIME_SECONDS_LEVEL_2 = BUILDER.defineInRange("glintLifetimeSecondsLevel2", 15, 1, 600);
        GLINT_LIFETIME_SECONDS_LEVEL_3 = BUILDER.defineInRange("glintLifetimeSecondsLevel3", 15, 1, 600);

        BUILDER.comment("Chance, from 0 to 1, that a glint rolled by the Glint ability spawns one tier higher,",
                "at each ability level, before pa_reverie:glint_tier_chance. Rolled again for each tier, up to tier 3.");
        GLINT_HIGHER_TIER_CHANCE_LEVEL_1 = BUILDER.defineInRange("glintHigherTierChanceLevel1",
                0.05, 0.0, 1.0);
        GLINT_HIGHER_TIER_CHANCE_LEVEL_2 = BUILDER.defineInRange("glintHigherTierChanceLevel2",
                0.08, 0.0, 1.0);
        GLINT_HIGHER_TIER_CHANCE_LEVEL_3 = BUILDER.defineInRange("glintHigherTierChanceLevel3",
                0.12, 0.0, 1.0);

        BUILDER.comment("Ticks a flare lasts before it settles into an ordinary glint. Flares come only from",
                "pa_reverie:glint_flare_chance.");
        GLINT_FLARE_TICKS = BUILDER.defineInRange("glintFlareTicks", 40, 1, 1200);

        BUILDER.comment("Tiers a flare counts above its own while it lasts, up to tier 5.");
        GLINT_FLARE_TIER_BONUS = BUILDER.defineInRange("glintFlareTierBonus", 2, 0, 4);

        BUILDER.comment("Fortune levels added to the pickaxe for each tier of a struck glint,",
                "when its drops are rolled.");
        GLINT_STRIKE_EXTRA_FORTUNE_LEVELS_PER_TIER = BUILDER.defineInRange("glintStrikeExtraFortuneLevelsPerTier",
                1, 0, 10);

        BUILDER.comment("Fewest items each drop of a struck ore gives, after the Fortune roll,",
                "so a strike on an ore that drops one item gives at least this many.");
        GLINT_STRIKE_MINIMUM_COUNT_PER_DROP = BUILDER.defineInRange("glintStrikeMinimumCountPerDrop", 2, 1, 64);

        BUILDER.comment("Experience a strike drops on top of the ore's own, for each tier of the struck glint.");
        GLINT_STRIKE_EXTRA_EXPERIENCE_PER_TIER = BUILDER.defineInRange("glintStrikeExtraExperiencePerTier",
                3, 0, 1000);

        BUILDER.comment("Extra Project MMO XP a strike gives for each tier of the struck glint, as a fraction",
                "of the ore's own block-break XP. 0.5 makes it one and a half times at tier 1. Ignored without Project MMO.");
        GLINT_STRIKE_EXTRA_PMMO_XP_FRACTION_PER_TIER = BUILDER.defineInRange("glintStrikeExtraPmmoXpFractionPerTier",
                0.5, 0.0, 16.0);

        BUILDER.comment("Most connected ores of the same kind scanned around a mined ore when looking for one to glint.");
        GLINT_MAX_VEIN_SCAN_BLOCKS = BUILDER.defineInRange("glintMaxVeinScanBlocks", 32, 1, 256);

        BUILDER.comment("Bonus rolls a strike gets by the tier it pays at, and extra rolls when it is struck while",
                "flaring. Each roll picks one bonus by weight from the bonuses whose lowest tier the strike reaches,",
                "so higher tiers can roll everything lower tiers can, plus more. A bonus can come up more than once.");
        GLINT_BONUS_ROLLS_AT_TIER_3 = BUILDER.defineInRange("glintBonusRollsAtTier3", 1, 0, 16);
        GLINT_BONUS_ROLLS_AT_TIER_4 = BUILDER.defineInRange("glintBonusRollsAtTier4", 1, 0, 16);
        GLINT_BONUS_ROLLS_AT_TIER_5 = BUILDER.defineInRange("glintBonusRollsAtTier5", 2, 0, 16);
        GLINT_BONUS_ROLLS_AT_FABLED_TIER = BUILDER.defineInRange("glintBonusRollsAtFabledTier", 3, 0, 16);
        GLINT_BONUS_ROLLS_FOR_A_FLARE = BUILDER.defineInRange("glintBonusRollsForAFlare", 1, 0, 16);
        BUILDER.comment("Each bonus's weight, and the lowest strike tier (1 to 6, 6 being Fabled) that can roll it.",
                "Tiers 1 and 2 only roll when struck while flaring. The Project MMO surge is skipped without Project MMO.");
        GLINT_BONUS_EXPERIENCE_BOTTLES_WEIGHT = BUILDER.defineInRange("glintBonusExperienceBottlesWeight", 30, 0, 1000);
        GLINT_BONUS_EXPERIENCE_BOTTLES_LOWEST_TIER = BUILDER.defineInRange("glintBonusExperienceBottlesLowestTier", 3, 1, 6);
        GLINT_BONUS_WHETSTONE_WEIGHT = BUILDER.defineInRange("glintBonusWhetstoneWeight", 25, 0, 1000);
        GLINT_BONUS_WHETSTONE_LOWEST_TIER = BUILDER.defineInRange("glintBonusWhetstoneLowestTier", 3, 1, 6);
        GLINT_BONUS_PMMO_SURGE_WEIGHT = BUILDER.defineInRange("glintBonusPmmoSurgeWeight", 25, 0, 1000);
        GLINT_BONUS_PMMO_SURGE_LOWEST_TIER = BUILDER.defineInRange("glintBonusPmmoSurgeLowestTier", 4, 1, 6);
        GLINT_BONUS_MINERS_RUSH_WEIGHT = BUILDER.defineInRange("glintBonusMinersRushWeight", 20, 0, 1000);
        GLINT_BONUS_MINERS_RUSH_LOWEST_TIER = BUILDER.defineInRange("glintBonusMinersRushLowestTier", 4, 1, 6);
        GLINT_BONUS_ORE_BLOOM_WEIGHT = BUILDER.defineInRange("glintBonusOreBloomWeight", 15, 0, 1000);
        GLINT_BONUS_ORE_BLOOM_LOWEST_TIER = BUILDER.defineInRange("glintBonusOreBloomLowestTier", 5, 1, 6);
        GLINT_BONUS_ECHO_GLINT_WEIGHT = BUILDER.defineInRange("glintBonusEchoGlintWeight", 15, 0, 1000);
        GLINT_BONUS_ECHO_GLINT_LOWEST_TIER = BUILDER.defineInRange("glintBonusEchoGlintLowestTier", 5, 1, 6);
        GLINT_BONUS_GEM_POCKET_WEIGHT = BUILDER.defineInRange("glintBonusGemPocketWeight", 10, 0, 1000);
        GLINT_BONUS_GEM_POCKET_LOWEST_TIER = BUILDER.defineInRange("glintBonusGemPocketLowestTier", 6, 1, 6);
        BUILDER.comment("Experience bottles: most bottles o' enchanting one bonus drops (at least 1).");
        GLINT_BONUS_MOST_EXPERIENCE_BOTTLES = BUILDER.defineInRange("glintBonusMostExperienceBottles", 3, 1, 64);
        BUILDER.comment("Whetstone: share of the pickaxe's full durability restored.");
        GLINT_BONUS_WHETSTONE_REPAIR_FRACTION = BUILDER.defineInRange("glintBonusWhetstoneRepairFraction",
                0.1, 0.0, 1.0);
        BUILDER.comment("PMMO surge: extra Project MMO XP, as a share of the ore's own block-break XP.");
        GLINT_BONUS_PMMO_SURGE_FRACTION = BUILDER.defineInRange("glintBonusPmmoSurgeFraction", 1.0, 0.0, 16.0);
        BUILDER.comment("Miner's Rush: seconds of Haste, and its level (2 is Haste II).");
        GLINT_BONUS_MINERS_RUSH_SECONDS = BUILDER.defineInRange("glintBonusMinersRushSeconds", 15, 1, 600);
        GLINT_BONUS_MINERS_RUSH_HASTE_LEVEL = BUILDER.defineInRange("glintBonusMinersRushHasteLevel", 2, 1, 5);
        BUILDER.comment("Ore bloom: turns up to this many blocks in #pa_reverie:ore_bloom_replaceable, within this",
                "radius of the struck ore, into that ore.");
        GLINT_BONUS_ORE_BLOOM_RADIUS = BUILDER.defineInRange("glintBonusOreBloomRadius", 2, 1, 8);
        GLINT_BONUS_ORE_BLOOM_BLOCKS = BUILDER.defineInRange("glintBonusOreBloomBlocks", 2, 1, 32);
        BUILDER.comment("Echo glint lights another ore of the vein at one tier below the strike. Gem pocket rolls the",
                "loot table pa_reverie:gameplay/glint_gem_pocket.");
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Bore");

        BUILDER.comment("Bore cooldown in seconds at each ability level.");
        BORE_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("boreCooldownSecondsLevel1", 180, 0, 86400);
        BORE_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("boreCooldownSecondsLevel2", 180, 0, 86400);
        BORE_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("boreCooldownSecondsLevel3", 180, 0, 86400);

        BUILDER.comment("Bore charges at each ability level.");
        BORE_CHARGES_LEVEL_1 = BUILDER.defineInRange("boreChargesLevel1", 1, 1, 10);
        BORE_CHARGES_LEVEL_2 = BUILDER.defineInRange("boreChargesLevel2", 1, 1, 10);
        BORE_CHARGES_LEVEL_3 = BUILDER.defineInRange("boreChargesLevel3", 2, 1, 10);

        BUILDER.comment("Dig budget of one bore at each ability level, before pa_reverie:bore_extra_budget.",
                "Each block costs its hardness over stone's: stone 1, deepslate 2, dirt about 0.3.");
        BORE_BUDGET_LEVEL_1 = BUILDER.defineInRange("boreBudgetLevel1", 120, 1, 4096);
        BORE_BUDGET_LEVEL_2 = BUILDER.defineInRange("boreBudgetLevel2", 200, 1, 4096);
        BORE_BUDGET_LEVEL_3 = BUILDER.defineInRange("boreBudgetLevel3", 300, 1, 4096);

        BUILDER.comment("Radius of the drill while standing, at every ability level. 1 cuts a 3 by 3 hole;",
                "pa_reverie:bore_extra_radius widens it. Crouching always cuts a 1 wide, 2 high hole.");
        BORE_RADIUS = BUILDER.defineInRange("boreRadius", 1, 0, 4);

        BUILDER.comment("How long one bore keeps drilling, in seconds, at each ability level.");
        BORE_DURATION_SECONDS_LEVEL_1 = BUILDER.defineInRange("boreDurationSecondsLevel1", 6, 1, 120);
        BORE_DURATION_SECONDS_LEVEL_2 = BUILDER.defineInRange("boreDurationSecondsLevel2", 8, 1, 120);
        BORE_DURATION_SECONDS_LEVEL_3 = BUILDER.defineInRange("boreDurationSecondsLevel3", 10, 1, 120);

        BUILDER.comment("Hardest block a bore breaks. Harder blocks are left standing. Obsidian is 50.");
        BORE_HARDEST_BLOCK = BUILDER.defineInRange("boreHardestBlock", 10.0, 0.0, 100.0);

        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Shatter");

        BUILDER.comment("Shatter cooldown in seconds at each ability level.");
        SHATTER_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("shatterCooldownSecondsLevel1", 60, 0, 86400);
        SHATTER_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("shatterCooldownSecondsLevel2", 60, 0, 86400);
        SHATTER_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("shatterCooldownSecondsLevel3", 60, 0, 86400);

        BUILDER.comment("Shatter charges at each ability level, before pa_reverie:shatter_extra_charges.");
        SHATTER_CHARGES_LEVEL_1 = BUILDER.defineInRange("shatterChargesLevel1", 1, 1, 10);
        SHATTER_CHARGES_LEVEL_2 = BUILDER.defineInRange("shatterChargesLevel2", 1, 1, 10);
        SHATTER_CHARGES_LEVEL_3 = BUILDER.defineInRange("shatterChargesLevel3", 1, 1, 10);

        BUILDER.comment("Most ores one shatter breaks at each ability level, the aimed ore included.");
        SHATTER_MAX_ORES_LEVEL_1 = BUILDER.defineInRange("shatterMaxOresLevel1", 4, 1, 256);
        SHATTER_MAX_ORES_LEVEL_2 = BUILDER.defineInRange("shatterMaxOresLevel2", 8, 1, 256);
        SHATTER_MAX_ORES_LEVEL_3 = BUILDER.defineInRange("shatterMaxOresLevel3", 16, 1, 256);

        BUILDER.comment("Shattering your own glint breaks this many times the level's most ores.");
        SHATTER_GLINT_MAX_ORES_MULTIPLIER = BUILDER.defineInRange("shatterGlintMaxOresMultiplier", 2, 1, 16);

        BUILDER.comment("Hard limit on ores in one shatter, whatever the level, glint and attributes add up to.");
        SHATTER_MOST_ORES_IN_ONE_SHATTER = BUILDER.defineInRange("shatterMostOresInOneShatter", 64, 1, 512);

        BUILDER.comment("Share of the cooldown given back after shattering your own glint. 0.5 halves it.");
        SHATTER_GLINT_COOLDOWN_REFUND_FRACTION = BUILDER.defineInRange("shatterGlintCooldownRefundFraction",
                0.5, 0.0, 1.0);

        BUILDER.comment("Ticks Shatter charges before the vein breaks. Letting go early spends nothing.");
        SHATTER_CHARGE_TICKS = BUILDER.defineInRange("shatterChargeTicks", 20, 1, 200);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Sounding");

        BUILDER.comment("Sounding cooldown in seconds at each ability level.");
        SOUNDING_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("soundingCooldownSecondsLevel1", 120, 0, 86400);
        SOUNDING_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("soundingCooldownSecondsLevel2", 120, 0, 86400);
        SOUNDING_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("soundingCooldownSecondsLevel3", 120, 0, 86400);

        BUILDER.comment("Blocks from the rung glint within which every ore of its kind is outlined, at each level,",
                "before pa_reverie:sounding_certain_range.");
        SOUNDING_CERTAIN_RANGE_LEVEL_1 = BUILDER.defineInRange("soundingCertainRangeLevel1", 8, 0, 64);
        SOUNDING_CERTAIN_RANGE_LEVEL_2 = BUILDER.defineInRange("soundingCertainRangeLevel2", 12, 0, 64);
        SOUNDING_CERTAIN_RANGE_LEVEL_3 = BUILDER.defineInRange("soundingCertainRangeLevel3", 16, 0, 64);

        BUILDER.comment("Blocks from the rung glint out to which ore may be outlined, at each level, before",
                "pa_reverie:sounding_outer_range. Past the certain range the chance falls to zero at this edge.");
        SOUNDING_OUTER_RANGE_LEVEL_1 = BUILDER.defineInRange("soundingOuterRangeLevel1", 12, 1, 64);
        SOUNDING_OUTER_RANGE_LEVEL_2 = BUILDER.defineInRange("soundingOuterRangeLevel2", 18, 1, 64);
        SOUNDING_OUTER_RANGE_LEVEL_3 = BUILDER.defineInRange("soundingOuterRangeLevel3", 24, 1, 64);

        BUILDER.comment("How many times Sounding's outlines pulse at each level. Each pulse ripples out from the glint",
                "and stays lit for 2 seconds.");
        SOUNDING_PULSES_LEVEL_1 = BUILDER.defineInRange("soundingPulsesLevel1", 1, 1, 20);
        SOUNDING_PULSES_LEVEL_2 = BUILDER.defineInRange("soundingPulsesLevel2", 2, 1, 20);
        SOUNDING_PULSES_LEVEL_3 = BUILDER.defineInRange("soundingPulsesLevel3", 3, 1, 20);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Grit");
        BUILDER.comment("Grit earned for each block in #pa_reverie:grit_blocks dug by hand with a shovel.");
        GRIT_PER_BLOCK_DUG = BUILDER.defineInRange("gritPerBlockDug", 0.25, 0.0, 64.0);
        BUILDER.comment("Grit Excavate spends for each block it digs. Levels 2 and 3 take 10% and 25% off.");
        EXCAVATE_GRIT_PER_BLOCK = BUILDER.defineInRange("excavateGritPerBlock", 0.5, 0.0, 64.0);
        BUILDER.comment("Grit Backfill spends for each block it places. Levels 2 and 3 take 20% and 40% off.");
        BACKFILL_GRIT_PER_BLOCK = BUILDER.defineInRange("backfillGritPerBlock", 0.25, 0.0, 64.0);
        BUILDER.comment("Grit Burrow spends for each second in earth, stone and deepslate.",
                "Levels 2 and 3 take 15% and 30% off, before the efficiency attributes.");
        BURROW_GRIT_PER_SECOND = BUILDER.defineInRange("burrowGritPerSecond", 6.0, 0.0, 64.0);
        BURROW_GRIT_PER_SECOND_IN_STONE = BUILDER.defineInRange("burrowGritPerSecondInStone", 10.0, 0.0, 64.0);
        BURROW_GRIT_PER_SECOND_IN_DEEPSLATE =
                BUILDER.defineInRange("burrowGritPerSecondInDeepslate", 14.0, 0.0, 64.0);
        BUILDER.comment("Grit Groundsense spends each time it is used.");
        GROUNDSENSE_GRIT_LEVEL_1 = BUILDER.defineInRange("groundsenseGritLevel1", 20, 0, 1024);
        GROUNDSENSE_GRIT_LEVEL_2 = BUILDER.defineInRange("groundsenseGritLevel2", 16, 0, 1024);
        GROUNDSENSE_GRIT_LEVEL_3 = BUILDER.defineInRange("groundsenseGritLevel3", 12, 0, 1024);
        BUILDER.comment("Clearing a survey pays this much extra Grit for each natural block of it you dug or that crumbled.");
        GRIT_SURVEY_BONUS_PER_BLOCK_DUG = BUILDER.defineInRange("gritSurveyBonusPerBlockDug", 0.25, 0.0, 64.0);
        BUILDER.comment("Fewest blocks cleared for a survey to pay a bonus.",
                "Crumbling at the end needs this many too, but counts only blocks dug by hand or crumbled.");
        GRIT_SURVEY_FEWEST_BLOCKS_FOR_BONUS = BUILDER.defineInRange("gritSurveyFewestBlocksForBonus", 16, 1, 4096);
        BUILDER.comment("Fewest natural blocks a survey must have when staked to hold buried finds.");
        GRIT_SURVEY_FEWEST_BLOCKS_FOR_FINDS = BUILDER.defineInRange("gritSurveyFewestBlocksForFinds", 24, 1, 4096);
        BUILDER.comment("The largest survey you can stake, in blocks (width x height x length), at each level.");
        GRIT_SURVEY_MOST_BLOCKS_LEVEL_1 = BUILDER.defineInRange("gritSurveyMostBlocksLevel1", 128, 1, 4096);
        GRIT_SURVEY_MOST_BLOCKS_LEVEL_2 = BUILDER.defineInRange("gritSurveyMostBlocksLevel2", 256, 1, 4096);
        GRIT_SURVEY_MOST_BLOCKS_LEVEL_3 = BUILDER.defineInRange("gritSurveyMostBlocksLevel3", 512, 1, 4096);
        BUILDER.comment("Ticks you pause between blocks while digging your own survey with a shovel, at each level.",
                "Minecraft's usual pause is 5, so 5 turns the faster digging off.");
        GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_1 = BUILDER.defineInRange("gritSurveyTicksBetweenBlocksLevel1", 5, 0, 5);
        GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_2 = BUILDER.defineInRange("gritSurveyTicksBetweenBlocksLevel2", 4, 0, 5);
        GRIT_SURVEY_TICKS_BETWEEN_BLOCKS_LEVEL_3 = BUILDER.defineInRange("gritSurveyTicksBetweenBlocksLevel3", 3, 0, 5);
        BUILDER.comment("How far, in blocks, you can go from the nearest edge of your survey before it ends.");
        GRIT_SURVEY_MOST_BLOCKS_AWAY = BUILDER.defineInRange("gritSurveyMostBlocksAway", 32, 1, 1024);
        BUILDER.comment("Chance for each natural block dug by hand in a survey to unearth something from the loot table",
                "pa_reverie:gameplay/survey_find. Finds are only handed over when the survey is finished.");
        GRIT_SURVEY_FIND_CHANCE = BUILDER.defineInRange("gritSurveyFindChance", 0.002, 0.0, 1.0);
        BUILDER.comment("Chance for each find after a survey's first to also hit a jackpot, which pays out from the loot table",
                "pa_reverie:gameplay/survey_jackpot when the survey is finished.");
        GRIT_SURVEY_JACKPOT_CHANCE = BUILDER.defineInRange("gritSurveyJackpotChance", 0.05, 0.0, 1.0);
        BUILDER.comment("Loose Earth: seconds you have to dig a loose",
                "block, and the most connected blocks that cave in when you do.");
        GRIT_LOOSE_EARTH_SECONDS = BUILDER.defineInRange("gritLooseEarthSeconds", 4, 1, 60);
        GRIT_CAVE_IN_MOST_BLOCKS = BUILDER.defineInRange("gritCaveInMostBlocks", 12, 1, 64);
        BUILDER.comment("With Project MMO loaded, the share of the normal block-break XP granted by each block that",
                "crumbles or is undermined or excavated, from 0 to 1. 1 is the same as digging by hand, 0 grants none.");
        GRIT_CRUMBLED_BLOCK_XP_FRACTION = BUILDER.defineInRange("gritCrumbledBlockXpFraction", 0.5, 0.0, 1.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Heart of the Vein");
        BUILDER.comment("How close, in blocks, an ore you mine must be to your glint to feed it, at each level.");
        HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_1 = BUILDER.defineInRange("heartOfTheVeinFeedRadiusLevel1", 4, 1, 32);
        HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_2 = BUILDER.defineInRange("heartOfTheVeinFeedRadiusLevel2", 5, 1, 32);
        HEART_OF_THE_VEIN_FEED_RADIUS_LEVEL_3 = BUILDER.defineInRange("heartOfTheVeinFeedRadiusLevel3", 6, 1, 32);
        BUILDER.comment("Ores fed to a glint to charge it one tier, at each level.");
        HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_1 = BUILDER.defineInRange("heartOfTheVeinFedOresPerTierLevel1", 3, 1, 64);
        HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_2 = BUILDER.defineInRange("heartOfTheVeinFedOresPerTierLevel2", 2, 1, 64);
        HEART_OF_THE_VEIN_FED_ORES_PER_TIER_LEVEL_3 = BUILDER.defineInRange("heartOfTheVeinFedOresPerTierLevel3", 2, 1, 64);
        BUILDER.comment("The highest tier feeding can charge a glint to, at each level. At 5, feeding a flare",
                "can also reach the Fabled tier.");
        HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_1 = BUILDER.defineInRange("heartOfTheVeinHighestTierLevel1", 3, 1, 5);
        HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_2 = BUILDER.defineInRange("heartOfTheVeinHighestTierLevel2", 4, 1, 5);
        HEART_OF_THE_VEIN_HIGHEST_TIER_LEVEL_3 = BUILDER.defineInRange("heartOfTheVeinHighestTierLevel3", 5, 1, 5);
        BUILDER.comment("Seconds each fed ore adds to the glint's life, at each level.");
        HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_1 =
                BUILDER.defineInRange("heartOfTheVeinSecondsPerFedOreLevel1", 0, 0, 60);
        HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_2 =
                BUILDER.defineInRange("heartOfTheVeinSecondsPerFedOreLevel2", 0, 0, 60);
        HEART_OF_THE_VEIN_SECONDS_PER_FED_ORE_LEVEL_3 =
                BUILDER.defineInRange("heartOfTheVeinSecondsPerFedOreLevel3", 1, 0, 60);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ServerConfigs() {
    }
}
