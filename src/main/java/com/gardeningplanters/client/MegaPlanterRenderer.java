package com.gardeningplanters.client;

import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import com.gardeningplanters.blockentity.ModdedPlantSupport;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.level.LightLayer;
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
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class MegaPlanterRenderer implements BlockEntityRenderer<MegaPlanterBlockEntity, MegaPlanterRenderer.MegaRenderState> {

    private static final BlockDisplayContext DISPLAY_CONTEXT = BlockDisplayContext.create();
    private final BlockModelResolver blockModelResolver;

    public MegaPlanterRenderer(BlockEntityRendererProvider.Context context) {
        this.blockModelResolver = context.blockModelResolver();
    }

    @Override
    public MegaRenderState createRenderState() {
        return new MegaRenderState();
    }

    @Override
    public AABB getRenderBoundingBox(MegaPlanterBlockEntity be) {
        BlockPos min = be.getMinCornerPos();
        if (min != null) {
            return new AABB(min.getX(), min.getY(), min.getZ(), min.getX() + 3.0, min.getY() + 2.0, min.getZ() + 3.0);
        }
        return new AABB(be.getBlockPos()).inflate(2.0);
    }

    @Override
    public void extractRenderState(MegaPlanterBlockEntity be, MegaRenderState state, float partialTick,
                                   Vec3 cameraPos, @Nullable ModelFeatureRenderer.CrumblingOverlay crumblingOverlay) {
        BlockEntityRenderState.extractBase(be, state, crumblingOverlay);
        state.isController = be.isController();
        state.soilModel.clear();
        for (int i = 0; i < MegaPlanterBlockEntity.SEED_SLOTS; i++) state.plantModels[i].clear();
        if (!state.isController) return;

        BlockPos min = be.getMinCornerPos();
        if (min != null) {
            state.offsetX = min.getX() - be.getBlockPos().getX();
            state.offsetZ = min.getZ() - be.getBlockPos().getZ();
        } else {
            state.offsetX = -1.0f;
            state.offsetZ = -1.0f;
        }

        if (be.getLevel() != null) {
            BlockPos above = be.getBlockPos().above();
            state.topLightCoords = LightCoordsUtil.pack(be.getLevel().getBrightness(LightLayer.BLOCK, above), be.getLevel().getBrightness(LightLayer.SKY, above));
        } else {
            state.topLightCoords = state.lightCoords;
        }

        ItemStack soil = be.getDisplaySoil();
        state.isWater = soil.is(Items.WATER_BUCKET);
        BlockState soilState = ModdedPlantSupport.resolveSoilRenderState(soil);
        if (soilState != null) {
            this.blockModelResolver.update(state.soilModel, soilState, DISPLAY_CONTEXT);
        }

        for (int i = 0; i < MegaPlanterBlockEntity.SEED_SLOTS; i++) {
            ItemStack seed = be.getDisplaySeed(i);
            BlockState plantState = ModdedPlantSupport.resolvePlantRenderState(seed, be.getSeedGrowthRatio(i));
            if (plantState != null) {
                this.blockModelResolver.update(state.plantModels[i], plantState, DISPLAY_CONTEXT);
                state.growthRatios[i] = be.getSeedGrowthRatio(i);
                state.isCrop[i] = seed.getItem() instanceof BlockItem bi && bi.getBlock() instanceof CropBlock;
            }
        }
    }

    @Override
    public void submit(MegaRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState cameraState) {
        if (!state.isController) return;

        // 1. Render up to 27 crops arranged in a clean 9x3 grid across the 3x3 top glass layer
        float baseY = state.isWater ? 1.06f : 1.13f;
        for (int i = 0; i < MegaPlanterBlockEntity.SEED_SLOTS; i++) {
            if (state.plantModels[i].isEmpty()) continue;
            int col = i % 9;   // 0..8 across X (3.0 blocks wide)
            int row = i / 9;   // 0..2 across Z (3.0 blocks deep)
            float scale = state.isCrop[i] ? 0.30f : (0.14f + 0.16f * state.growthRatios[i]);
            float cellX = state.offsetX + 0.12f + (col + 0.5f) * (2.76f / 9.0f) - scale * 0.5f;
            float cellZ = state.offsetZ + 0.15f + (row + 0.5f) * (2.70f / 3.0f) - scale * 0.5f;

            poseStack.pushPose();
            poseStack.translate(cellX, baseY, cellZ);
            poseStack.scale(scale, scale * 1.45f, scale);
            state.plantModels[i].submit(poseStack, collector, state.topLightCoords, OverlayTexture.NO_OVERLAY, 0);
            poseStack.popPose();
        }

        // 2. Render 3x3 tiled (unstretched) soil/water blocks across the 3x3 top interior
        if (!state.soilModel.isEmpty()) {
            for (int gx = 0; gx < 3; gx++) {
                for (int gz = 0; gz < 3; gz++) {
                    poseStack.pushPose();
                    float inset = 0.09f;
                    float tileW = (3.0f - inset * 2.0f) / 3.0f;
                    float tx = state.offsetX + inset + gx * tileW;
                    float tz = state.offsetZ + inset + gz * tileW;
                    if (state.isWater) {
                        poseStack.translate(tx, 1.005f, tz);
                        poseStack.scale(tileW, 0.90f, tileW);
                    } else {
                        poseStack.translate(tx, 1.002f, tz);
                        poseStack.scale(tileW, 0.125f, tileW);
                    }
                    state.soilModel.submit(poseStack, collector, state.topLightCoords, OverlayTexture.NO_OVERLAY, 0);
                    poseStack.popPose();
                }
            }
        }
    }

    @Nullable
    private static BlockState resolveSoilState(ItemStack soilStack) {
        if (soilStack.isEmpty()) return null;
        if (soilStack.is(Items.WATER_BUCKET)) return Blocks.BLUE_STAINED_GLASS.defaultBlockState();
        if (soilStack.getItem() instanceof BlockItem bi) {
            return bi.getBlock() == Blocks.DIRT ? Blocks.FARMLAND.defaultBlockState() : bi.getBlock().defaultBlockState();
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
            if (block == Blocks.COCOA) return Blocks.COCOA.defaultBlockState().setValue(CocoaBlock.AGE, 2);
            if (block == Blocks.CAVE_VINES) return Blocks.CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES, true);
            return block.defaultBlockState();
        }
        return null;
    }

    public static class MegaRenderState extends BlockEntityRenderState {
        public boolean isController;
        public boolean isWater;
        public float offsetX;
        public float offsetZ;
        public int topLightCoords;
        public final BlockModelRenderState soilModel = new BlockModelRenderState();
        public final BlockModelRenderState[] plantModels = new BlockModelRenderState[MegaPlanterBlockEntity.SEED_SLOTS];
        public final float[] growthRatios = new float[MegaPlanterBlockEntity.SEED_SLOTS];
        public final boolean[] isCrop = new boolean[MegaPlanterBlockEntity.SEED_SLOTS];

        public MegaRenderState() {
            for (int i = 0; i < plantModels.length; i++) plantModels[i] = new BlockModelRenderState();
        }
    }
}
