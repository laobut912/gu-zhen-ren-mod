package com.guzhenren.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * Dữ liệu trạng thái sống của từng cá thể Cổ Trùng (lưu qua Minecraft 1.21 DataComponent).
 */
public record GuInstanceData(
        float hunger,              // 0.0 -> 100.0 (dưới 30% suy yếu, về 0% quá lâu sẽ chết đói)
        float refinementProgress,  // 0.0 -> 100.0 (100% là đã luyện hóa hoàn toàn thành cổ của mình)
        boolean vitalGu,           // Bản Mệnh Cổ gắn liền sinh mệnh Cổ Sư
        int starvingTicks          // Số tick đã ở mức hunger == 0
) {
    public static final GuInstanceData DEFAULT_TAMED = new GuInstanceData(100.0f, 100.0f, false, 0);
    public static final GuInstanceData WILD_CAPTURED = new GuInstanceData(80.0f, 20.0f, false, 0);

    public static final Codec<GuInstanceData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("hunger").forGetter(GuInstanceData::hunger),
            Codec.FLOAT.fieldOf("refinement_progress").forGetter(GuInstanceData::refinementProgress),
            Codec.BOOL.fieldOf("vital_gu").forGetter(GuInstanceData::vitalGu),
            Codec.INT.fieldOf("starving_ticks").forGetter(GuInstanceData::starvingTicks)
    ).apply(instance, GuInstanceData::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, GuInstanceData> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, GuInstanceData::hunger,
            ByteBufCodecs.FLOAT, GuInstanceData::refinementProgress,
            ByteBufCodecs.BOOL, GuInstanceData::vitalGu,
            ByteBufCodecs.VAR_INT, GuInstanceData::starvingTicks,
            GuInstanceData::new
    );

    public boolean isFullyRefined() {
        return refinementProgress >= 99.9f;
    }

    public boolean isWeakened() {
        return hunger < 30.0f;
    }

    /** Cổ Trùng chỉ kích hoạt hiệu ứng thụ động (Curios / Linh Liên) khi đã Luyện Hóa 100% và không suy yếu. */
    public boolean isPassiveActive() {
        return isFullyRefined() && !isWeakened();
    }

    public float getPowerFactor() {
        return isWeakened() ? 0.5f : 1.0f;
    }

    public GuInstanceData withFeed(float amount) {
        return new GuInstanceData(Math.clamp(hunger + amount, 0.0f, 100.0f), refinementProgress, vitalGu, 0);
    }

    public GuInstanceData withHungerDecay(float decay, int extraStarvingTicks) {
        float nextHunger = Math.clamp(hunger - decay, 0.0f, 100.0f);
        int nextStarving = nextHunger <= 0.001f ? starvingTicks + extraStarvingTicks : 0;
        return new GuInstanceData(nextHunger, refinementProgress, vitalGu, nextStarving);
    }

    public GuInstanceData withRefinementAdded(float delta) {
        return new GuInstanceData(hunger, Math.clamp(refinementProgress + delta, 0.0f, 100.0f), vitalGu, starvingTicks);
    }

    public GuInstanceData withVital(boolean vital) {
        return new GuInstanceData(hunger, refinementProgress, vital, starvingTicks);
    }
}
