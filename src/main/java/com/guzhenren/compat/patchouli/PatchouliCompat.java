package com.guzhenren.compat.patchouli;

import com.guzhenren.GuZhenRenMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import vazkii.patchouli.api.PatchouliAPI;

public final class PatchouliCompat {
    public static final ResourceLocation BOOK_ID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "ren_zu_biography");

    private PatchouliCompat() {}

    public static void openBook(ServerPlayer player) {
        PatchouliAPI.get().openBookGUI(player, BOOK_ID);
    }
}
