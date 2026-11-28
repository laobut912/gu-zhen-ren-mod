package com.guzhenren.content.killermove;

import com.guzhenren.api.GuCategory;
import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.gu.GuActionEngine;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.AssembledKillerMove;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.data.KillerMoveDefinition;
import com.guzhenren.registry.ModAttachments;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModDatapackRegistries;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.*;

/**
 * Bộ máy lắp ghép & thi triển Sát Chiêu (Killer Moves):
 * Hỗ trợ song song:
 * 1) Sát Chiêu công thức chuẩn nguyên tác trong JSON (data/guzhenren/killer_moves/*.json)
 * 2) Sát Chiêu tự chế Modular (kết hợp 1 Cổ Cốt Lõi + 1..4 Phụ Cổ tạo hiệu ứng tổng hợp!)
 */
public final class KillerMoveEngine {
    private KillerMoveEngine() {}

    public static Optional<AssembledKillerMove> assembleFromAperture(
            ServerPlayer player,
            int coreSlot,
            List<Integer> supportSlots
    ) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened()) return Optional.empty();
        if (coreSlot < 0 || coreSlot >= ApertureData.GU_SLOTS) return Optional.empty();

        ItemStack coreStack = aperture.getStoredGu().get(coreSlot);
        if (!(coreStack.getItem() instanceof GuWormItem coreGu)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.invalid_core_gu"), true);
            return Optional.empty();
        }
        if (!coreStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isFullyRefined()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_not_refined"), true);
            return Optional.empty();
        }

        List<Integer> validSupports = supportSlots.stream()
                .distinct()
                .filter(s -> s >= 0 && s < ApertureData.GU_SLOTS && s != coreSlot)
                .filter(s -> {
                    ItemStack st = aperture.getStoredGu().get(s);
                    return st.getItem() instanceof GuWormItem
                            && st.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).isFullyRefined();
                })
                .limit(4)
                .toList();

        if (validSupports.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.need_support_gu"), true);
            return Optional.empty();
        }

        ResourceLocation coreId = BuiltInRegistries.ITEM.getKey(coreGu);
        List<ResourceLocation> supportIds = validSupports.stream()
                .map(s -> BuiltInRegistries.ITEM.getKey(aperture.getStoredGu().get(s).getItem()))
                .toList();

        // 1. Kiểm tra xem có khớp Sát Chiêu kinh điển trong Datapack không
        Optional<Registry<KillerMoveDefinition>> regOpt = player.registryAccess().registry(ModDatapackRegistries.KILLER_MOVES_KEY);
        if (regOpt.isPresent()) {
            for (KillerMoveDefinition def : regOpt.get()) {
                if (def.coreGu().equals(coreId) && matchesUnordered(def.supportGus(), supportIds)) {
                    if (aperture.getRank().getLevel() < def.minRank().getLevel()) {
                        player.displayClientMessage(Component.translatable("message.guzhenren.rank_too_low_killermove",
                                Component.translatable(def.minRank().getTranslationKey())), true);
                        return Optional.empty();
                    }
                    AssembledKillerMove canonical = new AssembledKillerMove(
                            def.translationKey(),
                            def.path(),
                            coreSlot,
                            validSupports,
                            def.id(),
                            def.essenceCost(),
                            def.cooldownTicks(),
                            2.25f
                    );
                    aperture.addOrReplaceKillerMove(canonical);
                    player.sendSystemMessage(Component.translatable("message.guzhenren.killermove_canonical_assembled",
                            Component.translatable(def.translationKey())));
                    return Optional.of(canonical);
                }
            }
        }

        // 2. Không khớp công thức cố định -> Lắp ghép Sát Chiêu tự chế (Modular Synthesis)!
        GuPath path = coreGu.getDefaultPath();
        float totalCost = 10.0f * coreGu.getDefaultRank().getLevel();
        float powerMult = 1.35f;
        for (int s : validSupports) {
            GuWormItem sup = (GuWormItem) aperture.getStoredGu().get(s).getItem();
            totalCost += 5.5f * sup.getDefaultRank().getLevel();
            powerMult += sup.getDefaultPath() == path ? 0.35f : 0.2f;
        }
        int cd = 80 + validSupports.size() * 20;
        String customName = coreStack.getHoverName().getString() + " - Sát Chiêu (" + (validSupports.size() + 1) + " Cổ)";
        AssembledKillerMove modular = new AssembledKillerMove(
                customName,
                path,
                coreSlot,
                validSupports,
                null,
                totalCost,
                cd,
                powerMult
        );
        aperture.addOrReplaceKillerMove(modular);
        player.sendSystemMessage(Component.translatable("message.guzhenren.killermove_modular_assembled", customName));
        return Optional.of(modular);
    }

    public static boolean castSelectedKillerMove(ServerPlayer player) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
            return false;
        }
        if (aperture.getKillerMoves().isEmpty()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.no_killermove_assembled"), true);
            return false;
        }

        int idx = Math.clamp(aperture.getSelectedKillerMoveIndex(), 0, aperture.getKillerMoves().size() - 1);
        AssembledKillerMove move = aperture.getKillerMoves().get(idx);

        // Xác minh Cổ Cốt Lõi & toàn bộ Phụ Cổ vẫn còn trong Không Khiếu và chưa hồi chiêu
        ItemStack coreStack = aperture.getStoredGu().get(move.coreSlot());
        if (!(coreStack.getItem() instanceof GuWormItem coreGu)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.killermove_missing_gu"), true);
            return false;
        }
        if (player.getCooldowns().isOnCooldown(coreGu)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_on_cooldown"), true);
            return false;
        }

        List<GuWormItem> supportItems = new ArrayList<>();
        for (int supSlot : move.supportSlots()) {
            ItemStack st = aperture.getStoredGu().get(supSlot);
            if (!(st.getItem() instanceof GuWormItem supGu)) {
                player.displayClientMessage(Component.translatable("message.guzhenren.killermove_missing_gu"), true);
                return false;
            }
            if (player.getCooldowns().isOnCooldown(supGu)) {
                player.displayClientMessage(Component.translatable("message.guzhenren.gu_on_cooldown"), true);
                return false;
            }
            supportItems.add(supGu);
        }

        float effectiveCost = aperture.calculateEffectiveEssenceCost(coreGu.getDefaultRank(), move.path(), move.essenceCost());
        if (!aperture.consumeEssence(effectiveCost)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_essence",
                    String.format("%.1f", effectiveCost)), true);
            return false;
        }

        ServerLevel level = player.serverLevel();
        // Áp lực Không Khiếu khi đồng thời thôi động nhiều cổ trùng!
        float stressAdded = 6.0f + move.supportSlots().size() * 4.5f;
        if (aperture.getApertureStress() + stressAdded >= 100.0f) {
            // SÁT CHIÊU PHẢN PHỆ!
            aperture.addApertureStress(15.0f);
            player.hurt(level.damageSources().magic(), 7.0f);
            level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 0.7f);
            player.sendSystemMessage(Component.translatable("message.guzhenren.killermove_backlash"));
            return false;
        }
        aperture.addApertureStress(stressAdded);

        float daoMultiplier = aperture.computePathPowerMultiplier(move.path());
        Optional<GuDefinition> coreDef = ModDatapackRegistries.findGuDefinition(player.registryAccess(), coreGu);
        float baseMag = coreDef.map(GuDefinition::baseMagnitude).orElse(8.0f + coreGu.getDefaultRank().getLevel() * 4.0f);
        float totalPower = baseMag * move.powerMultiplier() * daoMultiplier;

        // Nếu là Sát Chiêu kinh điển trong Datapack -> thực thi hiệu ứng đặc biệt!
        if (move.matchedRecipeId() != null) {
            Optional<KillerMoveDefinition> kmDef = player.registryAccess()
                    .registry(ModDatapackRegistries.KILLER_MOVES_KEY)
                    .flatMap(r -> r.stream().filter(d -> d.id().equals(move.matchedRecipeId())).findFirst());
            if (kmDef.isPresent()) {
                executeCanonicalKillerMove(player, level, aperture, kmDef.get(), totalPower);
            } else {
                executeModularKillerMove(player, level, aperture, coreStack, coreGu, supportItems, totalPower);
            }
        } else {
            executeModularKillerMove(player, level, aperture, coreStack, coreGu, supportItems, totalPower);
        }

        // Đặt hồi chiêu & tiêu hao chút độ no trên các cổ tham gia
        player.getCooldowns().addCooldown(coreGu, move.cooldownTicks());
        GuInstanceData coreInst = coreStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        coreStack.set(ModDataComponents.GU_INSTANCE, coreInst.withHungerDecay(2.0f, 0));

        for (int supSlot : move.supportSlots()) {
            ItemStack supStack = aperture.getStoredGu().get(supSlot);
            GuWormItem supGu = (GuWormItem) supStack.getItem();
            player.getCooldowns().addCooldown(supGu, move.cooldownTicks() / 2);
            GuInstanceData supInst = supStack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
            supStack.set(ModDataComponents.GU_INSTANCE, supInst.withHungerDecay(1.5f, 0));
        }

        Component title = move.matchedRecipeId() != null
                ? Component.translatable(move.displayName())
                : Component.literal(move.displayName());
        player.displayClientMessage(Component.translatable("message.guzhenren.killermove_cast", title), true);
        return true;
    }

    private static void executeCanonicalKillerMove(
            ServerPlayer player,
            ServerLevel level,
            ApertureData aperture,
            KillerMoveDefinition def,
            float scaledPower
    ) {
        float power = Math.max(def.basePower(), scaledPower);
        switch (def.effectType()) {
            // 1. Nguyệt Toàn Loạn Vũ (Moon Blade Storm): Bắn chùm 3 luồng Nguyệt Nhận xuyên thấu + tốc độ bóng trăng!
            case "moon_blade_storm" -> {
                GuActionEngine.fireCrescentBeam(player, level, 22.0, power, true, ParticleTypes.END_ROD, 0.0f);
                AABB around = player.getBoundingBox().inflate(9.0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, around, t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
                    e.hurt(level.damageSources().indirectMagic(player, player), power * 0.65f);
                }
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 50, 2.5, 0.8, 2.5, 0.12);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.9f, 1.4f);
            }

            // 2. Vạn Thú Bôn Đằng (Myriad Beast Stampede): Đại chấn địa Lực Đạo + hộ thể Bạch Ngọc!
            case "myriad_beast_stampede" -> {
                GuActionEngine.unleashStrengthShockwave(player, level, 9.0, power * 1.35f, 2.0);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
                level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.0f, 0.85f);
            }

            // 3. Huyết Nhận Phong Bạo (Blood Torrent Slash): Bão trảm kích hút máu diện rộng!
            case "blood_torrent_storm" -> {
                aperture.addDemonicScore(5);
                AABB bloodZone = player.getBoundingBox().inflate(10.0);
                float totalHealed = 0.0f;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, bloodZone, t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
                    if (e.hurt(level.damageSources().indirectMagic(player, player), power)) {
                        totalHealed += power * 0.3f;
                    }
                }
                if (totalHealed > 0.0f) {
                    player.heal(Math.min(16.0f, totalHealed));
                }
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 80, 3.5, 1.0, 3.5, 0.15);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SHOOT, SoundSource.PLAYERS, 0.9f, 0.75f);
            }

            // 4. Băng Hỏa Lưỡng Trọng Thiên (Frostfire Cataclysm): Nổ Băng - Hỏa giao thoa!
            case "frostfire_cataclysm" -> {
                AABB area = player.getBoundingBox().inflate(8.5);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
                    e.hurt(level.damageSources().indirectMagic(player, player), power * 1.25f);
                    e.igniteForSeconds(6);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 2));
                }
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.0, player.getZ(), 45, 3.0, 0.8, 3.0, 0.1);
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 45, 3.0, 0.8, 3.0, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.9f, 1.1f);
            }

            // 5. Bạt Sơn Khai Thiên Chưởng (Ngũ Chuyển Lực Đạo)
            case "mountain_shattering_palm" -> {
                com.guzhenren.registry.ModEntities.spawnBeastPhantom(level, player, 60);
                GuActionEngine.unleashStrengthShockwave(player, level, 13.0, power * 1.65f, 2.4);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, 3));
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 2));
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1.0, player.getZ(), 3, 2.0, 0.8, 2.0, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.3f, 0.65f);
            }

            // 6. Huyết Hải Thao Thiên Trận (Ngũ Chuyển Huyết Đạo)
            case "crimson_blood_sea_domain" -> {
                aperture.addDemonicScore(8);
                AABB zone = player.getBoundingBox().inflate(14.0);
                float healPool = 0.0f;
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, zone, t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
                    if (e.hurt(level.damageSources().indirectMagic(player, player), power * 1.55f)) {
                        e.addEffect(new MobEffectInstance(MobEffects.WITHER, 180, 2));
                        healPool += 3.5f;
                    }
                }
                if (healPool > 0.0f) {
                    player.heal(Math.min(20.0f, healPool));
                }
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.2, player.getZ(), 140, 5.5, 1.5, 5.5, 0.25);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.9f, 1.15f);
            }

            // 7. Băng Hỏa Cửu Trọng Thiên (Ngũ Chuyển Băng - Viêm - Hộ Thể)
            case "absolute_frost_inferno" -> {
                AABB area = player.getBoundingBox().inflate(12.0);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area, t -> t != player && t.isAlive() && !t.isAlliedTo(player))) {
                    e.hurt(level.damageSources().indirectMagic(player, player), power * 1.6f);
                    e.igniteForSeconds(10);
                    e.setTicksFrozen(360);
                    e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 220, 4));
                }
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 2));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                level.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 1.2, player.getZ(), 75, 4.5, 1.2, 4.5, 0.16);
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.2, player.getZ(), 75, 4.5, 1.2, 4.5, 0.16);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 1.0f, 0.9f);
            }

            default -> GuActionEngine.executeAction(player, level, aperture, ItemStack.EMPTY, "moon_blade", power, def.path());
        }
    }

    private static void executeModularKillerMove(
            ServerPlayer player,
            ServerLevel level,
            ApertureData aperture,
            ItemStack coreStack,
            GuWormItem coreGu,
            List<GuWormItem> supports,
            float totalPower
    ) {
        Optional<GuDefinition> coreDef = ModDatapackRegistries.findGuDefinition(player.registryAccess(), coreGu);
        String actionType = coreDef.map(GuDefinition::actionType).orElse(coreGu.getDefaultActionType());

        // Thực thi hiệu ứng Cổ Cốt Lõi với uy lực khuếch đại
        GuActionEngine.executeAction(player, level, aperture, coreStack, actionType, totalPower, coreGu.getDefaultPath());

        // Bổ sung hiệu ứng biến thể từ từng Phụ Cổ!
        for (GuWormItem sup : supports) {
            GuCategory cat = sup.getDefaultCategory();
            switch (cat) {
                case DEFENSE -> player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0));
                case MOVEMENT -> player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
                case HEALING -> player.heal(3.0f);
                case RECON -> {
                    for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(20.0), t -> t != player)) {
                        e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0));
                    }
                }
                case ATTACK -> {
                    if (sup.getDefaultPath() == GuPath.BLOOD) {
                        player.heal(2.5f);
                    } else {
                        GuActionEngine.unleashStrengthShockwave(player, level, 4.5, totalPower * 0.35f, 0.6);
                    }
                }
                case CULTIVATION -> aperture.restoreEssence(4.0f);
            }
        }
        level.sendParticles(ParticleTypes.ENCHANTED_HIT, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.8, 0.8, 0.8, 0.2);
    }

    private static boolean matchesUnordered(List<ResourceLocation> expected, List<ResourceLocation> actual) {
        if (expected.size() != actual.size()) return false;
        List<ResourceLocation> copy = new ArrayList<>(actual);
        for (ResourceLocation req : expected) {
            if (!copy.remove(req)) return false;
        }
        return copy.isEmpty();
    }
}
