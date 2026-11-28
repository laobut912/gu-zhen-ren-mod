package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.attachment.ApertureData;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, GuZhenRenMod.MOD_ID);

    public static final Supplier<AttachmentType<ApertureData>> APERTURE =
            ATTACHMENT_TYPES.register("aperture", () -> AttachmentType.serializable(ApertureData::new).copyOnDeath().build());

    private ModAttachments() {}

    public static ApertureData getAperture(Player player) {
        return player.getData(APERTURE);
    }

    public static void register(IEventBus eventBus) {
        ATTACHMENT_TYPES.register(eventBus);
    }
}
