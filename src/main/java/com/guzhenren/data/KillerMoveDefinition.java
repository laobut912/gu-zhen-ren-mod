package com.guzhenren.data;

import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuPath;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Định nghĩa Sát Chiêu công thức cố định chuẩn nguyên tác (data/guzhenren/killer_moves/*.json).
 */
public record KillerMoveDefinition(
        ResourceLocation id,
        String translationKey,
        GuPath path,
        CultivationRank minRank,
        ResourceLocation coreGu,
        List<ResourceLocation> supportGus,
        float essenceCost,
        int cooldownTicks,
        float backlashDamage,
        String effectType,
        float basePower
) {
    public static final Codec<KillerMoveDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("id").forGetter(KillerMoveDefinition::id),
            Codec.STRING.fieldOf("translation_key").forGetter(KillerMoveDefinition::translationKey),
            GuPath.CODEC.fieldOf("path").forGetter(KillerMoveDefinition::path),
            CultivationRank.CODEC.fieldOf("min_rank").forGetter(KillerMoveDefinition::minRank),
            ResourceLocation.CODEC.fieldOf("core_gu").forGetter(KillerMoveDefinition::coreGu),
            ResourceLocation.CODEC.listOf().fieldOf("support_gus").forGetter(KillerMoveDefinition::supportGus),
            Codec.FLOAT.fieldOf("essence_cost").forGetter(KillerMoveDefinition::essenceCost),
            Codec.INT.fieldOf("cooldown_ticks").forGetter(KillerMoveDefinition::cooldownTicks),
            Codec.FLOAT.optionalFieldOf("backlash_damage", 6.0f).forGetter(KillerMoveDefinition::backlashDamage),
            Codec.STRING.fieldOf("effect_type").forGetter(KillerMoveDefinition::effectType),
            Codec.FLOAT.fieldOf("base_power").forGetter(KillerMoveDefinition::basePower)
    ).apply(instance, KillerMoveDefinition::new));
}
