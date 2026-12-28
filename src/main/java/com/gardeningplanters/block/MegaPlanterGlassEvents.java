package com.gardeningplanters.block;

import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public class MegaPlanterGlassEvents {
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        if (level.getBlockEntity(pos.below()) instanceof MegaPlanterBlockEntity part) {
            if (!level.isClientSide() && event.getEntity() instanceof ServerPlayer sp) {
                MegaPlanterBlockEntity controller = part.findOrValidateController();
                if (controller != null && controller.isFormed()) {
                    sp.openMenu(controller, controller.getBlockPos());
                } else {
                    sp.sendSystemMessage(Component.translatable("message.gardeningplanters.mega_unformed").withStyle(ChatFormatting.RED), true);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.SUCCESS);
        }
    }
}
