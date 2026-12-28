package com.gardeningplanters.block;

import com.gardeningplanters.GardeningPlanters;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class BasicPlanterBlock extends BaseEntityBlock {
    public static final MapCodec<BasicPlanterBlock> CODEC = simpleCodec(p -> new BasicPlanterBlock(p, PlanterTier.BASIC, false));
    private final PlanterTier tier;
    private final boolean hopping;

    public BasicPlanterBlock(Properties properties) { this(properties, PlanterTier.BASIC, false); }
    public BasicPlanterBlock(Properties properties, boolean hopping) { this(properties, PlanterTier.BASIC, hopping); }
    public BasicPlanterBlock(Properties properties, PlanterTier tier, boolean hopping) {
        super(properties);
        this.tier = tier;
        this.hopping = hopping;
    }

    public PlanterTier getTier() { return tier; }
    public boolean isHopping() { return hopping; }

    @Override protected MapCodec<? extends BaseEntityBlock> codec() { return CODEC; }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) { return Shapes.empty(); }
    @Override public boolean propagatesSkylightDown(BlockState state) { return true; }
    @Override public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) { return 1.0F; }

    @Nullable @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BasicPlanterBlockEntity(pos, state); }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (!level.isClientSide() && player instanceof ServerPlayer sp && level.getBlockEntity(pos) instanceof BasicPlanterBlockEntity planter) {
            sp.openMenu(planter, pos);
        }
        return InteractionResult.SUCCESS;
    }

    @Nullable @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() ? null : createTickerHelper(type, GardeningPlanters.BASIC_PLANTER_BE.get(), BasicPlanterBlockEntity::serverTick);
    }
}
