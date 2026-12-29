package net.silvertide.pa_reverie.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.BackfillAbility;
import net.silvertide.pa_reverie.ability.BoreAbility;
import net.silvertide.pa_reverie.ability.BurrowAbility;
import net.silvertide.pa_reverie.ability.CaissonAbility;
import net.silvertide.pa_reverie.ability.CanopyLeapAbility;
import net.silvertide.pa_reverie.ability.ConjureFoodAbility;
import net.silvertide.pa_reverie.ability.DeepsightAbility;
import net.silvertide.pa_reverie.ability.ExcavateAbility;
import net.silvertide.pa_reverie.ability.FathomsEyeAbility;
import net.silvertide.pa_reverie.ability.FeastOfLifeAbility;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.ability.GritAbility;
import net.silvertide.pa_reverie.ability.GroundsenseAbility;
import net.silvertide.pa_reverie.ability.HeartOfTheVeinAbility;
import net.silvertide.pa_reverie.ability.HuntersMarkAbility;
import net.silvertide.pa_reverie.ability.LongReachAbility;
import net.silvertide.pa_reverie.ability.MendAbility;
import net.silvertide.pa_reverie.ability.MomentumAbility;
import net.silvertide.pa_reverie.ability.MomentumBountyAbility;
import net.silvertide.pa_reverie.ability.MomentumEchoAbility;
import net.silvertide.pa_reverie.ability.MomentumGatherAbility;
import net.silvertide.pa_reverie.ability.MomentumToolSparingAbility;
import net.silvertide.pa_reverie.ability.PeacefulReverieAbility;
import net.silvertide.pa_reverie.ability.RainDanceAbility;
import net.silvertide.pa_reverie.ability.RestfulMeditationAbility;
import net.silvertide.pa_reverie.ability.ShatterAbility;
import net.silvertide.pa_reverie.ability.ShepherdsAuraAbility;
import net.silvertide.pa_reverie.ability.SoundingAbility;
import net.silvertide.pa_reverie.ability.TimberAbility;
import net.silvertide.pa_reverie.ability.TransmuteAbility;
import net.silvertide.pa_reverie.ability.TremorSenseAbility;
import net.silvertide.pa_reverie.ability.VerdantCascadeAbility;
import net.silvertide.pa_reverie.ability.WoodsmansStrideAbility;
import net.silvertide.pa_reverie.ability.WoodsongAbility;
import net.silvertide.pa_reverie.config.ServerConfigs;
import net.silvertide.player_abilities.api.Ability;
import net.silvertide.player_abilities.api.AbilityRegistry;
import net.silvertide.player_abilities.api.AbilityResourceColors;

public final class ReverieAbilities {
    private static final DeferredRegister<Ability> ABILITIES =
            DeferredRegister.create(AbilityRegistry.ABILITY_REGISTRY_KEY, PAReverie.MOD_ID);
    private static final int WOOD_BROWN_FRAME_ARGB = 0xFF5C3A1E;
    private static final int WOOD_BROWN_FILL_ARGB = 0xFFB07A3F;
    private static final int GOLD_FILL_AT_MAX_ARGB = 0xFFFFD24A;
    private static final TagKey<Item> WOODPILE_PICKUPS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(PAReverie.MOD_ID, "woodpile_pickups"));

    public static final DeferredHolder<Ability, ConjureFoodAbility> CONJURE_FOOD =
            ABILITIES.register("conjure_food", ConjureFoodAbility::new);
    public static final DeferredHolder<Ability, DeepsightAbility> DEEPSIGHT =
            ABILITIES.register("deepsight", DeepsightAbility::new);
    public static final DeferredHolder<Ability, FathomsEyeAbility> FATHOMS_EYE =
            ABILITIES.register("fathoms_eye", FathomsEyeAbility::new);
    public static final DeferredHolder<Ability, MomentumAbility> FELLERS_MOMENTUM =
            ABILITIES.register("fellers_momentum", () -> new MomentumAbility(
                    ItemTags.AXES, BlockTags.LOGS,
                    ResourceLocation.fromNamespaceAndPath("realmsofreverie", "axe_speed"),
                    new AbilityResourceColors(WOOD_BROWN_FRAME_ARGB, WOOD_BROWN_FILL_ARGB, GOLD_FILL_AT_MAX_ARGB),
                    ServerConfigs.FELLERS_MOMENTUM_AXE_SPEED_PER_STACK::get,
                    ReverieAttributes.MOMENTUM_HOLD_SECONDS, ReverieAttributes.MOMENTUM_SURGE_CHANCE));
    public static final DeferredHolder<Ability, MomentumEchoAbility> SPLIT_THE_GRAIN =
            ABILITIES.register("split_the_grain", () -> new MomentumEchoAbility(
                    ItemTags.AXES, BlockTags.LOGS, FELLERS_MOMENTUM, ReverieAttributes.SPLIT_THE_GRAIN_CHANCE));
    public static final DeferredHolder<Ability, MomentumToolSparingAbility> KEEN_EDGE =
            ABILITIES.register("keen_edge", () -> new MomentumToolSparingAbility(
                    ItemTags.AXES, BlockTags.LOGS, FELLERS_MOMENTUM, ReverieAttributes.KEEN_EDGE_CHANCE));
    public static final DeferredHolder<Ability, MomentumBountyAbility> BOUNTIFUL_CUT =
            ABILITIES.register("bountiful_cut", () -> new MomentumBountyAbility(
                    ItemTags.AXES, BlockTags.LOGS, FELLERS_MOMENTUM));
    public static final DeferredHolder<Ability, MomentumGatherAbility> WOODPILE =
            ABILITIES.register("woodpile", () -> new MomentumGatherAbility(
                    ItemTags.AXES, BlockTags.LOGS, WOODPILE_PICKUPS, FELLERS_MOMENTUM));
    public static final DeferredHolder<Ability, WoodsmansStrideAbility> WOODSMANS_STRIDE =
            ABILITIES.register("woodsmans_stride", () -> new WoodsmansStrideAbility(FELLERS_MOMENTUM));
    public static final DeferredHolder<Ability, LongReachAbility> LONG_REACH =
            ABILITIES.register("long_reach", () -> new LongReachAbility(FELLERS_MOMENTUM));
    public static final DeferredHolder<Ability, FeastOfLifeAbility> FEAST_OF_LIFE =
            ABILITIES.register("feast_of_life", FeastOfLifeAbility::new);
    public static final DeferredHolder<Ability, GlintAbility> GLINT =
            ABILITIES.register("glint", GlintAbility::new);
    public static final DeferredHolder<Ability, GritAbility> GRIT =
            ABILITIES.register("grit", GritAbility::new);
    public static final DeferredHolder<Ability, BoreAbility> BORE =
            ABILITIES.register("bore", BoreAbility::new);
    public static final DeferredHolder<Ability, ShatterAbility> SHATTER =
            ABILITIES.register("shatter", ShatterAbility::new);
    public static final DeferredHolder<Ability, SoundingAbility> SOUNDING =
            ABILITIES.register("sounding", SoundingAbility::new);
    public static final DeferredHolder<Ability, HeartOfTheVeinAbility> HEART_OF_THE_VEIN =
            ABILITIES.register("heart_of_the_vein", HeartOfTheVeinAbility::new);
    public static final DeferredHolder<Ability, MendAbility> MEND =
            ABILITIES.register("mend", MendAbility::new);
    public static final DeferredHolder<Ability, CaissonAbility> CAISSON =
            ABILITIES.register("caisson", CaissonAbility::new);
    public static final DeferredHolder<Ability, CanopyLeapAbility> CANOPY_LEAP =
            ABILITIES.register("canopy_leap", CanopyLeapAbility::new);
    public static final DeferredHolder<Ability, ExcavateAbility> EXCAVATE =
            ABILITIES.register("excavate", ExcavateAbility::new);
    public static final DeferredHolder<Ability, BackfillAbility> BACKFILL =
            ABILITIES.register("backfill", BackfillAbility::new);
    public static final DeferredHolder<Ability, BurrowAbility> BURROW =
            ABILITIES.register("burrow", BurrowAbility::new);
    public static final DeferredHolder<Ability, GroundsenseAbility> GROUNDSENSE =
            ABILITIES.register("groundsense", GroundsenseAbility::new);
    public static final DeferredHolder<Ability, HuntersMarkAbility> HUNTERS_MARK =
            ABILITIES.register("hunters_mark", HuntersMarkAbility::new);
    public static final DeferredHolder<Ability, PeacefulReverieAbility> PEACEFUL_REVERIE =
            ABILITIES.register("peaceful_reverie", PeacefulReverieAbility::new);
    public static final DeferredHolder<Ability, RainDanceAbility> RAIN_DANCE =
            ABILITIES.register("rain_dance", RainDanceAbility::new);
    public static final DeferredHolder<Ability, RestfulMeditationAbility> RESTFUL_MEDITATION =
            ABILITIES.register("restful_meditation", RestfulMeditationAbility::new);
    public static final DeferredHolder<Ability, ShepherdsAuraAbility> SHEPHERDS_AURA =
            ABILITIES.register("shepherds_aura", ShepherdsAuraAbility::new);
    public static final DeferredHolder<Ability, TimberAbility> TIMBER =
            ABILITIES.register("timber", TimberAbility::new);
    public static final DeferredHolder<Ability, TransmuteAbility> TRANSMUTE =
            ABILITIES.register("transmute", TransmuteAbility::new);
    public static final DeferredHolder<Ability, TremorSenseAbility> TREMOR_SENSE =
            ABILITIES.register("tremor_sense", TremorSenseAbility::new);
    public static final DeferredHolder<Ability, VerdantCascadeAbility> VERDANT_CASCADE =
            ABILITIES.register("verdant_cascade", VerdantCascadeAbility::new);
    public static final DeferredHolder<Ability, WoodsongAbility> WOODSONG =
            ABILITIES.register("woodsong", WoodsongAbility::new);

    private ReverieAbilities() {
    }

    public static void register(IEventBus modEventBus) {
        ABILITIES.register(modEventBus);
    }
}
