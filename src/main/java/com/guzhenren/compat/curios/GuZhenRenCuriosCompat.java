package com.guzhenren.compat.curios;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.guzhenren.GuZhenRenMod;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.config.GuZhenRenConfig;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * Tích hợp Curios API cho Thiên Nguyên Bảo Liên (tự sinh Chân Nguyên mỗi giây) và Hoa Bố Túi Cổ (+Giáp & Hộ thân).
 * Chỉ kích hoạt nội tại khi Cổ Trùng đã Luyện Hóa 100% và không bị suy yếu đói lả.
 */
public final class GuZhenRenCuriosCompat {
    private GuZhenRenCuriosCompat() {}

    public static boolean isCurioGuActive(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isPassiveActive();
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        // 1. Thiên Nguyên Bảo Liên: Đeo vào ô Charm của Curios -> tự hồi +2.5 Chân Nguyên mỗi giây!
        event.registerItem(
                CuriosCapability.ITEM,
                (stack, ctx) -> new ICurio() {
                    @Override
                    public ItemStack getStack() {
                        return stack;
                    }

                    @Override
                    public void curioTick(SlotContext slotContext) {
                        if (!(slotContext.entity() instanceof ServerPlayer player)) return;
                        if (!isCurioGuActive(stack)) return;
                        if (player.tickCount % 20 == 0) {
                            ApertureData ap = ModAttachments.getAperture(player);
                            if (ap.isAwakened() && ap.getCurrentEssence() < ap.getMaxEssence()) {
                                ap.restoreEssence(2.5f * GuZhenRenConfig.essenceRegenMult());
                                ModNetworking.syncAperture(player);
                            }
                        }
                        if (player.tickCount % 200 == 0) {
                            float decay = 0.25f * GuZhenRenConfig.hungerDecayMult();
                            if (decay > 0f) {
                                GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                                stack.set(ModDataComponents.GU_INSTANCE, inst.withHungerDecay(decay, 200));
                            }
                        }
                    }
                },
                ModItems.HEAVENLY_ESSENCE_TREASURE_LOTUS.get()
        );

        // 2. Hoa Bố Túi Cổ: Đeo vào ô Charm/Belt -> +2 Giáp hộ thân & giảm áp lực Không Khiếu
        event.registerItem(
                CuriosCapability.ITEM,
                (stack, ctx) -> new ICurio() {
                    @Override
                    public ItemStack getStack() {
                        return stack;
                    }

                    @Override
                    public void curioTick(SlotContext slotContext) {
                        if (!(slotContext.entity() instanceof ServerPlayer player)) return;
                        if (!isCurioGuActive(stack)) return;
                        if (player.tickCount % 40 == 0) {
                            ApertureData ap = ModAttachments.getAperture(player);
                            if (ap.isAwakened() && ap.getApertureStress() > 0f) {
                                ap.addApertureStress(-0.8f);
                                ModNetworking.syncAperture(player);
                            }
                        }
                        if (player.tickCount % 200 == 0) {
                            float decay = 0.15f * GuZhenRenConfig.hungerDecayMult();
                            if (decay > 0f) {
                                GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                                stack.set(ModDataComponents.GU_INSTANCE, inst.withHungerDecay(decay, 200));
                            }
                        }
                    }

                    @Override
                    public Multimap<Holder<Attribute>, AttributeModifier> getAttributeModifiers(SlotContext slotContext, ResourceLocation id) {
                        Multimap<Holder<Attribute>, AttributeModifier> map = HashMultimap.create();
                        if (isCurioGuActive(stack)) {
                            map.put(Attributes.ARMOR, new AttributeModifier(
                                    ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "flower_bag_armor"),
                                    2.0,
                                    AttributeModifier.Operation.ADD_VALUE
                            ));
                        }
                        return map;
                    }
                },
                ModItems.FLOWER_CLOTH_BAG_GU.get()
        );
    }
}
