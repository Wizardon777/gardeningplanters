package com.gardeningplanters.client;

import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.ModdedPlantSupport;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class BasicPlanterRenderer implements BlockEntityRenderer<BasicPlanterBlockEntity, BasicPlanterRenderer.PlanterRenderState> {

    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver blockModelResolver;

    public BasicPlanterRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    @Override
    public PlanterRenderState createRenderState() {
        return new PlanterRenderState();
    }

    @Override
    public void extractRenderState(BasicPlanterBlockEntity be, PlanterRenderState state, float partialTick,
                                   Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderState.extractBase(be, state, crumblingOverlay);

        state.isWater = be.getDisplaySoil().is(Items.WATER_BUCKET);
        state.soilModel.clear();
        BlockState soilState = ModdedPlantSupport.resolveSoilRenderState(be.getDisplaySoil());
        if (soilState != null) {
            this.blockModelResolver.update(state.soilModel, soilState, DISPLAY_CONTEXT);
        }

        state.plantModel.clear();
        BlockState plantState = ModdedPlantSupport.resolvePlantRenderState(be.getDisplayPlant(), be.getGrowthRatio());
        if (plantState != null) {
            this.blockModelResolver.update(state.plantModel, plantState, DISPLAY_CONTEXT);
        }

        state.growthRatio = be.getGrowthRatio();
        state.isCrop = be.getDisplayPlant().getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock;
    }

    @Override
    public void submit(PlanterRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        // 1. Render plant/crop inside the enclosure first so translucent water renders over it cleanly
        if (!state.plantModel.isEmpty()) {
            poseStack.pushPose();
            float scale = state.isCrop ? 0.68f : (0.25f + 0.43f * state.growthRatio);
            float offset = (1.0f - scale) * 0.5f;
            float baseY = state.isWater ? 0.14f : 0.25f;
            poseStack.translate(offset, baseY, offset);
            poseStack.scale(scale, scale, scale);
            state.plantModel.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        // 2. Render either full-interior water volume or miniature soil layer
        if (!state.soilModel.isEmpty()) {
            poseStack.pushPose();
            if (state.isWater) {
                poseStack.translate(0.065f, 0.125f, 0.065f);
                poseStack.scale(0.87f, 0.81f, 0.87f);
            } else {
                poseStack.translate(0.125f, 0.125f, 0.125f);
                poseStack.scale(0.75f, 0.125f, 0.75f);
            }
            state.soilModel.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }
    }

    @Nullable
    private static BlockState resolveSoilState(ItemStack soilStack) {
        if (soilStack.isEmpty()) return null;
        if (soilStack.is(Items.WATER_BUCKET)) {
            return Blocks.BLUE_STAINED_GLASS.defaultBlockState();
        }
        if (soilStack.getItem() instanceof BlockItem bi) {
            Block block = bi.getBlock();
            if (block == Blocks.DIRT) {
                return Blocks.FARMLAND.defaultBlockState();
            }
            return block.defaultBlockState();
        }
        return null;
    }

    @Nullable
    private static BlockState resolvePlantState(ItemStack plantStack, float growthRatio) {
        if (plantStack.isEmpty()) return null;
        if (plantStack.getItem() instanceof BlockItem bi) {
            Block block = bi.getBlock();
            if (block instanceof CropBlock crop) {
                int age = Math.min(crop.getMaxAge(), Math.round(growthRatio * crop.getMaxAge()));
                return crop.getStateForAge(age);
            }
            if (block == Blocks.KELP) return Blocks.KELP_PLANT.defaultBlockState();
            if (block == Blocks.COCOA) return Blocks.COCOA.defaultBlockState().setValue(net.minecraft.world.level.block.CocoaBlock.AGE, 2);
            if (block == Blocks.CAVE_VINES) return Blocks.CAVE_VINES.defaultBlockState().setValue(net.minecraft.world.level.block.CaveVines.BERRIES, true);
            return block.defaultBlockState();
        }
        return null;
    }

    public static class PlanterRenderState extends BlockEntityRenderState {
        public final BlockModelRenderState soilModel = new BlockModelRenderState();
        public final BlockModelRenderState plantModel = new BlockModelRenderState();
        public float growthRatio;
        public boolean isCrop;
        public boolean isWater;
    }
}
