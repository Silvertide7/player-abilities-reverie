package net.silvertide.pa_reverie.event;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.ability.GlintAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;

import java.util.Optional;

@EventBusSubscriber(modid = PAReverie.MOD_ID)
public final class GlintDebugCommand {
    private static final ResourceLocation DEBUG_SOURCE = PAReverie.id("debug");
    private static final int DEBUG_GLINT_LIFETIME_TICKS = 600;
    private static final int GAMEMASTER_PERMISSION_LEVEL = 2;

    private GlintDebugCommand() {
    }

    @SubscribeEvent
    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("glint")
                .requires(source -> source.hasPermission(GAMEMASTER_PERMISSION_LEVEL))
                .then(lightCommand("light", false))
                .then(lightCommand("flare", true))
                .then(Commands.literal("charge").executes(context -> charge(context.getSource())))
                .then(Commands.literal("clear").executes(context -> clear(context.getSource()))));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> lightCommand(String name, boolean asFlare) {
        return Commands.literal(name)
                .executes(context -> light(context.getSource(), GlintAbility.FIRST_TIER, asFlare))
                .then(Commands.argument("tier", IntegerArgumentType.integer(GlintAbility.FIRST_TIER,
                                GlintAbility.HIGHEST_TIER))
                        .executes(context -> light(context.getSource(),
                                IntegerArgumentType.getInteger(context, "tier"), asFlare)));
    }

    private static int light(CommandSourceStack source, int tier, boolean asFlare) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<BlockPos> lookedAtPos = blockLookedAt(player);
        GlintAbility glint = ReverieAbilities.GLINT.get();
        boolean lit = lookedAtPos.isPresent() && (asFlare
                ? glint.tryCreateFlare(player, lookedAtPos.get(), DEBUG_GLINT_LIFETIME_TICKS, DEBUG_SOURCE)
                : glint.tryCreate(player, lookedAtPos.get(), DEBUG_GLINT_LIFETIME_TICKS, DEBUG_SOURCE));
        if (!lit) {
            source.sendFailure(Component.literal("Could not light that block. It needs to be a natural glint ore,"
                    + " you need Glint granted, and you need a free glint slot."));
            return 0;
        }
        for (int raisedTier = GlintAbility.FIRST_TIER; raisedTier < tier; raisedTier++) {
            glint.raiseTier(player, lookedAtPos.get());
        }
        source.sendSuccess(() -> Component.literal("Lit a tier " + tier + (asFlare ? " flare" : " glint")), false);
        return 1;
    }

    private static int charge(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        Optional<BlockPos> lookedAtPos = blockLookedAt(player);
        if (lookedAtPos.isEmpty() || !ReverieAbilities.GLINT.get().raiseTier(player, lookedAtPos.get())) {
            source.sendFailure(Component.literal("Look at one of your glints below tier 5 to charge it."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("Charged the glint one tier"), false);
        return 1;
    }

    private static int clear(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        GlintAbility glint = ReverieAbilities.GLINT.get();
        int glintsEnded = 0;
        for (BlockPos litPos : glint.litOrePositions(player)) {
            if (glint.end(player, litPos)) {
                glintsEnded++;
            }
        }
        int glintsEndedCount = glintsEnded;
        source.sendSuccess(() -> Component.literal("Ended " + glintsEndedCount + " glints"), false);
        return glintsEnded;
    }

    private static Optional<BlockPos> blockLookedAt(ServerPlayer player) {
        HitResult hit = player.pick(player.blockInteractionRange(), 1.0f, false);
        return hit.getType() == HitResult.Type.BLOCK
                ? Optional.of(((BlockHitResult) hit).getBlockPos())
                : Optional.empty();
    }
}
