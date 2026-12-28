package com.gardeningplanters.block;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

public class MegaPlanterBlock extends BaseEntityBlock {
    public enum PartRole { BASE, OUTPUT_HATCH, POWER_HATCH }

    public static final BooleanProperty FORMED = BooleanProperty.create("formed");
    public static final MapCodec<MegaPlanterBlock> CODEC = simpleCodec(p -> new MegaPlanterBlock(p, PartRole.BASE));
    private final PartRole role;

    public MegaPlanterBlock(Properties properties, PartRole role) {
        super(properties);
        this.role = role;
        this.registerDefaultState(this.stateDefinition.any().setValue(FORMED, false));
    }

    public PartRole getRole() { return role; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FORMED);
    }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }

    @Nullable @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new MegaPlanterBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof MegaPlanterBlockEntity part) {
            MegaPlanterBlockEntity controller = part.findOrValidateController();
            if (controller != null && controller.isFormed()) {
                sp.openMenu(controller, controller.getBlockPos());
            } else {
                sp.sendSystemMessage(Component.translatable("message.gardeningplanters.mega_unformed").withStyle(ChatFormatting.RED), true);
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GardeningPlanters.MEGA_PLANTER_BE.get(), MegaPlanterBlockEntity::serverTick);
    }
}
