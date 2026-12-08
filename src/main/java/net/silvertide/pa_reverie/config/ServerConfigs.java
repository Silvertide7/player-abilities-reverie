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
        TIMBER_MAX_LOGS_LEVEL_1 = BUILDER.defineInRange("timberMaxLogsLevel1", 64, 1, 4096);
        TIMBER_MAX_LOGS_LEVEL_2 = BUILDER.defineInRange("timberMaxLogsLevel2", 128, 1, 4096);
        TIMBER_MAX_LOGS_LEVEL_3 = BUILDER.defineInRange("timberMaxLogsLevel3", 256, 1, 4096);

        BUILDER.comment("Felling Blow cooldown in seconds at each ability level.");
        TIMBER_COOLDOWN_SECONDS_LEVEL_1 = BUILDER.defineInRange("timberCooldownSecondsLevel1", 90, 0, 86400);
        TIMBER_COOLDOWN_SECONDS_LEVEL_2 = BUILDER.defineInRange("timberCooldownSecondsLevel2", 60, 0, 86400);
        TIMBER_COOLDOWN_SECONDS_LEVEL_3 = BUILDER.defineInRange("timberCooldownSecondsLevel3", 40, 0, 86400);

        BUILDER.comment("How far away, in blocks, a log can be targeted.");

        BUILDER.comment("How long, in ticks, a tree takes to come down from top to bottom.");
        TIMBER_FELL_DURATION_TICKS = BUILDER.defineInRange("timberFellDurationTicks", 20, 2, 200);

        BUILDER.comment("Lowest ability level at which felled logs go straight to the player. Below it they drop where each log stood. Set to 4 to never deliver.");
        TIMBER_DELIVER_LOGS_MIN_LEVEL = BUILDER.defineInRange("timberDeliverLogsMinLevel", 3, 1, 4);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Feller's Momentum");

        BUILDER.comment("Added to realmsofreverie:axe_speed for each stack of Feller's Momentum. Max stacks, hold time and decay are set per level in the ability's datapack JSON.");
        FELLERS_MOMENTUM_AXE_SPEED_PER_STACK = BUILDER.defineInRange("fellersMomentumAxeSpeedPerStack", 0.03, 0.0, 10.0);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Split the Grain");

        BUILDER.comment("Extra logs every chop breaks at full Feller's Momentum, at each ability level.");
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_1 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel1", 0, 0, 16);
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_2 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel2", 1, 0, 16);
        SPLIT_THE_GRAIN_GUARANTEED_LOGS_LEVEL_3 = BUILDER.defineInRange("splitTheGrainGuaranteedLogsLevel3", 2, 0, 16);

        BUILDER.comment("Chance, from 0 to 1, that a chop at full Feller's Momentum breaks one log beyond the guaranteed ones, at each ability level.");
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_1 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel1", 0.5, 0.0, 1.0);
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_2 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel2", 0.0, 0.0, 1.0);
        SPLIT_THE_GRAIN_BONUS_LOG_CHANCE_LEVEL_3 = BUILDER.defineInRange("splitTheGrainBonusLogChanceLevel3", 0.5, 0.0, 1.0);

        BUILDER.comment("Lowest ability level at which echoed logs go straight to the player. Below it they drop where each log stood. Set to 4 to never deliver.");
        SPLIT_THE_GRAIN_DELIVER_LOGS_MIN_LEVEL = BUILDER.defineInRange("splitTheGrainDeliverLogsMinLevel", 3, 1, 4);
        BUILDER.pop();

        BUILDER.push("Player Abilities Reverie - Keen Edge");

        BUILDER.comment("Chance, from 0 to 1, that breaking a log at full Feller's Momentum costs the axe no durability, at each ability level.");
        KEEN_EDGE_SPARE_CHANCE_LEVEL_1 = BUILDER.defineInRange("keenEdgeSpareChanceLevel1", 0.3, 0.0, 1.0);
        KEEN_EDGE_SPARE_CHANCE_LEVEL_2 = BUILDER.defineInRange("keenEdgeSpareChanceLevel2", 0.6, 0.0, 1.0);
        BUILDER.pop();
    }

    public static final ModConfigSpec SPEC = BUILDER.build();

    private ServerConfigs() {
    }
}
