package com.guzhenren.data;

import com.guzhenren.api.GuPath;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Một Sát Chiêu đã được Cổ Sư lắp ghép trong Không Khiếu (hỗ trợ cả bí kíp chuẩn lẫn Sát Chiêu tự chế Modular).
 */
public record AssembledKillerMove(
        String displayName,
        GuPath path,
        int coreSlot,
        List<Integer> supportSlots,
        @Nullable ResourceLocation matchedRecipeId,
        float essenceCost,
        int cooldownTicks,
        float powerMultiplier
) {
    public static final StreamCodec<FriendlyByteBuf, AssembledKillerMove> STREAM_CODEC = new StreamCodec<>() {
        @Override
        public AssembledKillerMove decode(FriendlyByteBuf buf) {
            String name = buf.readUtf();
            GuPath path = GuPath.STREAM_CODEC.decode(buf);
            int coreSlot = buf.readVarInt();
            int size = buf.readVarInt();
            List<Integer> supports = new ArrayList<>(size);
            for (int i = 0; i < size; i++) {
                supports.add(buf.readVarInt());
            }
            boolean hasRecipe = buf.readBoolean();
            ResourceLocation recipeId = hasRecipe ? buf.readResourceLocation() : null;
            float essenceCost = buf.readFloat();
            int cooldown = buf.readVarInt();
            float mult = buf.readFloat();
            return new AssembledKillerMove(name, path, coreSlot, List.copyOf(supports), recipeId, essenceCost, cooldown, mult);
        }

        @Override
        public void encode(FriendlyByteBuf buf, AssembledKillerMove value) {
            buf.writeUtf(value.displayName);
            GuPath.STREAM_CODEC.encode(buf, value.path);
            buf.writeVarInt(value.coreSlot);
            buf.writeVarInt(value.supportSlots.size());
            for (int slot : value.supportSlots) {
                buf.writeVarInt(slot);
            }
            buf.writeBoolean(value.matchedRecipeId != null);
            if (value.matchedRecipeId != null) {
                buf.writeResourceLocation(value.matchedRecipeId);
            }
            buf.writeFloat(value.essenceCost);
            buf.writeVarInt(value.cooldownTicks);
            buf.writeFloat(value.powerMultiplier);
        }
    };

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("DisplayName", displayName);
        tag.putString("Path", path.getSerializedName());
        tag.putInt("CoreSlot", coreSlot);
        tag.put("SupportSlots", new IntArrayTag(supportSlots.stream().mapToInt(Integer::intValue).toArray()));
        if (matchedRecipeId != null) {
            tag.putString("RecipeId", matchedRecipeId.toString());
        }
        tag.putFloat("EssenceCost", essenceCost);
        tag.putInt("CooldownTicks", cooldownTicks);
        tag.putFloat("PowerMultiplier", powerMultiplier);
        return tag;
    }

    public static AssembledKillerMove load(CompoundTag tag) {
        String name = tag.getString("DisplayName");
        GuPath path = GuPath.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, net.minecraft.nbt.StringTag.valueOf(tag.getString("Path")))
                .result().orElse(GuPath.MOON);
        int core = tag.getInt("CoreSlot");
        int[] arr = tag.getIntArray("SupportSlots");
        List<Integer> supports = new ArrayList<>(arr.length);
        for (int s : arr) {
            supports.add(s);
        }
        ResourceLocation recipeId = tag.contains("RecipeId") ? ResourceLocation.tryParse(tag.getString("RecipeId")) : null;
        float cost = tag.getFloat("EssenceCost");
        int cd = tag.getInt("CooldownTicks");
        float mult = tag.getFloat("PowerMultiplier");
        return new AssembledKillerMove(name, path, core, List.copyOf(supports), recipeId, cost, cd, mult);
    }
}
