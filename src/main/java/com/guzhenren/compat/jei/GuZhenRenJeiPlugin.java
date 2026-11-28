package com.guzhenren.compat.jei;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.data.KillerMoveDefinition;
import com.guzhenren.registry.ModDatapackRegistries;
import com.guzhenren.registry.ModItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/**
 * Tích hợp JEI (Just Enough Items) chính thức cho Cổ Chân Nhân:
 * - Danh mục 1: Đỉnh Lô Hợp Luyện Cổ (Cổ Phương)
 * - Danh mục 2: Phàm Đạo Sát Chiêu (Cốt Lõi + Phụ Cổ)
 * - Danh mục 3: Thực Phổ Nuôi Cổ (Thức ăn & Chu kỳ đói)
 */
@JeiPlugin
public class GuZhenRenJeiPlugin implements IModPlugin {
    public static final ResourceLocation PLUGIN_UID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "jei_plugin");

    public static final RecipeType<GuRefinementRecipe> REFINEMENT_TYPE =
            RecipeType.create(GuZhenRenMod.MOD_ID, "refinement", GuRefinementRecipe.class);

    public static final RecipeType<KillerMoveDefinition> KILLER_MOVE_TYPE =
            RecipeType.create(GuZhenRenMod.MOD_ID, "killer_moves", KillerMoveDefinition.class);

    public static final RecipeType<GuDefinition> FEEDING_TYPE =
            RecipeType.create(GuZhenRenMod.MOD_ID, "gu_feeding", GuDefinition.class);

    private static final ResourceLocation SLOT_TEX =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "textures/gui/hud_slot_24.png");

    @Override
    public ResourceLocation getPluginUid() {
        return PLUGIN_UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper guiHelper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new RefinementJeiCategory(guiHelper),
                new KillerMoveJeiCategory(guiHelper),
                new FeedingJeiCategory(guiHelper)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;

        mc.level.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY)
                .ifPresent(reg -> registration.addRecipes(REFINEMENT_TYPE, reg.stream().toList()));

        mc.level.registryAccess().registry(ModDatapackRegistries.KILLER_MOVES_KEY)
                .ifPresent(reg -> registration.addRecipes(KILLER_MOVE_TYPE, reg.stream().toList()));

        mc.level.registryAccess().registry(ModDatapackRegistries.GU_WORMS_KEY)
                .ifPresent(reg -> registration.addRecipes(FEEDING_TYPE, reg.stream().toList()));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModItems.REFINEMENT_CAULDRON_ITEM.get()), REFINEMENT_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.REN_ZU_BOOK.get()), REFINEMENT_TYPE, KILLER_MOVE_TYPE, FEEDING_TYPE);
    }

    // ==================== 1. ĐỈNH LÔ HỢP LUYỆN ====================
    private static final class RefinementJeiCategory implements IRecipeCategory<GuRefinementRecipe> {
        private final IDrawable icon;

        RefinementJeiCategory(IGuiHelper helper) {
            this.icon = helper.createDrawableItemStack(new ItemStack(ModItems.REFINEMENT_CAULDRON_ITEM.get()));
        }

        @Override
        public RecipeType<GuRefinementRecipe> getRecipeType() {
            return REFINEMENT_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.guzhenren.category.refinement");
        }

        @Override
        public int getWidth() {
            return 162;
        }

        @Override
        public int getHeight() {
            return 66;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, GuRefinementRecipe recipe, IFocusGroup focuses) {
            Item primary = BuiltInRegistries.ITEM.get(recipe.primaryGu());
            Item result = BuiltInRegistries.ITEM.get(recipe.resultGu());

            builder.addInputSlot(10, 26).addItemStack(new ItemStack(primary));

            List<ResourceLocation> secs = recipe.secondaryIngredients();
            for (int i = 0; i < secs.size(); i++) {
                Item secItem = BuiltInRegistries.ITEM.get(secs.get(i));
                if (secItem != Items.AIR) {
                    builder.addInputSlot(40 + i * 20, 6).addItemStack(new ItemStack(secItem));
                }
            }

            builder.addOutputSlot(132, 26).addItemStack(new ItemStack(result));
        }

        @Override
        public void draw(GuRefinementRecipe recipe, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
            graphics.fill(0, 0, getWidth(), getHeight(), 0xEE0D151F);
            graphics.renderOutline(0, 0, getWidth(), getHeight(), 0xFFC8A24A);

            graphics.blit(SLOT_TEX, 6, 22, 0, 0, 24, 24, 24, 24);
            for (int i = 0; i < recipe.secondaryIngredients().size(); i++) {
                com.guzhenren.client.gui.JadeUi.slot18(graphics, 40 + i * 20, 6);
            }
            graphics.blit(SLOT_TEX, 128, 22, 0, 0, 24, 24, 24, 24);

            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, "═══▶", 66, 30, 0xFFFFD700, true);
            String info = String.format("%s | %.0f%% | %.0f CN",
                    Component.translatable(recipe.minRank().getTranslationKey()).getString(),
                    recipe.baseSuccessChance() * 100f,
                    recipe.essenceCost());
            graphics.drawString(font, info, 8, 52, 0xFF76D7EA, false);
        }
    }

    // ==================== 2. PHÀM ĐẠO SÁT CHIÊU ====================
    private static final class KillerMoveJeiCategory implements IRecipeCategory<KillerMoveDefinition> {
        private final IDrawable icon;

        KillerMoveJeiCategory(IGuiHelper helper) {
            this.icon = helper.createDrawableItemStack(new ItemStack(ModItems.ALL_OUT_EFFORT_GU.get()));
        }

        @Override
        public RecipeType<KillerMoveDefinition> getRecipeType() {
            return KILLER_MOVE_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.guzhenren.category.killer_moves");
        }

        @Override
        public int getWidth() {
            return 162;
        }

        @Override
        public int getHeight() {
            return 64;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, KillerMoveDefinition move, IFocusGroup focuses) {
            Item core = BuiltInRegistries.ITEM.get(move.coreGu());
            builder.addSlot(RecipeIngredientRole.INPUT, 12, 22).addItemStack(new ItemStack(core));

            for (int i = 0; i < move.supportGus().size(); i++) {
                Item sup = BuiltInRegistries.ITEM.get(move.supportGus().get(i));
                builder.addSlot(RecipeIngredientRole.INPUT, 52 + i * 24, 22).addItemStack(new ItemStack(sup));
            }
        }

        @Override
        public void draw(KillerMoveDefinition move, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
            graphics.fill(0, 0, getWidth(), getHeight(), 0xEE0D151F);
            graphics.renderOutline(0, 0, getWidth(), getHeight(), 0xFFC8A24A);

            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, Component.translatable(move.translationKey()), 6, 6, 0xFFFFE082, true);

            graphics.blit(SLOT_TEX, 8, 18, 0, 0, 24, 24, 24, 24);
            graphics.drawString(font, "+", 38, 26, 0xFF2ECC71, true);
            for (int i = 0; i < move.supportGus().size(); i++) {
                graphics.blit(SLOT_TEX, 48 + i * 24, 18, 0, 0, 24, 24, 24, 24);
            }

            String meta = String.format("%s | Uy lực: %.0f | %.0f CN",
                    Component.translatable(move.minRank().getTranslationKey()).getString(),
                    move.basePower(), move.essenceCost());
            graphics.drawString(font, meta, 6, 49, 0xFFAED6F1, false);
        }
    }

    // ==================== 3. THỰC PHỔ NUÔI CỔ ====================
    private static final class FeedingJeiCategory implements IRecipeCategory<GuDefinition> {
        private final IDrawable icon;

        FeedingJeiCategory(IGuiHelper helper) {
            this.icon = helper.createDrawableItemStack(new ItemStack(ModItems.MOON_ORCHID_PETAL.get()));
        }

        @Override
        public RecipeType<GuDefinition> getRecipeType() {
            return FEEDING_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.guzhenren.category.feeding");
        }

        @Override
        public int getWidth() {
            return 162;
        }

        @Override
        public int getHeight() {
            return 52;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, GuDefinition def, IFocusGroup focuses) {
            Item gu = BuiltInRegistries.ITEM.get(def.itemId());
            Item food = BuiltInRegistries.ITEM.get(def.feedItem());
            builder.addSlot(RecipeIngredientRole.CATALYST, 14, 16).addItemStack(new ItemStack(gu));
            builder.addSlot(RecipeIngredientRole.INPUT, 60, 16).addItemStack(new ItemStack(food));
        }

        @Override
        public void draw(GuDefinition def, IRecipeSlotsView recipeSlotsView, GuiGraphics graphics, double mouseX, double mouseY) {
            graphics.fill(0, 0, getWidth(), getHeight(), 0xEE0D151F);
            graphics.renderOutline(0, 0, getWidth(), getHeight(), 0xFFC8A24A);
            graphics.blit(SLOT_TEX, 10, 12, 0, 0, 24, 24, 24, 24);
            graphics.blit(SLOT_TEX, 56, 12, 0, 0, 24, 24, 24, 24);

            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, "◀ Ăn", 36, 20, 0xFF2ECC71, false);
            graphics.drawString(font, String.format("Hồi: +%.0f%% No", def.feedRestoreAmount()), 86, 12, 0xFFA9DFBF, false);
            graphics.drawString(font, String.format("Đói: -%.0f%%/ngày", def.hungerDecayPerDay()), 86, 26, 0xFFF9E79F, false);
        }
    }
}
