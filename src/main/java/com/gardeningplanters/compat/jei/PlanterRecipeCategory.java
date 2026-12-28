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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import java.util.List;

public class PlanterRecipeCategory implements IRecipeCategory<PlanterRecipeCategory.PlanterRecipe> {
    public record OutputEntry(ItemStack stack, float chance) {
        public OutputEntry(ItemStack stack) { this(stack, 1.0f); }
    }

    public record PlanterRecipe(
            ItemStack plant,
            List<ItemStack> soils,
            List<ItemStack> tools,
            List<OutputEntry> outputs,
            List<OutputEntry> silkOutputs
    ) {
        public PlanterRecipe(ItemStack p, List<ItemStack> s, List<ItemStack> t, List<OutputEntry> o) { this(p, s, t, o, List.of()); }
    }

    public static final IRecipeType<PlanterRecipe> TYPE =
            IRecipeType.create(Identifier.fromNamespaceAndPath(GardeningPlanters.MODID, "growing"), PlanterRecipe.class);

    private static final ItemStack SILK_ICON = new ItemStack(GardeningPlanters.SILK_UPGRADE.get());
    private final IDrawable icon, slot;

    public PlanterRecipeCategory(IGuiHelper gui) {
        this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(GardeningPlanters.BASIC_PLANTER_ITEM.get()));
        this.slot = gui.getSlotDrawable();
    }

    @Override public IRecipeType<PlanterRecipe> getRecipeType() { return TYPE; }
    @Override public Component getTitle() { return Component.translatable("jei.gardeningplanters.category.growing"); }
    @Override public int getWidth() { return 168; }
    @Override public int getHeight() { return 60; }
    @Override public IDrawable getIcon() { return icon; }

    private static String fmtPct(float c) {
        return Math.round(c * 100f) + "%";
    }

    private static IDrawable chanceBadge(float chance) {
        String pct = fmtPct(chance);
        return new IDrawable() {
            @Override public int getWidth() { return 16; }
            @Override public int getHeight() { return 16; }
            @Override
            public void draw(GuiGraphicsExtractor g, int x, int y) {
                var f = Minecraft.getInstance().font;
                float scale = 0.45f;
                int w = Math.round(f.width(pct) * scale);
                int h = Math.round(f.lineHeight * scale);
                int bx = x + 16 - w;
                int by = y + 16 - h;
                g.fill(bx - 1, by - 1, x + 16, y + 16, 0x9910141A);
                g.pose().pushMatrix();
                g.pose().translate(bx, by);
                g.pose().scale(scale, scale);
                g.text(f, pct, 0, 0, 0xFFFFE066, true);
                g.pose().popMatrix();
            }
        };
    }

    @Override
    public void draw(PlanterRecipe r, IRecipeSlotsView v, GuiGraphicsExtractor g, double mx, double my) {
        var f = Minecraft.getInstance().font;
        slot.draw(g, 3, 2); slot.draw(g, 3, 21); slot.draw(g, 3, 40);
        g.text(f, Component.translatable("jei.gardeningplanters.label.seed"), 24, 7, 0xFF2D4A2B, false);
        g.text(f, Component.translatable("jei.gardeningplanters.label.soil"), 24, 26, 0xFF5A4322, false);
        g.text(f, Component.translatable("jei.gardeningplanters.label.tool"), 24, 45, 0xFF234B5E, false);

        g.fill(53, 28, 70, 32, 0xFF3EBF49);
        for (int i = 0; 5 > i; i++) g.fill(70 + i, 25 + i, 71 + i, 35 - i, 0xFF3EBF49);

        for (int i = 0; 4 > i; i++) {
            slot.draw(g, 80 + (i % 2) * 18, 12 + (i / 2) * 18);
        }

        if (!r.silkOutputs().isEmpty()) {
            g.fill(121, 6, 122, 54, 0xFF8A9498);
            g.item(SILK_ICON, 127, 4);
            g.text(f, Component.translatable("jei.gardeningplanters.label.silk"), 145, 9, 0xFF6A2C70, false);
            for (int i = 0; Math.min(2, r.silkOutputs().size()) > i; i++) {
                slot.draw(g, 127 + i * 18, 24);
            }
        }
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder b, PlanterRecipe r, IFocusGroup f) {
        b.addSlot(RecipeIngredientRole.INPUT, 4, 3).add(VanillaTypes.ITEM_STACK, r.plant());
        b.addSlot(RecipeIngredientRole.INPUT, 4, 22).addIngredients(VanillaTypes.ITEM_STACK, r.soils());
        b.addSlot(RecipeIngredientRole.CRAFTING_STATION, 4, 41).addIngredients(VanillaTypes.ITEM_STACK, r.tools());

        for (int i = 0; Math.min(4, r.outputs().size()) > i; i++) {
            OutputEntry oe = r.outputs().get(i);
            var sb = b.addSlot(RecipeIngredientRole.OUTPUT, 81 + (i % 2) * 18, 13 + (i / 2) * 18)
                    .add(VanillaTypes.ITEM_STACK, oe.stack())
                    .addRichTooltipCallback((view, tooltip) ->
                            tooltip.add(Component.translatable("jei.gardeningplanters.tooltip.chance", fmtPct(oe.chance())).withStyle(ChatFormatting.GOLD)));
            if (0.999f > oe.chance()) sb.setOverlay(chanceBadge(oe.chance()), 0, 0);
        }

        if (!r.silkOutputs().isEmpty()) {
            b.addInvisibleIngredients(RecipeIngredientRole.CRAFTING_STATION).add(VanillaTypes.ITEM_STACK, SILK_ICON);
            for (int i = 0; Math.min(2, r.silkOutputs().size()) > i; i++) {
                OutputEntry se = r.silkOutputs().get(i);
                var sb = b.addSlot(RecipeIngredientRole.OUTPUT, 128 + i * 18, 25)
                        .add(VanillaTypes.ITEM_STACK, se.stack())
                        .addRichTooltipCallback((view, tooltip) ->
                                tooltip.add(Component.translatable("jei.gardeningplanters.tooltip.silk_chance", fmtPct(se.chance())).withStyle(ChatFormatting.LIGHT_PURPLE)));
                if (0.999f > se.chance()) sb.setOverlay(chanceBadge(se.chance()), 0, 0);
            }
        }
    }
}
