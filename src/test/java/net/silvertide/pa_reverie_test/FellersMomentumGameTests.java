package net.silvertide.pa_reverie_test;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestSequence;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.ability.MomentumAbility;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.TimberJob;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityResourceCost;
import net.silvertide.player_abilities.data.AbilityAttachments;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class FellersMomentumGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    static final ResourceLocation TEST_GRANT_SOURCE =
            ResourceLocation.fromNamespaceAndPath(PAReverieTest.MOD_ID, "game_test");
    private static final double AXE_SPEED_PER_STACK = 0.03;
    private static final double AMOUNT_TOLERANCE = 1.0e-9;
    static final int MAX_STACKS = 10;
    private static final int LEVEL_1_HOLD_TICKS = 60;
    private static final int LEVEL_2_HOLD_TICKS = 120;
    private static final int DECAY_INTERVAL_TICKS = 40;

    private FellersMomentumGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void tenChopsRaiseAxeSpeedInStepsThenStayCapped(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        GameTestSequence sequence = helper.startSequence();
        for (int chop = 1; chop <= MAX_STACKS + 2; chop++) {
            int expectedStacks = Math.min(chop, MAX_STACKS);
            sequence = sequence.thenExecute(() -> {
                chop(helper, player, Blocks.OAK_LOG);
                assertStacksAndModifier(helper, player, expectedStacks);
            }).thenIdle(1);
        }
        sequence.thenExecute(() -> logOut(helper, player)).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void severalLogsInOneTickGrantOneStack(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            chop(helper, player, Blocks.BIRCH_LOG);
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 1);
        }).thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 2);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void wrongToolWrongBlockOrNoAbilityGrantNothing(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_PICKAXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 0);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_AXE));
            chop(helper, player, Blocks.STONE);
            assertStacksAndModifier(helper, player, 0);
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, momentum());
        }).thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 0);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fellingBlowGrantsNothingButHandChopAfterwardsDoes(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            Set<BlockPos> trunk = new HashSet<>();
            for (int height = 1; height <= 4; height++) {
                BlockPos relativeLog = new BlockPos(4, height, 4);
                helper.setBlock(relativeLog, Blocks.OAK_LOG);
                trunk.add(helper.absolutePos(relativeLog));
            }
            TimberJob job = new TimberJob(player, trunk, Blocks.OAK_LOG, TimberJob.PROCESS_INTERVAL_TICKS, true);
            helper.assertFalse(job.processWave(), "one wave should fell the whole trunk");
            helper.assertBlockPresent(Blocks.AIR, new BlockPos(4, 1, 4));
            assertStacksAndModifier(helper, player, 0);
            helper.assertFalse(TimberJob.isFellingWaveInProgress(), "felling flag left set after the wave");
        }).thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 1);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void fellingBlowNeedsFullMeterAndSpendsAllOfIt(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        AbilityResourceCost fellingBlowCost = ReverieAbilities.TIMBER.get().getResourceCost(1).orElseThrow();
        AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS - 1);
        helper.assertFalse(AbilityAPI.meetsResourceCost(player, fellingBlowCost),
                "Felling Blow was allowed one stack short of a full meter");
        AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
        helper.assertTrue(AbilityAPI.meetsResourceCost(player, fellingBlowCost),
                "Felling Blow was refused at a full meter");
        AbilityAPI.payResourceCost(player, fellingBlowCost);
        assertStacksAndModifier(helper, player, 0);
        helper.succeed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelOneHoldsThenDecaysOneStackPerInterval(GameTestHelper helper) {
        assertHoldThenDecay(helper, 1, LEVEL_1_HOLD_TICKS);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void levelTwoHoldsLongerThenDecays(GameTestHelper helper) {
        assertHoldThenDecay(helper, 2, LEVEL_2_HOLD_TICKS);
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void spendingLowersAxeSpeedAtOnceWithoutRestartingHold(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, momentum(), 6);
            assertStacksAndModifier(helper, player, 6);
            tickAbilities(player, 10);
            int holdBeforeSpend = holdTicksRemaining(player);
            AbilityAPI.addResourceValue(player, momentum(), -4);
            assertStacksAndModifier(helper, player, 2);
            helper.assertValueEqual(holdTicksRemaining(player), holdBeforeSpend, "hold ticks after a spend");
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void revokeAndToggleOffRemoveModifier(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
            assertStacksAndModifier(helper, player, MAX_STACKS);
            AbilityAPI.setPassiveEnabled(player, momentum(), false);
            assertStacksAndModifier(helper, player, 0);
            AbilityAPI.setPassiveEnabled(player, momentum(), true);
            AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
            assertStacksAndModifier(helper, player, MAX_STACKS);
            AbilityAPI.revoke(player, TEST_GRANT_SOURCE, momentum());
            assertStacksAndModifier(helper, player, 0);
            logOut(helper, player);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void logoutAtFullStacksRemovesModifier(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
            assertStacksAndModifier(helper, player, MAX_STACKS);
            logOut(helper, player);
            helper.assertTrue(modifier(player) == null, "modifier left on the logged-out player");
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void deathAndRespawnAtFullStacksLeaveNoModifier(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
            assertStacksAndModifier(helper, player, MAX_STACKS);
            player.kill();
            helper.assertTrue(modifier(player) == null, "modifier left on the dead player");
            ServerPlayer respawned = helper.getLevel().getServer().getPlayerList()
                    .respawn(player, false, Entity.RemovalReason.KILLED);
            assertStacksAndModifier(helper, respawned, 0);
            logOut(helper, respawned);
        }).thenSucceed();
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void keepEverythingCloneAtFullStacksLeavesNoModifier(GameTestHelper helper) {
        ServerPlayer player = playerWithMomentumHolding(helper, 1, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            AbilityAPI.setResourceValue(player, momentum(), MAX_STACKS);
            assertStacksAndModifier(helper, player, MAX_STACKS);
            ServerPlayer returnedFromEnd = helper.getLevel().getServer().getPlayerList()
                    .respawn(player, true, Entity.RemovalReason.CHANGED_DIMENSION);
            assertStacksAndModifier(helper, returnedFromEnd, 0);
            logOut(helper, returnedFromEnd);
        }).thenSucceed();
    }

    private static void assertHoldThenDecay(GameTestHelper helper, int level, int holdTicks) {
        ServerPlayer player = playerWithMomentumHolding(helper, level, Items.IRON_AXE);
        helper.startSequence().thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
        }).thenIdle(1).thenExecute(() -> {
            chop(helper, player, Blocks.OAK_LOG);
            assertStacksAndModifier(helper, player, 2);
            tickAbilities(player, holdTicks + DECAY_INTERVAL_TICKS - 1);
            assertStacksAndModifier(helper, player, 2);
            tickAbilities(player, 1);
            assertStacksAndModifier(helper, player, 1);
            tickAbilities(player, DECAY_INTERVAL_TICKS - 1);
            assertStacksAndModifier(helper, player, 1);
            tickAbilities(player, 1);
            assertStacksAndModifier(helper, player, 0);
            logOut(helper, player);
        }).thenSucceed();
    }

    private static MomentumAbility momentum() {
        return ReverieAbilities.FELLERS_MOMENTUM.get();
    }

    static ServerPlayer playerWithMomentumHolding(GameTestHelper helper, int level, Item mainHandItem) {
        ServerPlayer player = connectedPlayer(helper, "momentum-test");
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(mainHandItem));
        AbilityAPI.grant(player, TEST_GRANT_SOURCE, momentum(), level);
        return player;
    }

    private static ServerPlayer connectedPlayer(GameTestHelper helper, String name) {
        MinecraftServer server = helper.getLevel().getServer();
        GameProfile profile = new GameProfile(UUID.randomUUID(), name);
        CommonListenerCookie cookie = CommonListenerCookie.createInitial(profile, false);
        ServerPlayer player = new ServerPlayer(server, helper.getLevel(), profile, cookie.clientInformation());
        Connection connection = new Connection(PacketFlow.SERVERBOUND);
        new EmbeddedChannel(connection);
        player.connection = new ServerGamePacketListenerImpl(server, connection, player, cookie) {
            @Override
            public void send(Packet<?> packet) {
            }

            @Override
            public void send(Packet<?> packet, PacketSendListener sendListener) {
            }
        };
        return player;
    }

    private static void chop(GameTestHelper helper, ServerPlayer player, Block block) {
        BlockPos relativePos = new BlockPos(2, 1, 2);
        helper.setBlock(relativePos, block);
        helper.assertTrue(player.gameMode.destroyBlock(helper.absolutePos(relativePos)), "block was not broken");
    }

    private static void tickAbilities(ServerPlayer player, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            AbilityAPI.serverTick(player);
        }
    }

    private static int holdTicksRemaining(ServerPlayer player) {
        return player.getData(AbilityAttachments.ABILITY_DATA).getResourceState(momentum()).getHoldTicksRemaining();
    }

    private static AttributeModifier modifier(ServerPlayer player) {
        return player.getAttribute(PAReverieTest.STAND_IN_AXE_SPEED).getModifier(momentum().getId());
    }

    private static void assertStacksAndModifier(GameTestHelper helper, ServerPlayer player, int expectedStacks) {
        helper.assertValueEqual(AbilityAPI.getResourceValue(player, momentum()), expectedStacks, "momentum stacks");
        AttributeModifier modifier = modifier(player);
        if (expectedStacks == 0) {
            helper.assertTrue(modifier == null, "modifier present with no stacks");
            return;
        }
        helper.assertTrue(modifier != null, "modifier missing at " + expectedStacks + " stacks");
        helper.assertTrue(Math.abs(modifier.amount() - expectedStacks * AXE_SPEED_PER_STACK) < AMOUNT_TOLERANCE,
                "modifier amount " + modifier.amount() + " at " + expectedStacks + " stacks");
        helper.assertTrue(modifier.operation() == AttributeModifier.Operation.ADD_VALUE, "modifier operation");
    }

    static void logOut(GameTestHelper helper, ServerPlayer player) {
        helper.getLevel().getServer().getPlayerList().remove(player);
    }
}
