package net.silvertide.pa_reverie.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.silvertide.pa_reverie.PAReverie;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.player_abilities.api.AbilityAPI;
import net.silvertide.player_abilities.api.AbilityUse;

@EventBusSubscriber(modid = PAReverie.MOD_ID, value = Dist.CLIENT)
public final class ShatterChargeHandPose {
    private static final float HAND_SIDEWAYS = 0.56f;
    private static final float HAND_DOWN = -0.52f;
    private static final float HAND_FORWARD = -0.72f;
    private static final float PICKAXE_RAISED_DEGREES_AT_FULL_DRAW = 55f;
    private static final float PICKAXE_PULLED_BACK_AT_FULL_DRAW = 0.18f;
    private static final float PICKAXE_LIFTED_AT_FULL_DRAW = 0.12f;
    private static final float TREMBLE_AT_FULL_DRAW = 0.012f;
    private static final float TREMBLES_PER_TICK = 2.7f;

    private ShatterChargeHandPose() {
    }

    @SubscribeEvent
    public static void drawThePickaxeBackWhileShatterCharges(RenderHandEvent event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (event.getHand() != InteractionHand.MAIN_HAND || player == null) {
            return;
        }
        AbilityUse use = AbilityAPI.getActiveUse(player)
                .filter(activeUse -> activeUse.getAbility() == ReverieAbilities.SHATTER.get())
                .orElse(null);
        if (use == null || use.getTotalTicks() <= 0) {
            return;
        }
        event.setCanceled(true);
        float draw = Mth.clamp((use.getElapsedTicks() + event.getPartialTick()) / use.getTotalTicks(), 0f, 1f);
        float easedDraw = 1f - (1f - draw) * (1f - draw);
        boolean rightArm = player.getMainArm() == HumanoidArm.RIGHT;
        float side = rightArm ? 1f : -1f;
        float tremble = TREMBLE_AT_FULL_DRAW * easedDraw
                * Mth.sin((player.tickCount + event.getPartialTick()) * TREMBLES_PER_TICK);
        PoseStack poseStack = event.getPoseStack();
        poseStack.pushPose();
        poseStack.translate(side * HAND_SIDEWAYS + tremble, HAND_DOWN + PICKAXE_LIFTED_AT_FULL_DRAW * easedDraw,
                HAND_FORWARD + PICKAXE_PULLED_BACK_AT_FULL_DRAW * easedDraw);
        poseStack.mulPose(Axis.XP.rotationDegrees(PICKAXE_RAISED_DEGREES_AT_FULL_DRAW * easedDraw));
        Minecraft.getInstance().getEntityRenderDispatcher().getItemInHandRenderer().renderItem(player,
                event.getItemStack(), rightArm ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND
                        : ItemDisplayContext.FIRST_PERSON_LEFT_HAND, !rightArm, poseStack,
                event.getMultiBufferSource(), event.getPackedLight());
        poseStack.popPose();
    }
}
