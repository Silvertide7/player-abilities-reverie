package net.silvertide.pa_reverie.support;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.FallingBlock;
import net.silvertide.pa_reverie.ability.GritAbility;

import java.util.Comparator;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public final class CarriedEarth {

    private CarriedEarth() {
    }

    public static int count(Player player, boolean mayFall) {
        return stacks(player).filter(stack -> isEarth(stack, mayFall)).mapToInt(ItemStack::getCount).sum();
    }

    static Optional<Item> offhandOrMostCarried(Player player, boolean mayFall) {
        if (isEarth(player.getOffhandItem(), mayFall)) {
            return Optional.of(player.getOffhandItem().getItem());
        }
        return stacks(player).filter(stack -> isEarth(stack, mayFall))
                .collect(Collectors.groupingBy(ItemStack::getItem, Collectors.summingInt(ItemStack::getCount)))
                .entrySet().stream()
                .max(Comparator.comparingInt(Map.Entry::getValue))
                .map(Map.Entry::getKey);
    }

    static Optional<ItemStack> stackOf(Player player, Item earth) {
        return stacks(player).filter(stack -> stack.is(earth)).findFirst();
    }

    private static Stream<ItemStack> stacks(Player player) {
        return Stream.concat(player.getInventory().offhand.stream(), player.getInventory().items.stream());
    }

    private static boolean isEarth(ItemStack stack, boolean mayFall) {
        return stack.getItem() instanceof BlockItem item
                && item.getBlock().defaultBlockState().is(GritAbility.GRIT_BLOCKS)
                && (mayFall || !(item.getBlock() instanceof FallingBlock));
    }
}
