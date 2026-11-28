package com.guzhenren.data;

import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuCategory;
import com.guzhenren.api.GuPath;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * Định nghĩa thông số gốc của một loài Cổ Trùng (đọc từ data/guzhenren/gu_worms/*.json).
 */
public record GuDefinition(
        ResourceLocation itemId,
        CultivationRank rank,
        GuPath path,
        GuCategory category,
        float baseEssenceCost,
        int cooldownTicks,
        ResourceLocation feedItem,
        float feedRestoreAmount,
        float hungerDecayPerDay,
        String actionType,
        float baseMagnitude,
        boolean oneTimeConsumable
) {
    public static final Codec<GuDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("item").forGetter(GuDefinition::itemId),
            CultivationRank.CODEC.fieldOf("rank").forGetter(GuDefinition::rank),
            GuPath.CODEC.fieldOf("path").forGetter(GuDefinition::path),
            GuCategory.CODEC.fieldOf("category").forGetter(GuDefinition::category),
            Codec.FLOAT.fieldOf("essence_cost").forGetter(GuDefinition::baseEssenceCost),
            Codec.INT.fieldOf("cooldown_ticks").forGetter(GuDefinition::cooldownTicks),
            ResourceLocation.CODEC.fieldOf("feed_item").forGetter(GuDefinition::feedItem),
            Codec.FLOAT.optionalFieldOf("feed_restore", 35.0f).forGetter(GuDefinition::feedRestoreAmount),
            Codec.FLOAT.optionalFieldOf("hunger_decay_per_day", 25.0f).forGetter(GuDefinition::hungerDecayPerDay),
            Codec.STRING.fieldOf("action_type").forGetter(GuDefinition::actionType),
            Codec.FLOAT.optionalFieldOf("magnitude", 6.0f).forGetter(GuDefinition::baseMagnitude),
            Codec.BOOL.optionalFieldOf("consumable", false).forGetter(GuDefinition::oneTimeConsumable)
    ).apply(instance, GuDefinition::new));
}
