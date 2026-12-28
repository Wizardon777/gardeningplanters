package com.gardeningplanters.compat.jei;

import com.gardeningplanters.GardeningPlanters;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.List;

public class MegaPlanterStructureCategory implements IRecipeCategory<MegaPlanterStructureCategory.MegaStructureRecipe> {
    public record MegaStructureRecipe(
            ItemStack base,
            ItemStack outputHatch,
            ItemStack powerHatch,
            ItemStack glass
    ) {}

    public static final IRecipeType<MegaStructureRecipe> TYPE =
            IRecipeType.create(Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "mega_multiblock"), MegaStructureRecipe.class);

    private final IDrawable icon, slot;

    public MegaPlanterStructureCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(GardeningPlanters.MEGA_PLANTER_BASE_ITEM.get()));
        this.slot = gui.getSlotDrawable();
    }

    @Override public IRecipeType<MegaStructureRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.gardeningplanters.category.mega_multiblock"); }
    @Override public int getWidth() { return 166; }
    @Override public int getHeight() { return 108; }
    @Override public IDrawable getIcon() { return icon; }

    @Override
    public void draw(MegaStructureRecipe r, IRecipeSlotsView view, GuiGraphicsExtractor gfx, double mx, double my) {
        var font = Minecraft.getInstance().font;

        // Dark recessed viewport for the 3D isometric multiblock preview
        gfx.fill(6, 4, 84, 72, 0xFF1A2226);
        gfx.outline(6, 4, 78, 68, 0xFF3A525A);

        // Render 3D isometric 3x3x2 multiblock in painter's back-to-front order
        int originX = 37;
        int originY = 23;
        for (int y = 0; y < 2; y++) {
            for (int sum = 0; sum <= 4; sum++) {
                for (int x = 0; x < 3; x++) {
                    int z = sum - x;
                    if (z < 0 || z > 2) continue;
                    int sx = originX + (x - z) * 7;
                    int sy = originY + (x + z) * 4 - y * 8;
                    ItemStack part;
                    if (y == 1) {
                        part = r.glass();
                    } else if (x == 0 && z == 2) {
                        part = r.powerHatch();
                    } else if (x == 2 && z == 2) {
                        part = r.outputHatch();
                    } else {
                        part = r.base();
                    }
                    gfx.item(part, sx, sy);
                }
            }
        }

        // High-contrast dark readable text on the right side
        gfx.text(font, Component.literal("Mega Planter"), 90, 8, 0xFF1F292E, false);
        gfx.text(font, Component.literal("Size: 3x3x2"), 90, 21, 0xFF2B3A40, false);
        gfx.text(font, Component.literal("27 Crop Slots"), 90, 33, 0xFF186A5E, false);
        gfx.text(font, Component.literal("1 Power Hatch"), 90, 45, 0xFF7A2020, false);
        gfx.text(font, Component.literal("1 Output Hatch"), 90, 57, 0xFF6E5314, false);

        // Bottom Bill of Materials bar
        gfx.fill(6, 76, 160, 77, 0xFF8A9498);
        gfx.text(font, Component.translatable("jei.gardeningplanters.mega.materials"), 8, 80, 0xFF1F292E, false);
        for (int i = 0; i < 4; i++) {
            slot.draw(gfx, 8 + i * 22, 89);
        }
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, MegaStructureRecipe r, IFocusGroup f) {
        // Bill of Materials (interactive slots with tooltips + U/R lookups)
        b.addSlot(RecipeIngredientRole.INPUT, 9, 90).add(VanillaTypes.ITEM_STACK, new ItemStack(r.base().getItem(), 7));
        b.addSlot(RecipeIngredientRole.INPUT, 31, 90).add(VanillaTypes.ITEM_STACK, new ItemStack(r.powerHatch().getItem(), 1));
        b.addSlot(RecipeIngredientRole.INPUT, 53, 90).add(VanillaTypes.ITEM_STACK, new ItemStack(r.outputHatch().getItem(), 1));
        b.addSlot(RecipeIngredientRole.INPUT, 75, 90).add(VanillaTypes.ITEM_STACK, new ItemStack(Items.GLASS, 9));

        b.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addIngredients(VanillaTypes.ITEM_STACK, List.of(
                new ItemStack(r.base().getItem()),
                new ItemStack(r.powerHatch().getItem()),
                new ItemStack(r.outputHatch().getItem())
        ));
    }
}
