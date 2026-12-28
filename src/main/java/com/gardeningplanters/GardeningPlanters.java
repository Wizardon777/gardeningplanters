package com.gardeningplanters;

import com.gardeningplanters.block.BasicPlanterBlock;
import com.gardeningplanters.block.MegaPlanterBlock;
import com.gardeningplanters.block.MegaPlanterGlassBlock;
import com.gardeningplanters.block.MegaPlanterGlassEvents;
import com.gardeningplanters.block.PlanterTier;
import com.gardeningplanters.blockentity.BasicPlanterBlockEntity;
import com.gardeningplanters.blockentity.MegaPlanterBlockEntity;
import com.gardeningplanters.blockentity.ModdedPlantSupport;
import com.gardeningplanters.client.BasicPlanterRenderer;
import com.gardeningplanters.client.BasicPlanterScreen;
import com.gardeningplanters.client.MegaPlanterRenderer;
import com.gardeningplanters.client.MegaPlanterScreen;
import com.gardeningplanters.config.PlanterConfig;
import com.gardeningplanters.item.PlanterBlockItem;
import com.gardeningplanters.item.PlanterUpgradeItem;
import com.gardeningplanters.menu.BasicPlanterMenu;
import com.gardeningplanters.menu.MegaPlanterMenu;
import com.gardeningplanters.recipe.CustomPlanterRecipes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(GardeningPlanters.MODID)
public class GardeningPlanters {
    public static final String MODID = "gardeningplanters";

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    private static DeferredBlock<Block> registerPlanter(String name, PlanterTier tier, boolean hopping) {
        return BLOCKS.registerBlock(name, props -> new BasicPlanterBlock(
                props.strength(2.0f).requiresCorrectToolForDrops().sound(SoundType.GLASS).noOcclusion(),
                tier, hopping));
    }

    private static DeferredBlock<Block> registerMegaPart(String name, MegaPlanterBlock.PartRole role) {
        return BLOCKS.registerBlock(name, props -> new MegaPlanterBlock(
                props.strength(3.0f).requiresCorrectToolForDrops().sound(SoundType.METAL),
                role));
    }

    private static DeferredItem<BlockItem> registerPlanterItem(String name, DeferredBlock<Block> block) {
        return ITEMS.registerItem(name, props -> new PlanterBlockItem(block.get(), props));
    }

    public static final DeferredBlock<Block> BASIC_PLANTER = registerPlanter("basic_planter", PlanterTier.BASIC, false);
    public static final DeferredBlock<Block> HOPPING_BASIC_PLANTER = registerPlanter("hopping_basic_planter", PlanterTier.BASIC, true);
    public static final DeferredBlock<Block> HARDENED_PLANTER = registerPlanter("hardened_planter", PlanterTier.HARDENED, false);
    public static final DeferredBlock<Block> HOPPING_HARDENED_PLANTER = registerPlanter("hopping_hardened_planter", PlanterTier.HARDENED, true);
    public static final DeferredBlock<Block> REINFORCED_PLANTER = registerPlanter("reinforced_planter", PlanterTier.REINFORCED, false);
    public static final DeferredBlock<Block> HOPPING_REINFORCED_PLANTER = registerPlanter("hopping_reinforced_planter", PlanterTier.REINFORCED, true);
    public static final DeferredBlock<Block> RESONANT_PLANTER = registerPlanter("resonant_planter", PlanterTier.RESONANT, false);
    public static final DeferredBlock<Block> HOPPING_RESONANT_PLANTER = registerPlanter("hopping_resonant_planter", PlanterTier.RESONANT, true);

    public static final DeferredBlock<Block> MEGA_PLANTER_BASE = registerMegaPart("mega_planter_base", MegaPlanterBlock.PartRole.BASE);
    public static final DeferredBlock<Block> PLANTER_OUTPUT_HATCH = registerMegaPart("planter_output_hatch", MegaPlanterBlock.PartRole.OUTPUT_HATCH);
    public static final DeferredBlock<Block> PLANTER_POWER_HATCH = registerMegaPart("planter_power_hatch", MegaPlanterBlock.PartRole.POWER_HATCH);
    public static final DeferredBlock<Block> MEGA_PLANTER_GLASS = BLOCKS.registerBlock("mega_planter_glass", props -> new MegaPlanterGlassBlock(
            props.strength(0.3f).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, l, p, t) -> false)
                    .isRedstoneConductor((s, l, p) -> false)
                    .isSuffocating((s, l, p) -> false)
                    .isViewBlocking((s, l, p) -> false)));

    public static final DeferredItem<BlockItem> BASIC_PLANTER_ITEM = registerPlanterItem("basic_planter", BASIC_PLANTER);
    public static final DeferredItem<BlockItem> HOPPING_BASIC_PLANTER_ITEM = registerPlanterItem("hopping_basic_planter", HOPPING_BASIC_PLANTER);
    public static final DeferredItem<BlockItem> HARDENED_PLANTER_ITEM = registerPlanterItem("hardened_planter", HARDENED_PLANTER);
    public static final DeferredItem<BlockItem> HOPPING_HARDENED_PLANTER_ITEM = registerPlanterItem("hopping_hardened_planter", HOPPING_HARDENED_PLANTER);
    public static final DeferredItem<BlockItem> REINFORCED_PLANTER_ITEM = registerPlanterItem("reinforced_planter", REINFORCED_PLANTER);
    public static final DeferredItem<BlockItem> HOPPING_REINFORCED_PLANTER_ITEM = registerPlanterItem("hopping_reinforced_planter", HOPPING_REINFORCED_PLANTER);
    public static final DeferredItem<BlockItem> RESONANT_PLANTER_ITEM = registerPlanterItem("resonant_planter", RESONANT_PLANTER);
    public static final DeferredItem<BlockItem> HOPPING_RESONANT_PLANTER_ITEM = registerPlanterItem("hopping_resonant_planter", HOPPING_RESONANT_PLANTER);

    public static final DeferredItem<BlockItem> MEGA_PLANTER_BASE_ITEM = ITEMS.registerSimpleBlockItem(MEGA_PLANTER_BASE);
    public static final DeferredItem<BlockItem> PLANTER_OUTPUT_HATCH_ITEM = ITEMS.registerSimpleBlockItem(PLANTER_OUTPUT_HATCH);
    public static final DeferredItem<BlockItem> PLANTER_POWER_HATCH_ITEM = ITEMS.registerSimpleBlockItem(PLANTER_POWER_HATCH);

    public static final DeferredItem<PlanterUpgradeItem> SPEED_UPGRADE = ITEMS.registerItem("speed_upgrade",
            props -> new PlanterUpgradeItem(props, PlanterUpgradeItem.Type.SPEED));
    public static final DeferredItem<PlanterUpgradeItem> YIELD_UPGRADE = ITEMS.registerItem("yield_upgrade",
            props -> new PlanterUpgradeItem(props, PlanterUpgradeItem.Type.YIELD));
    public static final DeferredItem<PlanterUpgradeItem> ENERGY_UPGRADE = ITEMS.registerItem("energy_upgrade",
            props -> new PlanterUpgradeItem(props, PlanterUpgradeItem.Type.ENERGY));
    public static final DeferredItem<PlanterUpgradeItem> VOID_UPGRADE = ITEMS.registerItem("void_upgrade",
            props -> new PlanterUpgradeItem(props, PlanterUpgradeItem.Type.VOID));
    public static final DeferredItem<PlanterUpgradeItem> SILK_UPGRADE = ITEMS.registerItem("silk_upgrade",
            props -> new PlanterUpgradeItem(props, PlanterUpgradeItem.Type.SILK));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BasicPlanterBlockEntity>> BASIC_PLANTER_BE =
            BLOCK_ENTITIES.register("basic_planter",
                    () -> new BlockEntityType<>(BasicPlanterBlockEntity::new,
                            BASIC_PLANTER.get(), HOPPING_BASIC_PLANTER.get(),
                            HARDENED_PLANTER.get(), HOPPING_HARDENED_PLANTER.get(),
                            REINFORCED_PLANTER.get(), HOPPING_REINFORCED_PLANTER.get(),
                            RESONANT_PLANTER.get(), HOPPING_RESONANT_PLANTER.get()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MegaPlanterBlockEntity>> MEGA_PLANTER_BE =
            BLOCK_ENTITIES.register("mega_planter",
                    () -> new BlockEntityType<>(MegaPlanterBlockEntity::new,
                            MEGA_PLANTER_BASE.get(), PLANTER_OUTPUT_HATCH.get(), PLANTER_POWER_HATCH.get()));

    public static final DeferredHolder<MenuType<?>, MenuType<BasicPlanterMenu>> BASIC_PLANTER_MENU =
            MENUS.register("basic_planter", () -> IMenuTypeExtension.create(BasicPlanterMenu::new));
    public static final DeferredHolder<MenuType<?>, MenuType<MegaPlanterMenu>> MEGA_PLANTER_MENU =
            MENUS.register("mega_planter", () -> IMenuTypeExtension.create(MegaPlanterMenu::new));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = CREATIVE_TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + MODID))
                    .icon(() -> new ItemStack(BASIC_PLANTER_ITEM.get()))
                    .displayItems((params, output) -> {
                        output.accept(BASIC_PLANTER_ITEM.get());
                        output.accept(HOPPING_BASIC_PLANTER_ITEM.get());
                        output.accept(HARDENED_PLANTER_ITEM.get());
                        output.accept(HOPPING_HARDENED_PLANTER_ITEM.get());
                        output.accept(REINFORCED_PLANTER_ITEM.get());
                        output.accept(HOPPING_REINFORCED_PLANTER_ITEM.get());
                        output.accept(RESONANT_PLANTER_ITEM.get());
                        output.accept(HOPPING_RESONANT_PLANTER_ITEM.get());
                        output.accept(MEGA_PLANTER_BASE_ITEM.get());
                        output.accept(PLANTER_OUTPUT_HATCH_ITEM.get());
output.accept(PLANTER_POWER_HATCH_ITEM.get());
output.accept(SPEED_UPGRADE.get());
output.accept(YIELD_UPGRADE.get());
output.accept(ENERGY_UPGRADE.get());
output.accept(VOID_UPGRADE.get());
output.accept(SILK_UPGRADE.get());
})
.build());
public GardeningPlanters(IEventBus modEventBus, ModContainer modContainer) {
modContainer.registerConfig(ModConfig.Type.SERVER, PlanterConfig.SPEC);
BLOCKS.register(modEventBus);
ITEMS.register(modEventBus);
BLOCK_ENTITIES.register(modEventBus);
MENUS.register(modEventBus);
CREATIVE_TABS.register(modEventBus);
modEventBus.addListener(this::registerCapabilities);
modEventBus.addListener(this::registerScreens);
modEventBus.addListener(this::registerRenderers);
modEventBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(ModdedPlantSupport::loadFromModFiles));
NeoForge.EVENT_BUS.addListener(CustomPlanterRecipes::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(MegaPlanterGlassEvents::onRightClickBlock);
}
private void registerCapabilities(RegisterCapabilitiesEvent event) {
event.registerBlockEntity(Capabilities.Energy.BLOCK, BASIC_PLANTER_BE.get(), (be, side) -> be.getEnergyStorage());
event.registerBlockEntity(Capabilities.Item.BLOCK, BASIC_PLANTER_BE.get(), (be, side) -> be.getAutomationItemHandler());
event.registerBlockEntity(Capabilities.Energy.BLOCK, MEGA_PLANTER_BE.get(), MegaPlanterBlockEntity::getEnergyCapability);
event.registerBlockEntity(Capabilities.Item.BLOCK, MEGA_PLANTER_BE.get(), MegaPlanterBlockEntity::getItemCapability);
}
private void registerScreens(RegisterMenuScreensEvent event) {
event.register(BASIC_PLANTER_MENU.get(), BasicPlanterScreen::new);
event.register(MEGA_PLANTER_MENU.get(), MegaPlanterScreen::new);
}
private void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
event.registerBlockEntityRenderer(BASIC_PLANTER_BE.get(), BasicPlanterRenderer::new);
event.registerBlockEntityRenderer(MEGA_PLANTER_BE.get(), MegaPlanterRenderer::new);
}
}
