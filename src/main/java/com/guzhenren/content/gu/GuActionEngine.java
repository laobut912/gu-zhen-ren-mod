package com.guzhenren.content.gu;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.api.CultivationRank;
import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.data.GuRefinementRecipe;
import com.guzhenren.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Bộ máy xử lý kích hoạt toàn bộ Cổ Trùng trong Cổ Chân Nhân.
 * Kết hợp dữ liệu JSON Datapack (GuDefinition), độ no cá thể, Chân Nguyên theo Chuyển số và cộng hưởng Đạo Ngân.
 */
public final class GuActionEngine {
    private static final ResourceLocation BLACK_BOAR_MOD_ID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "black_boar_strength");
    private static final ResourceLocation WHITE_BOAR_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(GuZhenRenMod.MOD_ID, "white_boar_speed");

    private GuActionEngine() {}

    public static boolean activateSlot(ServerPlayer player, int slot) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
            return false;
        }
        if (slot < 0 || slot >= ApertureData.GU_SLOTS) return false;
        ItemStack stack = aperture.getStoredGu().get(slot);
        if (stack.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.empty_gu_slot", slot + 1), true);
            return false;
        }
        boolean ok = activateGuStack(player, stack, slot);
        if (ok && stack.isEmpty()) {
            aperture.getStoredGu().set(slot, ItemStack.EMPTY);
        }
        return ok;
    }

    public static boolean activateGuStack(ServerPlayer player, ItemStack stack, int apertureSlot) {
        if (!(stack.getItem() instanceof GuWormItem guItem)) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        ApertureData aperture = ModAttachments.getAperture(player);

        // 1. Trường hợp đặc biệt: Hy Vọng Cổ dùng để Khai Khiếu
        Optional<GuDefinition> defOpt = ModDatapackRegistries.findGuDefinition(player.registryAccess(), guItem);
        String actionType = defOpt.map(GuDefinition::actionType).orElse(guItem.getDefaultActionType());
        if ("awaken_hope".equals(actionType)) {
            if (aperture.isAwakened()) {
                player.displayClientMessage(Component.translatable("message.guzhenren.already_awakened"), true);
                return false;
            }
            aperture.awaken(level.random, ModGameRules.getMinimumAptitude(level.getGameRules()));
            level.playSound(null, player.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 1.2f);
            level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 40, 0.4, 0.6, 0.4, 0.15);
            player.sendSystemMessage(Component.translatable(
                    "message.guzhenren.awaken_success",
                    Component.translatable(aperture.getAptitudeGrade().getTranslationKey()),
                    aperture.getAptitudePercent()
            ));
            if (!aperture.getExtremePhysiqueId().isEmpty()) {
                player.sendSystemMessage(Component.translatable(
                        "message.guzhenren.extreme_physique_warning",
                        Component.translatable("physique.guzhenren." + aperture.getExtremePhysiqueId())
                ));
            }
            return true;
        }

        if (!aperture.isAwakened()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_awakened"), true);
            return false;
        }

        if (player.getCooldowns().isOnCooldown(guItem)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_on_cooldown"), true);
            return false;
        }

        GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
        if (!inst.isFullyRefined()) {
            player.displayClientMessage(Component.translatable("message.guzhenren.gu_not_refined"), true);
            return false;
        }

        CultivationRank guRank = defOpt.map(GuDefinition::rank).orElse(guItem.getDefaultRank());
        GuPath guPath = defOpt.map(GuDefinition::path).orElse(guItem.getDefaultPath());
        float baseEssence = defOpt.map(GuDefinition::baseEssenceCost).orElse(8.0f * guRank.getLevel());
        int cooldown = defOpt.map(GuDefinition::cooldownTicks).orElse(30);
        float baseMagnitude = defOpt.map(GuDefinition::baseMagnitude).orElse(6.0f + guRank.getLevel() * 3.0f);
        boolean consumable = defOpt.map(GuDefinition::oneTimeConsumable).orElse(false);

        float effectiveCost = aperture.calculateEffectiveEssenceCost(guRank, guPath, baseEssence);
        if (!aperture.consumeEssence(effectiveCost)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_essence",
                    String.format("%.1f", effectiveCost)), true);
            return false;
        }

        // Dùng cổ vượt Đại Cảnh Giới sẽ gây Áp Lực Không Khiếu nặng!
        if (guRank.getLevel() > aperture.getRank().getLevel()) {
            float overRankStress = (guRank.getLevel() - aperture.getRank().getLevel()) * 12.0f;
            aperture.addApertureStress(overRankStress);
            if (aperture.getApertureStress() >= 95.0f) {
                player.hurt(level.damageSources().magic(), 4.0f);
                player.displayClientMessage(Component.translatable("message.guzhenren.aperture_crack_backlash"), true);
            }
        }

        // Hệ số sức mạnh tổng hợp: Đạo Ngân cộng hưởng/bài xích * Độ no (Suy yếu giảm 50%) * Tửu Trùng buff
        float powerMultiplier = aperture.computePathPowerMultiplier(guPath) * inst.getPowerFactor();
        if (aperture.getLiquorBuffTicks() > 0) {
            powerMultiplier *= 1.2f;
        }
        float finalPower = baseMagnitude * powerMultiplier;

        boolean executed = executeAction(player, level, aperture, stack, actionType, finalPower, guPath);
        if (!executed) {
            // Hoàn lại Chân Nguyên nếu điều kiện thi triển không thỏa mãn (ví dụ Xá Lợi Cổ sai chuyển)
            aperture.restoreEssence(effectiveCost);
            return false;
        }

        // Mỗi lần thôi động làm cổ trùng tiêu hao chút thể lực (độ no -1.2%)
        stack.set(ModDataComponents.GU_INSTANCE, inst.withHungerDecay(1.2f, 0));
        player.getCooldowns().addCooldown(guItem, cooldown);

        if (consumable) {
            stack.shrink(1);
        }
        return true;
    }

    public static boolean executeAction(
            ServerPlayer player,
            ServerLevel level,
            ApertureData aperture,
            ItemStack guStack,
            String actionType,
            float power,
            GuPath path
    ) {
        return switch (actionType) {
            // 1. Tửu Trùng: Tinh luyện Chân Nguyên cao hơn 1 tiểu cảnh giới trong 30 giây
            case "liquor_refine" -> {
                aperture.setLiquorBuffTicks(600);
                level.playSound(null, player.blockPosition(), SoundEvents.HONEY_DRINK, SoundSource.PLAYERS, 1.0f, 1.15f);
                level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(), 18, 0.4, 0.5, 0.4, 0.05);
                player.displayClientMessage(Component.translatable("message.guzhenren.liquor_worm_activated"), true);
                yield true;
            }

            // 2. Thanh Đồng Xá Lợi Cổ / Xích Thiết Xá Lợi Cổ: Đột phá tức thì 1 tiểu cảnh giới!
            case "relic_rank_1" -> {
                if (!aperture.instantMinorBreakthrough(CultivationRank.RANK_1)) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.relic_invalid_stage"), true);
                    yield false;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.2f);
                player.sendSystemMessage(Component.translatable("message.guzhenren.breakthrough_success",
                        Component.translatable(aperture.getRank().getTranslationKey()),
                        Component.translatable(aperture.getSubStage().getTranslationKey())));
                yield true;
            }
            case "relic_rank_2" -> {
                if (!aperture.instantMinorBreakthrough(CultivationRank.RANK_2)) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.relic_invalid_stage"), true);
                    yield false;
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, 1.0f);
                player.sendSystemMessage(Component.translatable("message.guzhenren.breakthrough_success",
                        Component.translatable(aperture.getRank().getTranslationKey()),
                        Component.translatable(aperture.getSubStage().getTranslationKey())));
                yield true;
            }

            // 3. Nguyệt Đạo: Nguyệt Quang Cổ / Nguyệt Toàn Cổ / Hoàng Kim Nguyệt Cổ
            case "moon_blade" -> {
                fireCrescentBeam(player, level, 14.0, power, false, ParticleTypes.SOUL_FIRE_FLAME, 0.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.9f, 1.5f);
                yield true;
            }
            case "whirling_moon_blade" -> {
                fireCrescentBeam(player, level, 18.0, power * 1.35f, true, ParticleTypes.END_ROD, 0.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.4f);
                yield true;
            }
            case "golden_moon_arc" -> {
                fireCrescentBeam(player, level, 24.0, power * 1.85f, true, ParticleTypes.WAX_ON, 0.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 1.0f, 1.2f);
                yield true;
            }
            case "moon_shadow_veil" -> {
                player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 160, 0));
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 160, 1));
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 20, 0.3, 0.5, 0.3, 0.04);
                level.playSound(null, player.blockPosition(), SoundEvents.ILLUSIONER_MIRROR_MOVE, SoundSource.PLAYERS, 0.9f, 1.2f);
                yield true;
            }

            // 4. Lực Đạo: Cải tạo nhục thân & Bộc phát Thú Lực Hư Ảnh
            case "imprint_black_boar" -> {
                if (aperture.hasBodyModifier("black_boar")) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.body_already_modified"), true);
                    yield false;
                }
                aperture.addBodyModifier("black_boar");
                reapplyBodyModifiers(player);
                aperture.addDaoMarks(GuPath.STRENGTH, 12);
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.9f, 0.85f);
                level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.0, player.getZ(), 30, 0.4, 0.6, 0.4, 0.15);
                player.sendSystemMessage(Component.translatable("message.guzhenren.black_boar_imprinted"));
                yield true;
            }
            case "imprint_white_boar" -> {
                if (aperture.hasBodyModifier("white_boar")) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.body_already_modified"), true);
                    yield false;
                }
                aperture.addBodyModifier("white_boar");
                reapplyBodyModifiers(player);
                aperture.addDaoMarks(GuPath.STRENGTH, 12);
                level.playSound(null, player.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.9f, 1.1f);
                player.sendSystemMessage(Component.translatable("message.guzhenren.white_boar_imprinted"));
                yield true;
            }
            case "bear_phantom_slam" -> {
                ModEntities.spawnBeastPhantom(level, player, 24);
                unleashStrengthShockwave(player, level, 5.0, power * 1.25f, 1.1);
                level.playSound(null, player.blockPosition(), SoundEvents.POLAR_BEAR_WARNING, SoundSource.PLAYERS, 1.0f, 0.8f);
                yield true;
            }
            case "all_out_beast_surge" -> {
                ModEntities.spawnBeastPhantom(level, player, 36);
                float bonusFromMarks = aperture.getDaoMarks(GuPath.STRENGTH) * 0.25f;
                unleashStrengthShockwave(player, level, 7.5, power * 1.7f + bonusFromMarks, 1.6);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1));
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.8f, 1.15f);
                player.displayClientMessage(Component.translatable("message.guzhenren.all_out_effort_unleashed"), true);
                yield true;
            }

            // 5. Huyết Đạo: Hút máu, Huyết Nhận, Huyết Lô Cổ cải mệnh Tư Chất, Huyết Độn
            case "blood_siphon_bolt" -> {
                aperture.addDemonicScore(1);
                fireCrescentBeam(player, level, 13.0, power, false, ParticleTypes.DAMAGE_INDICATOR, 0.35f);
                level.playSound(null, player.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.9f);
                yield true;
            }
            case "blood_crescent_slash" -> {
                aperture.addDemonicScore(2);
                fireCrescentBeam(player, level, 17.0, power * 1.4f, true, ParticleTypes.CRIMSON_SPORE, 0.4f);
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 0.75f);
                yield true;
            }
            case "blood_skull_aptitude" -> {
                if (aperture.getAptitudePercent() >= 99) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.aptitude_maxed"), true);
                    yield false;
                }
                int bloodNeeded = 4;
                if (!consumeItemFromInventory(player, ModItems.BLOOD_ESSENCE.get(), bloodNeeded)) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.need_blood_essence", bloodNeeded), true);
                    yield false;
                }
                aperture.increaseAptitudePercent(2, level.random);
                aperture.addDaoMarks(GuPath.BLOOD, 5);
                aperture.addDemonicScore(10);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.5f, 1.5f);
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 45, 0.5, 0.7, 0.5, 0.1);
                player.sendSystemMessage(Component.translatable("message.guzhenren.blood_skull_upgraded",
                        Component.translatable(aperture.getAptitudeGrade().getTranslationKey()),
                        aperture.getAptitudePercent()));
                yield true;
            }
            case "blood_flash_step" -> {
                if (player.getHealth() <= 3.0f) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.not_enough_blood_hp"), true);
                    yield false;
                }
                player.setHealth(player.getHealth() - 2.0f);
                aperture.addDemonicScore(2);
                dashOrBlinkForward(player, level, 16.0, true);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 0.8f);
                yield true;
            }

            // 6. Phòng ngự, Di chuyển, Trị liệu, Trinh sát, Trí Đạo, Viêm/Băng, Nô Đạo
            case "white_jade_armor" -> {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
                level.sendParticles(ParticleTypes.INSTANT_EFFECT, player.getX(), player.getY() + 1.0, player.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
                level.playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.25f);
                yield true;
            }
            case "gale_dash" -> {
                Vec3 look = player.getLookAngle();
                player.setDeltaMovement(look.x * 1.55, Math.max(0.42, look.y * 0.9), look.z * 1.55);
                player.hurtMarked = true;
                player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY(), player.getZ(), 18, 0.3, 0.2, 0.3, 0.08);
                level.playSound(null, player.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
                yield true;
            }
            case "vitality_heal" -> {
                player.heal(power);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                level.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
                level.playSound(null, player.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.1f);
                yield true;
            }
            case "earth_hearing_pulse" -> {
                AABB scanBox = player.getBoundingBox().inflate(32.0);
                List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, scanBox, e -> e != player && e.isAlive());
                for (LivingEntity target : targets) {
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, SoundSource.PLAYERS, 1.0f, 1.0f);
                player.displayClientMessage(Component.translatable("message.guzhenren.earth_hearing_detected", targets.size()), true);
                yield true;
            }
            case "wisdom_deduce_recipe" -> {
                Optional<Registry<GuRefinementRecipe>> regOpt = player.registryAccess().registry(ModDatapackRegistries.REFINEMENT_RECIPES_KEY);
                if (regOpt.isEmpty()) yield false;
                List<GuRefinementRecipe> unknown = regOpt.get().stream()
                        .filter(r -> !aperture.getUnlockedRecipes().contains(r.id()))
                        .toList();
                if (unknown.isEmpty()) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.all_recipes_unlocked"), true);
                    yield false;
                }
                GuRefinementRecipe deduced = unknown.get(level.random.nextInt(unknown.size()));
                aperture.unlockRecipe(deduced.id());
                aperture.addDaoMarks(GuPath.WISDOM, 3);
                level.playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
                player.sendSystemMessage(Component.translatable("message.guzhenren.wisdom_deduced", deduced.id().getPath()));
                yield true;
            }
            case "fire_seed_orb" -> {
                fireCrescentBeam(player, level, 15.0, power, false, ParticleTypes.FLAME, 0.0f);
                AABB hitBox = player.getBoundingBox().expandTowards(player.getLookAngle().scale(15.0)).inflate(1.5);
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, hitBox, t -> t != player)) {
                    e.igniteForSeconds(5);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.9f, 1.1f);
                yield true;
            }
            case "frost_wave" -> {
                unleashFrostWave(player, level, power);
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.35f);
                yield true;
            }
            case "enslave_wolf" -> {
                List<Wolf> wolves = level.getEntitiesOfClass(Wolf.class, player.getBoundingBox().inflate(10.0),
                        w -> !w.isTame() && w.isAlive());
                if (wolves.isEmpty()) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.no_wild_wolf"), true);
                    yield false;
                }
                Wolf targetWolf = wolves.stream()
                        .min(Comparator.comparingDouble(player::distanceToSqr))
                        .orElseThrow();
                targetWolf.tame(player);
                targetWolf.setOrderedToSit(false);
                targetWolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
                targetWolf.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 1200, 0));
                aperture.addDaoMarks(GuPath.ENSLAVEMENT, 4);
                level.sendParticles(ParticleTypes.HEART, targetWolf.getX(), targetWolf.getY() + 0.8, targetWolf.getZ(), 12, 0.3, 0.3, 0.3, 0.05);
                player.displayClientMessage(Component.translatable("message.guzhenren.wolf_enslaved"), true);
                yield true;
            }
            case "flower_bag_blessing" -> {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 0));
                aperture.addApertureStress(-10.0f);
                level.playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_LEATHER.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
                player.displayClientMessage(Component.translatable("message.guzhenren.flower_bag_used"), true);
                yield true;
            }
            case "treasure_lotus_bloom" -> {
                aperture.restoreEssence(45.0f);
                level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.5, 0.6, 0.5, 0.08);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.3f);
                player.displayClientMessage(Component.translatable("message.guzhenren.treasure_lotus_bloom"), true);
                yield true;
            }

            // ==================== GIAI ĐOẠN 2B: XÁ LỢI & CỔ TRÙNG TAM -> NGŨ CHUYỂN ĐỈNH PHONG ====================
            case "relic_rank_3" -> triggerRelic(player, level, aperture, CultivationRank.RANK_3, 1.0f);
            case "relic_rank_4" -> triggerRelic(player, level, aperture, CultivationRank.RANK_4, 0.9f);
            case "relic_rank_5" -> triggerRelic(player, level, aperture, CultivationRank.RANK_5, 0.8f);

            case "bitter_strength_burst" -> {
                float missingRatio = Math.clamp(1.0f - (player.getHealth() / Math.max(1.0f, player.getMaxHealth())), 0.0f, 0.9f);
                float dmg = power * (1.0f + missingRatio * 1.6f);
                ModEntities.spawnBeastPhantom(level, player, 32);
                unleashStrengthShockwave(player, level, 7.5, dmg, 1.35);
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 160, 1));
                aperture.addDaoMarks(GuPath.STRENGTH, 2);
                level.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.9f, 0.9f);
                yield true;
            }
            case "self_reliance_heal" -> {
                int strMarks = aperture.getDaoMarks(GuPath.STRENGTH);
                float healAmt = Math.min(player.getMaxHealth(), 8.0f + strMarks * 0.16f + power * 0.25f);
                player.heal(healAmt);
                player.removeEffect(MobEffects.POISON);
                player.removeEffect(MobEffects.WITHER);
                player.removeEffect(MobEffects.WEAKNESS);
                player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1));
                level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(), 26, 0.4, 0.6, 0.4, 0.1);
                level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.0f, 1.2f);
                yield true;
            }
            case "pulling_mountain_crush" -> {
                ModEntities.spawnBeastPhantom(level, player, 50);
                level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, player.getX(), player.getY() + 1.0, player.getZ(), 2, 1.2, 0.4, 1.2, 0.05);
                level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, player.getX(), player.getY() + 0.5, player.getZ(), 45, 4.5, 0.6, 4.5, 0.08);
                AABB box = player.getBoundingBox().inflate(10.0);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                    target.hurt(level.damageSources().playerAttack(player), power * 1.45f);
                    Vec3 push = target.position().subtract(player.position()).normalize().scale(1.65);
                    target.push(push.x, 0.95, push.z);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 2));
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 1.2f, 0.7f);
                yield true;
            }
            case "blood_qi_nova" -> {
                if (player.getHealth() > 4.0f) {
                    player.setHealth(player.getHealth() - 2.0f);
                }
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, player.getX(), player.getY() + 1.0, player.getZ(), 70, 3.5, 0.8, 3.5, 0.15);
                float totalDealt = 0.0f;
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(8.0),
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                    if (target.hurt(level.damageSources().indirectMagic(player, player), power)) {
                        totalDealt += power;
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
                    }
                }
                if (totalDealt > 0.0f) {
                    player.heal(Math.min(12.0f, totalDealt * 0.30f));
                }
                aperture.addDemonicScore(1);
                level.playSound(null, player.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.7f, 1.4f);
                yield true;
            }
            case "blood_moon_crescent" -> {
                fireCrescentBeam(player, level, 22.0, power * 1.3f, true, ParticleTypes.DAMAGE_INDICATOR, 0.25f);
                level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 1.0f, 0.95f);
                yield true;
            }
            case "blood_sea_vortex" -> {
                Vec3 center = player.position().add(player.getLookAngle().normalize().scale(6.0));
                level.sendParticles(ParticleTypes.CRIMSON_SPORE, center.x, center.y + 1.0, center.z, 110, 4.5, 1.4, 4.5, 0.2);
                level.sendParticles(ParticleTypes.DAMAGE_INDICATOR, center.x, center.y + 1.2, center.z, 35, 3.5, 1.0, 3.5, 0.1);
                AABB box = new AABB(center.x - 11, center.y - 4, center.z - 11, center.x + 11, center.y + 5, center.z + 11);
                float totalHeal = 0.0f;
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                    Vec3 pull = center.subtract(target.position()).normalize().scale(0.85);
                    target.push(pull.x, 0.25, pull.z);
                    if (target.hurt(level.damageSources().indirectMagic(player, player), power * 1.55f)) {
                        target.addEffect(new MobEffectInstance(MobEffects.WITHER, 140, 2));
                        totalHeal += 2.5f;
                    }
                }
                if (totalHeal > 0.0f) {
                    player.heal(Math.min(16.0f, totalHeal));
                }
                aperture.addDemonicScore(4);
                aperture.addDaoMarks(GuPath.BLOOD, 2);
                level.playSound(null, player.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.75f, 1.35f);
                yield true;
            }
            case "crimson_moon_fan" -> {
                Vec3 baseDir = player.getLookAngle().normalize();
                for (double deg : new double[]{-14.0, 0.0, 14.0}) {
                    double rad = Math.toRadians(deg);
                    double cos = Math.cos(rad), sin = Math.sin(rad);
                    Vec3 dir = new Vec3(baseDir.x * cos - baseDir.z * sin, baseDir.y, baseDir.x * sin + baseDir.z * cos).normalize();
                    fireBeamDir(player, level, player.getEyePosition(), dir, 22.0, power * 1.15f, true, ParticleTypes.FLAME, 0.0f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.1f, 0.85f);
                yield true;
            }
            case "golden_bell_barrier" -> {
                player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 2));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
                player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
                level.sendParticles(ParticleTypes.WAX_ON, player.getX(), player.getY() + 1.0, player.getZ(), 45, 1.2, 1.0, 1.2, 0.1);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5.0),
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                    Vec3 push = target.position().subtract(player.position()).normalize().scale(1.4);
                    target.push(push.x, 0.45, push.z);
                    target.hurt(level.damageSources().indirectMagic(player, player), power * 0.45f);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2f, 1.05f);
                yield true;
            }
            case "star_anchor_teleport" -> {
                var pd = player.getPersistentData();
                String dimKey = level.dimension().location().toString();
                if (player.isShiftKeyDown() || !pd.getBoolean("guzhenren_star_set")) {
                    pd.putBoolean("guzhenren_star_set", true);
                    pd.putDouble("guzhenren_star_x", player.getX());
                    pd.putDouble("guzhenren_star_y", player.getY());
                    pd.putDouble("guzhenren_star_z", player.getZ());
                    pd.putString("guzhenren_star_dim", dimKey);
                    level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 35, 0.5, 0.8, 0.5, 0.06);
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.5f);
                    player.displayClientMessage(Component.translatable("message.guzhenren.star_anchor_set",
                            Math.round(player.getX()), Math.round(player.getY()), Math.round(player.getZ())), true);
                    yield true;
                }
                if (!dimKey.equals(pd.getString("guzhenren_star_dim"))) {
                    player.displayClientMessage(Component.translatable("message.guzhenren.star_anchor_wrong_dim"), true);
                    yield false;
                }
                double tx = pd.getDouble("guzhenren_star_x");
                double ty = pd.getDouble("guzhenren_star_y");
                double tz = pd.getDouble("guzhenren_star_z");
                level.sendParticles(ParticleTypes.PORTAL, player.getX(), player.getY() + 1.0, player.getZ(), 50, 0.5, 0.8, 0.5, 0.2);
                player.teleportTo(tx, ty, tz);
                player.resetFallDistance();
                level.sendParticles(ParticleTypes.END_ROD, tx, ty + 1.0, tz, 50, 0.6, 0.9, 0.6, 0.12);
                level.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
                player.displayClientMessage(Component.translatable("message.guzhenren.star_anchor_warped"), true);
                yield true;
            }
            case "dragon_fire_breath" -> {
                Vec3 eye = player.getEyePosition();
                Vec3 look = player.getLookAngle().normalize();
                java.util.Set<Integer> hitIds = new java.util.HashSet<>();
                for (double d = 1.5; d <= 14.0; d += 1.0) {
                    Vec3 pt = eye.add(look.scale(d));
                    if (isSolidBlockAt(level, pt)) break;
                    double spread = 0.6 + d * 0.14;
                    level.sendParticles(ParticleTypes.FLAME, pt.x, pt.y, pt.z, 8, spread * 0.4, spread * 0.3, spread * 0.4, 0.04);
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, pt.x, pt.y, pt.z, 3, spread * 0.3, spread * 0.2, spread * 0.3, 0.02);
                    AABB box = new AABB(pt.x - spread, pt.y - spread, pt.z - spread, pt.x + spread, pt.y + spread, pt.z + spread);
                    for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                            e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                        if (hitIds.add(target.getId())) {
                            target.hurt(level.damageSources().inFire(), power * 1.15f);
                            target.igniteForSeconds(7);
                        }
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.PLAYERS, 0.8f, 1.2f);
                yield true;
            }
            case "blizzard_cataclysm" -> {
                level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.2, player.getZ(), 120, 4.5, 1.2, 4.5, 0.15);
                level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.8, player.getZ(), 40, 4.0, 0.6, 4.0, 0.08);
                AABB box = player.getBoundingBox().inflate(9.0);
                for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box,
                        e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
                    target.hurt(level.damageSources().freeze(), power * 1.5f);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 4));
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 160, 1));
                    target.setTicksFrozen(360);
                }
                BlockPos center = player.blockPosition();
                for (BlockPos pos : BlockPos.betweenClosed(center.offset(-5, -1, -5), center.offset(5, 0, 5))) {
                    if (level.getBlockState(pos).is(Blocks.WATER)) {
                        level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
                    }
                }
                level.playSound(null, player.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2f, 0.65f);
                yield true;
            }
            default -> false;
        };
    }

    /**
     * Tái áp dụng toàn bộ cải tạo nhục thân vĩnh viễn (Hắc Thỉ / Bạch Thỉ Cổ) sau khi người chơi hồi sinh hoặc đăng nhập.
     */
    public static void reapplyBodyModifiers(ServerPlayer player) {
        ApertureData aperture = ModAttachments.getAperture(player);
        if (aperture.hasBodyModifier("black_boar")) {
            AttributeInstance atk = player.getAttribute(Attributes.ATTACK_DAMAGE);
            if (atk != null && atk.getModifier(BLACK_BOAR_MOD_ID) == null) {
                atk.addPermanentModifier(new AttributeModifier(BLACK_BOAR_MOD_ID, 2.5, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        if (aperture.hasBodyModifier("white_boar")) {
            AttributeInstance spd = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (spd != null && spd.getModifier(WHITE_BOAR_SPEED_ID) == null) {
                spd.addPermanentModifier(new AttributeModifier(WHITE_BOAR_SPEED_ID, 0.08, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            }
        }
    }

    private static boolean isSolidBlockAt(ServerLevel level, Vec3 pos) {
        BlockPos bp = BlockPos.containing(pos);
        var state = level.getBlockState(bp);
        return !state.isAir() && state.isSolidRender(level, bp) && !state.getCollisionShape(level, bp).isEmpty();
    }

    private static boolean triggerRelic(ServerPlayer player, ServerLevel level, ApertureData aperture, CultivationRank targetRank, float pitch) {
        if (!aperture.instantMinorBreakthrough(targetRank)) {
            player.displayClientMessage(Component.translatable("message.guzhenren.relic_invalid_stage"), true);
            return false;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 1.0f, pitch);
        level.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.5, 0.7, 0.5, 0.1);
        player.sendSystemMessage(Component.translatable("message.guzhenren.breakthrough_success",
                Component.translatable(aperture.getRank().getTranslationKey()),
                Component.translatable(aperture.getSubStage().getTranslationKey())));
        return true;
    }

    private static void fireBeamDir(
            ServerPlayer player,
            ServerLevel level,
            Vec3 eye,
            Vec3 dir,
            double maxRange,
            float damage,
            boolean pierceAll,
            ParticleOptions particle,
            float lifestealRatio
    ) {
        java.util.Set<Integer> hitIds = new java.util.HashSet<>();
        for (double d = 1.0; d <= maxRange; d += 0.8) {
            Vec3 p = eye.add(dir.scale(d));
            if (isSolidBlockAt(level, p)) {
                level.sendParticles(ParticleTypes.SMOKE, p.x, p.y, p.z, 4, 0.1, 0.1, 0.1, 0.02);
                break;
            }
            level.sendParticles(particle, p.x, p.y, p.z, 3, 0.12, 0.12, 0.12, 0.01);
            AABB sliceBox = new AABB(p.x - 0.85, p.y - 0.85, p.z - 0.85, p.x + 0.85, p.y + 0.85, p.z + 0.85);
            List<LivingEntity> hits = level.getEntitiesOfClass(LivingEntity.class, sliceBox,
                    e -> e != player && e.isAlive() && !e.isAlliedTo(player));
            boolean hitNew = false;
            for (LivingEntity target : hits) {
                if (hitIds.add(target.getId())) {
                    hitNew = true;
                    boolean hurt = target.hurt(level.damageSources().indirectMagic(player, player), damage);
                    if (hurt && lifestealRatio > 0.0f) {
                        player.heal(damage * lifestealRatio);
                    }
                }
            }
            if (hitNew && !pierceAll) {
                break;
            }
        }
    }

    public static void fireCrescentBeam(
            ServerPlayer player,
            ServerLevel level,
            double maxRange,
            float damage,
            boolean pierceAll,
            ParticleOptions particle,
            float lifestealRatio
    ) {
        fireBeamDir(player, level, player.getEyePosition(), player.getLookAngle().normalize(),
                maxRange, damage, pierceAll, particle, lifestealRatio);
    }

    public static void unleashStrengthShockwave(ServerPlayer player, ServerLevel level, double radius, float damage, double knockback) {
        level.sendParticles(ParticleTypes.EXPLOSION, player.getX(), player.getY() + 1.0, player.getZ(), 4, 0.8, 0.5, 0.8, 0.05);
        level.sendParticles(ParticleTypes.CRIT, player.getX(), player.getY() + 1.2, player.getZ(), 35, radius * 0.4, 0.6, radius * 0.4, 0.2);
        AABB box = player.getBoundingBox().inflate(radius);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
            target.hurt(level.damageSources().playerAttack(player), damage);
            Vec3 push = target.position().subtract(player.position()).normalize().scale(knockback);
            target.push(push.x, 0.42, push.z);
        }
    }

    private static void unleashFrostWave(ServerPlayer player, ServerLevel level, float damage) {
        level.sendParticles(ParticleTypes.SNOWFLAKE, player.getX(), player.getY() + 1.0, player.getZ(), 45, 2.5, 0.6, 2.5, 0.08);
        AABB box = player.getBoundingBox().inflate(6.0);
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive() && !e.isAlliedTo(player))) {
            target.hurt(level.damageSources().freeze(), damage);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 140, 3));
            target.setTicksFrozen(220);
        }
        // Đóng băng mặt nước xung quanh chân Cổ Sư
        BlockPos center = player.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 0, 3))) {
            if (level.getBlockState(pos).is(Blocks.WATER)) {
                level.setBlockAndUpdate(pos, Blocks.FROSTED_ICE.defaultBlockState());
            }
        }
    }

    private static void dashOrBlinkForward(ServerPlayer player, ServerLevel level, double distance, boolean crimsonTrail) {
        Vec3 start = player.position();
        Vec3 dir = player.getLookAngle().normalize();
        Vec3 dest = start;
        for (double step = 1.0; step <= distance; step += 1.0) {
            Vec3 candidate = start.add(dir.scale(step));
            BlockPos bp = BlockPos.containing(candidate);
            if (level.getBlockState(bp).isAir() && level.getBlockState(bp.above()).isAir()) {
                dest = candidate;
                if (crimsonTrail) {
                    level.sendParticles(ParticleTypes.CRIMSON_SPORE, candidate.x, candidate.y + 0.8, candidate.z, 5, 0.2, 0.3, 0.2, 0.02);
                }
            } else {
                break;
            }
        }
        player.teleportTo(dest.x, dest.y, dest.z);
        player.resetFallDistance();
    }

    public static boolean consumeItemFromInventory(ServerPlayer player, net.minecraft.world.item.Item item, int countNeeded) {
        int available = 0;
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item)) available += s.getCount();
        }
        ApertureData aperture = ModAttachments.getAperture(player);
        for (ItemStack s : aperture.getFeedPouch()) {
            if (s.is(item)) available += s.getCount();
        }
        if (available < countNeeded) return false;

        int remaining = countNeeded;
        for (ItemStack s : aperture.getFeedPouch()) {
            if (s.is(item) && remaining > 0) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item) && remaining > 0) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        return true;
    }

    /**
     * Tiêu thụ nguyên liệu phụ từ Túi Nuôi Cổ -> Hành trang -> các ô Không Khiếu không phải Chủ Cổ & không phải Bản Mệnh Cổ.
     */
    public static boolean consumeItemFromAllSources(ServerPlayer player, net.minecraft.world.item.Item item, int countNeeded, int excludedApertureSlot) {
        ApertureData aperture = ModAttachments.getAperture(player);
        int remaining = countNeeded;
        for (ItemStack s : aperture.getFeedPouch()) {
            if (s.is(item) && remaining > 0) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        for (ItemStack s : player.getInventory().items) {
            if (s.is(item) && remaining > 0) {
                int take = Math.min(remaining, s.getCount());
                s.shrink(take);
                remaining -= take;
            }
        }
        if (remaining > 0) {
            for (int i = 0; i < ApertureData.GU_SLOTS && remaining > 0; i++) {
                if (i == excludedApertureSlot) continue;
                ItemStack s = aperture.getStoredGu().get(i);
                if (s.is(item) && !s.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED).vitalGu()) {
                    aperture.getStoredGu().set(i, ItemStack.EMPTY);
                    remaining--;
                }
            }
        }
        return remaining == 0;
    }
}
