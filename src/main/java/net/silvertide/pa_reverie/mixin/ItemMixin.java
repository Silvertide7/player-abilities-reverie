package net.silvertide.pa_reverie.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.silvertide.pa_reverie.registry.ReverieAbilities;
import net.silvertide.pa_reverie.support.PlayerBlockBreaker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Item.class)
public abstract class ItemMixin {

    @WrapOperation(method = "mineBlock", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V"))
    private void pa_reverie$skipToolWearWhenAnAbilityOrKeenEdgeSparesIt(
            ItemStack tool, int damage, LivingEntity miningEntity, EquipmentSlot slot, Operation<Void> hurtAndBreak,
            @Local(argsOnly = true) BlockState minedState) {
        if (PlayerBlockBreaker.isToolWearSpared()) {
            return;
        }
        if (miningEntity instanceof ServerPlayer player
                && ReverieAbilities.KEEN_EDGE.get().rollToSpareTool(player, tool, minedState)) {
            return;
        }
        hurtAndBreak.call(tool, damage, miningEntity, slot);
    }
}
