package com.guzhenren.data;

import com.guzhenren.api.CultivationRank;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Công thức Hợp Luyện Cổ (Cổ Phương - đọc từ data/guzhenren/refinement_recipes/*.json).
 */
public record GuRefinementRecipe(
        ResourceLocation id,
        ResourceLocation resultGu,
        ResourceLocation primaryGu,
        List<ResourceLocation> secondaryIngredients,
        CultivationRank minRank,
        float essenceCost,
        float baseSuccessChance,
        float backlashDamage,
        boolean requiresUnlock
) {
    public static final Codec<GuRefinementRecipe> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(GuRefinementRecipe::id),
            ResourceLocation.CODEC.fieldOf("result_gu").forGetter(GuRefinementRecipe::resultGu),
            ResourceLocation.CODEC.fieldOf("primary_gu").forGetter(GuRefinementRecipe::primaryGu),
            ResourceLocation.CODEC.listOf().fieldOf("secondary_ingredients").forGetter(GuRefinementRecipe::secondaryIngredients),
            CultivationRank.CODEC.fieldOf("min_rank").forGetter(GuRefinementRecipe::minRank),
            Codec.FLOAT.fieldOf("essence_cost").forGetter(GuRefinementRecipe::essenceCost),
            Codec.FLOAT.fieldOf("base_success_chance").forGetter(GuRefinementRecipe::baseSuccessChance),
            Codec.FLOAT.optionalFieldOf("backlash_damage", 4.0f).forGetter(GuRefinementRecipe::backlashDamage),
            Codec.BOOL.optionalFieldOf("requires_unlock", false).forGetter(GuRefinementRecipe::requiresUnlock)
    ).apply(instance, GuRefinementRecipe::new));
}
