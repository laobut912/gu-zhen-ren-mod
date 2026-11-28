package com.guzhenren.event;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.api.AptitudeGrade;
import com.guzhenren.api.GuPath;
import com.guzhenren.attachment.ApertureData;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.item.GuWormItem;
import com.guzhenren.content.refinement.RefinementEngine;
import com.guzhenren.data.GuDefinition;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.Optional;

/**
 * Xử lý vòng lặp sinh tồn tự động của Cổ Sư trên Server:
 * Hồi Chân Nguyên, Áp lực Thập Tuyệt Thể, Độ Đói & Tự Động Nuôi Cổ, Thú Lực Hư Ảnh cận chiến và rơi Dã Sinh Cổ.
 */
@EventBusSubscriber(modid = GuZhenRenMod.MOD_ID)
public final class ApertureEventHandler {
    private static final List<java.util.function.Supplier<GuWormItem>> WILD_GU_POOL = List.of(
            ModItems.MOONLIGHT_GU,
            ModItems.BLACK_BOAR_GU,
            ModItems.WHITE_BOAR_GU,
            ModItems.BLOOD_MARK_GU,
            ModItems.GALE_WHEEL_GU,
            ModItems.VITALITY_LEAF_GU,
            ModItems.FIRE_SEED_GU,
            ModItems.FROST_BREATH_GU,
            ModItems.LIQUOR_WORM_GU,
            ModItems.WOLF_ENSLAVEMENT_GU
    );

    private static final java.util.Map<java.util.UUID, Boolean> NEAR_SPRING_CACHE = new java.util.concurrent.ConcurrentHashMap<>();

    private ApertureEventHandler() {}

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.guzhenren.content.gu.GuActionEngine.reapplyBodyModifiers(serverPlayer);
            ModNetworking.syncAperture(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        NEAR_SPRING_CACHE.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            com.guzhenren.content.gu.GuActionEngine.reapplyBodyModifiers(serverPlayer);
            ModNetworking.syncAperture(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer serverPlayer) {
            NEAR_SPRING_CACHE.remove(serverPlayer.getUUID());
            ModNetworking.syncAperture(serverPlayer);
        }
    }

    @SubscribeEvent
    public static void onPlayerTickPost(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ApertureData aperture = ModAttachments.getAperture(player);
        if (!aperture.isAwakened()) return;

        if (aperture.getLiquorBuffTicks() > 0) {
            aperture.setLiquorBuffTicks(aperture.getLiquorBuffTicks() - 1);
        }

        long gameTime = player.level().getGameTime();

        // Cập nhật cache gần Linh Tuyền mỗi 60 ticks (3 giây) bằng MutableBlockPos (zero-allocation)
        if (gameTime % 60L == 0L) {
            NEAR_SPRING_CACHE.put(player.getUUID(), scanNearSpiritSpring(player));
        }

        // 1. Mỗi 20 ticks (1 giây): Hồi phục Chân Nguyên Hải & kiểm tra Áp lực Không Khiếu
        if (gameTime % 20L == 0L) {
            boolean dirty = false;
            float maxEssence = aperture.getMaxEssence();
            if (aperture.getCurrentEssence() < maxEssence) {
                float baseRegen = 0.65f * aperture.getAptitudeGrade().getRegenMultiplier()
                        * com.guzhenren.config.GuZhenRenConfig.essenceRegenMult();
                if (NEAR_SPRING_CACHE.getOrDefault(player.getUUID(), false)) {
                    baseRegen *= 3.5f;
                }
                for (ItemStack s : aperture.getStoredGu()) {
                    if (s.is(ModItems.HEAVENLY_ESSENCE_TREASURE_LOTUS.get())) {
                        GuInstanceData inst = s.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
                        if (inst.isFullyRefined() && !inst.isWeakened()) {
                            baseRegen += 2.5f * com.guzhenren.config.GuZhenRenConfig.essenceRegenMult();
                        }
                        break;
                    }
                }
                aperture.restoreEssence(baseRegen);
                dirty = true;
            }

            // Thập Tuyệt Thể tự tích tụ áp lực Không Khiếu nếu bật GameRule!
            if (aperture.getAptitudeGrade() == AptitudeGrade.TEN_EXTREME
                    && player.serverLevel().getGameRules().getBoolean(ModGameRules.EXTREME_PHYSIQUE_DETONATION)) {
                aperture.addApertureStress(0.25f);
                dirty = true;
                if (aperture.getApertureStress() >= 100.0f) {
                    aperture.addApertureStress(-45.0f);
                    player.serverLevel().explode(null, player.getX(), player.getY() + 1.0, player.getZ(), 2.5f, net.minecraft.world.level.Level.ExplosionInteraction.NONE);
                    player.hurt(player.damageSources().magic(), 14.0f);
                    player.sendSystemMessage(Component.translatable("message.guzhenren.extreme_physique_detonated"));
                }
            } else if (aperture.getApertureStress() > 0.0f) {
                int overCap = Math.max(0, aperture.countStoredGu() - aperture.getRank().getMaxSafeGuCapacity());
                if (overCap == 0) {
                    aperture.addApertureStress(-0.4f);
                } else {
                    aperture.addApertureStress(overCap * 0.15f);
                }
                dirty = true;
            }

            if (dirty) {
                ModNetworking.syncAperture(player);
            }
        }

        // 2. Mỗi 200 ticks (10 giây): Tính chu kỳ Đói của Cổ Trùng & Tự động cho ăn từ Túi Nuôi Cổ
        if (gameTime % 200L == 0L) {
            boolean changed = tickGuHungerAndAutoFeed(player, aperture);
            if (changed) {
                ModNetworking.syncAperture(player);
            }
        }
    }

    public static boolean tickGuHungerAndAutoFeed(ServerPlayer player, ApertureData aperture) {
        float hungerMult = com.guzhenren.config.GuZhenRenConfig.hungerDecayMult();
        if (hungerMult <= 0.0001f) return false;
        boolean anyChanged = false;
        for (int i = 0; i < ApertureData.GU_SLOTS; i++) {
            ItemStack stack = aperture.getStoredGu().get(i);
            if (!(stack.getItem() instanceof GuWormItem guItem)) continue;

            Optional<GuDefinition> defOpt = ModDatapackRegistries.findGuDefinition(player.registryAccess(), guItem);
            float decayPerDay = defOpt.map(GuDefinition::hungerDecayPerDay).orElse(24.0f);
            float decayStep = Math.max(0.15f, (decayPerDay / 120.0f) * hungerMult);

            GuInstanceData inst = stack.getOrDefault(ModDataComponents.GU_INSTANCE, GuInstanceData.DEFAULT_TAMED);
            GuInstanceData decayed = inst.withHungerDecay(decayStep, 200);
            stack.set(ModDataComponents.GU_INSTANCE, decayed);
            anyChanged = true;

            // Tự động cho ăn khi độ no xuống dưới 65%
            if (decayed.hunger() <= 65.0f) {
                RefinementEngine.feedGuInSlot(player, i, true);
                decayed = stack.getOrDefault(ModDataComponents.GU_INSTANCE, decayed);
            }

            if (decayed.hunger() > 0.0f && decayed.hunger() < 25.0f) {
                player.displayClientMessage(Component.translatable("message.guzhenren.gu_starving_warning", stack.getHoverName()), true);
            } else if (decayed.hunger() <= 0.001f && decayed.starvingTicks() >= 1200) {
                // Bỏ đói quá lâu -> Chết đói! (Bản Mệnh Cổ không chết nhưng phản phệ máu chủ nhân!)
                if (decayed.vitalGu()) {
                    player.hurt(player.damageSources().starve(), 2.0f);
                    player.displayClientMessage(Component.translatable("message.guzhenren.vital_gu_starving_pain", stack.getHoverName()), true);
                } else {
                    Component deadName = stack.getHoverName();
                    aperture.getStoredGu().set(i, ItemStack.EMPTY);
                    ItemStack husk = new ItemStack(ModItems.DEAD_GU_HUSK.get());
                    if (!player.getInventory().add(husk)) {
                        player.drop(husk, false);
                    }
                    player.sendSystemMessage(Component.translatable("message.guzhenren.gu_starved_to_death", deadName));
                }
            }
        }
        return anyChanged;
    }

    /**
     * Nội tại Lực Đạo: Đánh cận chiến có xác suất triệu hồi Thú Lực Hư Ảnh gây sát thương cộng thêm!
     */
    @SubscribeEvent
    public static void onPlayerAttackEntity(AttackEntityEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!(event.getTarget() instanceof LivingEntity target)) return;

        ApertureData aperture = ModAttachments.getAperture(player);
        int strengthMarks = aperture.getDaoMarks(GuPath.STRENGTH);
        if (strengthMarks >= 10 && player.getAttackStrengthScale(0.5f) > 0.85f) {
            float procChance = Math.min(0.45f, 0.12f + strengthMarks * 0.005f);
            if (player.getRandom().nextFloat() < procChance) {
                float bonusDamage = 2.0f + strengthMarks * 0.15f;
                ServerLevel level = player.serverLevel();
                ModEntities.spawnBeastPhantom(level, player, 20);
                target.hurt(level.damageSources().playerAttack(player), bonusDamage);
                level.sendParticles(ParticleTypes.SWEEP_ATTACK, target.getX(), target.getY() + 1.0, target.getZ(), 3, 0.2, 0.2, 0.2, 0.0);
                level.playSound(null, player.blockPosition(), SoundEvents.POLAR_BEAR_AMBIENT, SoundSource.PLAYERS, 0.65f, 1.3f);
                player.displayClientMessage(Component.translatable("message.guzhenren.beast_phantom_proc"), true);
            }
        }
    }

    /**
     * Rơi Cổ Tài, Nguyên Thạch, Cổ Phương và Dã Sinh Cổ trong thế giới mở.
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel level)) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer killer)) return;

        ApertureData aperture = ModAttachments.getAperture(killer);

        // Thú hoang rơi Thú Cân Tinh Hoa
        if (entity instanceof Animal && level.random.nextFloat() < 0.22f) {
            entity.spawnAtLocation(new ItemStack(ModItems.BEAST_TENDON.get()));
        }

        // Quái vật rơi Nguyên Thạch, Tinh Huyết (nếu tu Huyết Đạo), Cổ Phương hoặc Dã Sinh Cổ!
        if (entity instanceof Monster) {
            if (level.random.nextFloat() < 0.30f) {
                entity.spawnAtLocation(new ItemStack(ModItems.PRIMEVAL_STONE.get(), 1 + level.random.nextInt(2)));
            }
            if ((hasBloodGuOrMarks(killer, aperture)) && level.random.nextFloat() < 0.55f) {
                entity.spawnAtLocation(new ItemStack(ModItems.BLOOD_ESSENCE.get(), 1 + level.random.nextInt(2)));
            }
            if (level.random.nextFloat() < 0.08f) {
                entity.spawnAtLocation(new ItemStack(ModItems.GU_RECIPE_SCROLL.get()));
            }
            if (level.random.nextFloat() < 0.10f) {
                GuWormItem wildGuItem = WILD_GU_POOL.get(level.random.nextInt(WILD_GU_POOL.size())).get();
                ItemStack wildStack = new ItemStack(wildGuItem);
                wildStack.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
                entity.spawnAtLocation(wildStack);
                killer.displayClientMessage(Component.translatable("message.guzhenren.wild_gu_spotted", wildStack.getHoverName()), true);
            }
        }
    }

    private static boolean hasBloodGuOrMarks(ServerPlayer player, ApertureData aperture) {
        if (aperture.getDaoMarks(GuPath.BLOOD) > 0) return true;
        for (ItemStack s : aperture.getStoredGu()) {
            if (s.getItem() instanceof GuWormItem gu && gu.getDefaultPath() == GuPath.BLOOD) {
                return true;
            }
        }
        return player.getMainHandItem().getItem() instanceof GuWormItem handGu && handGu.getDefaultPath() == GuPath.BLOOD;
    }

    private static boolean scanNearSpiritSpring(ServerPlayer player) {
        BlockPos center = player.blockPosition();
        ServerLevel level = player.serverLevel();
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dy = -3; dy <= 3; dy++) {
                for (int dz = -5; dz <= 5; dz++) {
                    cursor.set(center.getX() + dx, center.getY() + dy, center.getZ() + dz);
                    if (level.getBlockState(cursor).is(ModBlocks.SPIRIT_SPRING.get())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}
