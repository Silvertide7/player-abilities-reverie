package net.silvertide.pa_reverie_test;

import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.silvertide.pa_reverie.registry.ReverieAuras;
import net.silvertide.player_abilities.api.aura.AuraAPI;

import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.logOut;
import static net.silvertide.pa_reverie_test.FellersMomentumGameTests.connectedPlayer;

@GameTestHolder(PAReverieTest.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ShepherdsAuraGameTests {
    private static final String EMPTY_TEMPLATE = "empty";
    private static final int AURA_DURATION_TICKS = 200;
    private static final int TICKS_COVERING_ONE_PULSE = 21;

    private ShepherdsAuraGameTests() {
    }

    @GameTest(template = EMPTY_TEMPLATE)
    public static void auraTendsNearbyAnimalsButNotMonsters(GameTestHelper helper) {
        ServerPlayer player = connectedPlayer(helper, "shepherds-aura-test");
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1, 1.5)));
        Cow cow = helper.spawnWithNoFreeWill(EntityType.COW, 3, 1, 3);
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 3, 1, 1);
        cow.setHealth(cow.getMaxHealth() - 4);
        float woundedHealth = cow.getHealth();
        helper.assertTrue(AuraAPI.start(player, ReverieAuras.SHEPHERDS_AURA.get(), AURA_DURATION_TICKS, 1),
                "aura did not start");
        for (int tick = 0; tick < TICKS_COVERING_ONE_PULSE; tick++) {
            AuraAPI.serverTick(player);
        }
        helper.assertTrue(cow.hasEffect(MobEffects.DAMAGE_RESISTANCE), "cow was not given resistance");
        helper.assertTrue(cow.getHealth() > woundedHealth, "cow was not healed");
        helper.assertTrue(!zombie.hasEffect(MobEffects.DAMAGE_RESISTANCE), "zombie was tended like an animal");
        logOut(helper, player);
        helper.succeed();
    }
}
