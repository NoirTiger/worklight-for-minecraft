package com.example.worklight;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 工装扳手。
 * <ul>
 *     <li>蹲下右键（对着空气或方块都行）：循环切换扳手自己记住的动作（5 种模式 + 旋转灯具）</li>
 *     <li>普通右键灯具：执行选中的动作（刷模式 / 旋转灯具）</li>
 *     <li>左键灯具：一碰就拆</li>
 * </ul>
 */
public class WrenchItem extends Item {

    public WrenchItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!player.isShiftKeyDown()) {
            return InteractionResultHolder.pass(stack);
        }
        if (!level.isClientSide) {
            WrenchAction next = getSelectedAction(stack).next();
            setSelectedAction(stack, next);
            player.displayClientMessage(
                    Component.translatable("message.worklight.selected." + next.getSerializedName())
                            .withStyle(ChatFormatting.AQUA), true);
            level.playSound(null, player.blockPosition(), SoundEvents.LEVER_CLICK, SoundSource.PLAYERS, 0.4f, 1.6f);
        }
        return InteractionResultHolder.success(stack);
    }

    public static WrenchAction getSelectedAction(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.SELECTED_ACTION.get(), WrenchAction.ALWAYS_ON);
    }

    public static void setSelectedAction(ItemStack stack, WrenchAction action) {
        stack.set(ModDataComponents.SELECTED_ACTION.get(), action);
    }
}
