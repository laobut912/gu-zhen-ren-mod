package com.guzhenren.event;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.component.GuInstanceData;
import com.guzhenren.content.entity.CaravanMerchantEntity;
import com.guzhenren.content.entity.WildGuEntity;
import com.guzhenren.registry.ModDataComponents;
import com.guzhenren.registry.ModEntities;
import com.guzhenren.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;
import java.util.function.Supplier;

/**
 * Sinh Thái Thế Giới Mở (Giai đoạn 3):
 * 1. Bách Thú Vương (Tier 1) / Thiên Thú Vương (Tier 2) / Vạn Thú Vương (Tier 3) mang Cổ Hoang Dã ký sinh.
 * 2. Sinh sản tự nhiên Cổ Trùng Hoang Dã (WildGuEntity) bay lơ lửng quanh người chơi.
 * 3. Sinh sản tự nhiên Thương Nhân Cổ Sư (CaravanMerchantEntity) ban ngày trên mặt đất.
 */
@EventBusSubscriber(modid = GuZhenRenMod.MOD_ID)
public final class WorldEcologyHandler {
    public static final String TAG_BEAST_KING_TIER = "guzhenren_beast_king_tier";
    public static final String TAG_PARASITE_GU = "guzhenren_parasite_gu";
    private static final String TAG_CHECKED = "guzhenren_king_checked";

    private static final List<Supplier<? extends Item>> TIER_1_GU = List.of(
            ModItems.WHIRLING_MOON_GU, ModItems.BROWN_BEAR_STRENGTH_GU, ModItems.BLOOD_BLADE_GU,
            ModItems.WHITE_JADE_GU, ModItems.MOON_SHADOW_GU, ModItems.BLOOD_ESCAPE_GU, ModItems.SPIRIT_FLASH_GU
    );
    private static final List<Supplier<? extends Item>> TIER_2_GU = List.of(
            ModItems.GOLDEN_MOON_GU, ModItems.ALL_OUT_EFFORT_GU, ModItems.BLOOD_SKULL_GU,
            ModItems.HEAVENLY_ESSENCE_TREASURE_LOTUS, ModItems.WHITE_SILVER_RELIC_GU,
            ModItems.BITTER_STRENGTH_GU, ModItems.BLOOD_QI_GU, ModItems.CRIMSON_MOON_GU, ModItems.DRAGON_FIRE_GU
    );
    private static final List<Supplier<? extends Item>> TIER_3_GU = List.of(
            ModItems.PULLING_MOUNTAIN_GU, ModItems.BLOOD_SEA_ANCESTRAL_GU, ModItems.FIXED_IMMORTAL_STAR_GU,
            ModItems.BLIZZARD_CORE_GU, ModItems.YELLOW_GOLD_RELIC_GU, ModItems.PURPLE_CRYSTAL_RELIC_GU,
            ModItems.SELF_RELIANCE_GU, ModItems.BLOOD_MOON_GU, ModItems.GOLDEN_BELL_SHIELD_GU
    );

    private WorldEcologyHandler() {}

    /**
     * Nâng cấp một sinh vật thành Bách / Thiên / Vạn Thú Vương với Cổ Hoang Dã ký sinh.
     */
    public static void promoteToBeastKing(Mob mob, int tier) {
        int clampedTier = Math.clamp(tier, 1, 3);
        RandomSource rand = mob.getRandom();
        Item parasiteGu = pickParasiteGuFor(mob, clampedTier, rand);
        ResourceLocation guId = BuiltInRegistries.ITEM.getKey(parasiteGu);

        if (mob instanceof com.guzhenren.content.entity.WildBeastEntity wildBeast) {
            wildBeast.setKingTier(clampedTier);
        }

        CompoundTag pd = mob.getPersistentData();
        pd.putBoolean(TAG_CHECKED, true);
        pd.putInt(TAG_BEAST_KING_TIER, clampedTier);
        pd.putString(TAG_PARASITE_GU, guId.toString());

        double hpMult = switch (clampedTier) {
            case 1 -> 2.2;
            case 2 -> 3.8;
            default -> 6.0;
        };
        double atkBonus = switch (clampedTier) {
            case 1 -> 2.5;
            case 2 -> 5.0;
            default -> 8.5;
        };
        AttributeInstance maxHp = mob.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(maxHp.getBaseValue() * hpMult);
            mob.setHealth((float) maxHp.getValue());
        }
        AttributeInstance atk = mob.getAttribute(Attributes.ATTACK_DAMAGE);
        if (atk != null) {
            atk.setBaseValue(atk.getBaseValue() + atkBonus);
        }

        ChatFormatting color = switch (clampedTier) {
            case 1 -> ChatFormatting.GOLD;
            case 2 -> ChatFormatting.RED;
            default -> ChatFormatting.LIGHT_PURPLE;
        };
        String prefixKey = switch (clampedTier) {
            case 1 -> "beast_king.guzhenren.hundred";
            case 2 -> "beast_king.guzhenren.thousand";
            default -> "beast_king.guzhenren.myriad";
        };
        mob.setCustomName(Component.translatable(prefixKey).append(" ").append(mob.getType().getDescription()).withStyle(color));
        mob.setCustomNameVisible(true);
        mob.setGlowingTag(true);
    }

    private static Item pickParasiteGuFor(Mob mob, int tier, RandomSource rand) {
        if (mob instanceof com.guzhenren.content.entity.ArmoredBearEntity) {
            return switch (tier) {
                case 1 -> ModItems.BROWN_BEAR_STRENGTH_GU.get();
                case 2 -> rand.nextBoolean() ? ModItems.ALL_OUT_EFFORT_GU.get() : ModItems.BITTER_STRENGTH_GU.get();
                default -> rand.nextBoolean() ? ModItems.PULLING_MOUNTAIN_GU.get() : ModItems.SELF_RELIANCE_GU.get();
            };
        }
        if (mob instanceof com.guzhenren.content.entity.BloodBatEntity) {
            return switch (tier) {
                case 1 -> ModItems.BLOOD_BLADE_GU.get();
                case 2 -> rand.nextBoolean() ? ModItems.BLOOD_QI_GU.get() : ModItems.BLOOD_MOON_GU.get();
                default -> rand.nextBoolean() ? ModItems.BLOOD_SEA_ANCESTRAL_GU.get() : ModItems.BLOOD_SKULL_GU.get();
            };
        }
        if (mob instanceof com.guzhenren.content.entity.LightningWolfEntity) {
            return switch (tier) {
                case 1 -> ModItems.WHIRLING_MOON_GU.get();
                case 2 -> rand.nextBoolean() ? ModItems.GOLDEN_MOON_GU.get() : ModItems.CRIMSON_MOON_GU.get();
                default -> rand.nextBoolean() ? ModItems.FIXED_IMMORTAL_STAR_GU.get() : ModItems.BLIZZARD_CORE_GU.get();
            };
        }
        List<Supplier<? extends Item>> pool = switch (tier) {
            case 1 -> TIER_1_GU;
            case 2 -> TIER_2_GU;
            default -> TIER_3_GU;
        };
        return pool.get(rand.nextInt(pool.size())).get();
    }

    @SubscribeEvent
    public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof Monster monster)) return;
        CompoundTag pd = monster.getPersistentData();
        if (pd.getBoolean(TAG_CHECKED)) return;
        pd.putBoolean(TAG_CHECKED, true);

        float totalChance = com.guzhenren.config.GuZhenRenConfig.beastKingChance();
        if (totalChance <= 0.0f) return;
        // 3 loài Hoang Thú 3D có tỉ lệ tiến hóa Thú Vương cao hơn hẳn quái vanilla!
        if (monster instanceof com.guzhenren.content.entity.WildBeastEntity) {
            totalChance = Math.min(0.45f, totalChance * 3.5f);
        }
        float roll = monster.getRandom().nextFloat();
        if (roll < totalChance * 0.14f) {
            promoteToBeastKing(monster, 3);
        } else if (roll < totalChance * 0.42f) {
            promoteToBeastKing(monster, 2);
        } else if (roll < totalChance) {
            promoteToBeastKing(monster, 1);
        }
    }

    /**
     * Vòng lặp kỹ năng Cổ Hoang Dã ký sinh của Thú Vương khi đang chiến đấu!
     * Lọc nhanh qua isCurrentlyGlowing() để bỏ qua 99% mob thường mà không phải đọc NBT mỗi tick.
     */
    @SubscribeEvent
    public static void onEntityTickPost(EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        if (!mob.isCurrentlyGlowing() || !mob.hasCustomName()) return;
        int tier = mob.getPersistentData().getInt(TAG_BEAST_KING_TIER);
        if (tier <= 0) return;
        if (!(mob.level() instanceof ServerLevel level)) return;

        // Hào quang đặc trưng theo bậc Thú Vương
        if (mob.tickCount % 10 == 0) {
            var particle = tier == 3 ? ParticleTypes.DRAGON_BREATH : (tier == 2 ? ParticleTypes.CRIMSON_SPORE : ParticleTypes.WAX_ON);
            level.sendParticles(particle, mob.getX(), mob.getY() + mob.getBbHeight() * 0.6, mob.getZ(),
                    tier * 2, 0.35, 0.4, 0.35, 0.02);
        }

        // Mỗi 80 ticks (4 giây), nếu đang có mục tiêu gần -> Thôi động Cổ Hoang Dã ký sinh!
        if (mob.tickCount % 80 == 0 && mob.getTarget() instanceof LivingEntity target && target.isAlive()) {
            double distSq = mob.distanceToSqr(target);
            if (distSq <= 196.0) { // trong 14 block
                castParasiticGuSkill(mob, target, level, tier);
            }
        }
    }

    private static void castParasiticGuSkill(Mob king, LivingEntity target, ServerLevel level, int tier) {
        float dmg = 3.0f + tier * 2.5f;
        Vec3 from = king.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 diff = to.subtract(from);
        double dist = Math.max(1.0, diff.length());
        Vec3 step = diff.scale(1.0 / dist);

        var pType = tier == 3 ? ParticleTypes.END_ROD : (tier == 2 ? ParticleTypes.FLAME : ParticleTypes.SOUL_FIRE_FLAME);
        for (double d = 0.8; d <= dist; d += 0.7) {
            Vec3 p = from.add(step.scale(d));
            level.sendParticles(pType, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.01);
        }

        target.hurt(level.damageSources().indirectMagic(king, king), dmg);
        if (tier >= 2) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
        if (tier >= 3) {
            Vec3 push = target.position().subtract(king.position()).normalize().scale(0.8);
            target.push(push.x, 0.35, push.z);
        }
        level.playSound(null, king.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.8f, 0.85f + tier * 0.15f);
    }

    /**
     * Hạ gục Thú Vương: chắc chắn rơi Cổ Hoang Dã ký sinh + Nguyên Thạch + Cổ Phương!
     */
    @SubscribeEvent
    public static void onBeastKingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof Mob mob) || mob.level().isClientSide) return;
        int tier = mob.getPersistentData().getInt(TAG_BEAST_KING_TIER);
        if (tier <= 0) return;

        String guIdStr = mob.getPersistentData().getString(TAG_PARASITE_GU);
        ResourceLocation guRl = ResourceLocation.tryParse(guIdStr);
        Item guItem = guRl != null ? BuiltInRegistries.ITEM.get(guRl) : Items.AIR;
        if (guItem != Items.AIR) {
            ItemStack dropGu = new ItemStack(guItem);
            dropGu.set(ModDataComponents.GU_INSTANCE, GuInstanceData.WILD_CAPTURED);
            mob.spawnAtLocation(dropGu);
        }
        mob.spawnAtLocation(new ItemStack(ModItems.PRIMEVAL_STONE.get(), 4 * tier + mob.getRandom().nextInt(5)));
        mob.spawnAtLocation(new ItemStack(ModItems.BEAST_TENDON.get(), 1 + tier));
        if (tier >= 2 || mob.getRandom().nextFloat() < 0.45f) {
            mob.spawnAtLocation(new ItemStack(ModItems.GU_RECIPE_SCROLL.get()));
        }
        if (event.getSource().getEntity() instanceof ServerPlayer killer) {
            killer.sendSystemMessage(Component.translatable("message.guzhenren.beast_king_slain", mob.getDisplayName()));
        }
    }

    /**
     * Sinh thái tự nhiên quanh người chơi: Cổ Hoang Dã bay lượn & Thương Nhân Cổ Sư ban ngày.
     */
    @SubscribeEvent
    public static void onPlayerEcologyTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        ServerLevel level = player.serverLevel();
        if (!level.dimension().equals(Level.OVERWORLD)) return;

        long time = level.getGameTime();
        RandomSource rand = level.random;

        // 1. Mỗi ~45 giây (900 ticks): cơ hội xuất hiện 1 Cổ Trùng Hoang Dã bay lơ lửng gần đó
        if ((time + player.getId() * 31L) % 900L == 0L && rand.nextFloat() < com.guzhenren.config.GuZhenRenConfig.wildGuChance()) {
            AABB nearBox = player.getBoundingBox().inflate(64.0);
            if (level.getEntitiesOfClass(WildGuEntity.class, nearBox).size() < 2) {
                BlockPos spawnPos = findSurfaceAround(level, player.blockPosition(), rand, 14, 30);
                if (spawnPos != null) {
                    WildGuEntity wild = ModEntities.WILD_GU.get().create(level);
                    if (wild != null) {
                        wild.moveTo(spawnPos.getX() + 0.5, spawnPos.getY() + 1.4, spawnPos.getZ() + 0.5, rand.nextFloat() * 360f, 0f);
                        wild.rollRandomWildGu();
                        level.addFreshEntity(wild);
                    }
                }
            }
        }

        // 2. Ban ngày, mỗi ~4 phút (4800 ticks): cơ hội Thương Nhân Cổ Sư đi ngang qua
        if (level.isDay() && (time + player.getId() * 97L) % 4800L == 0L && rand.nextFloat() < com.guzhenren.config.GuZhenRenConfig.caravanChance()) {
            AABB traderBox = player.getBoundingBox().inflate(128.0);
            if (level.getEntitiesOfClass(CaravanMerchantEntity.class, traderBox).isEmpty()) {
                BlockPos spawnPos = findSurfaceAround(level, player.blockPosition(), rand, 20, 38);
                if (spawnPos != null) {
                    CaravanMerchantEntity merchant = ModEntities.CARAVAN_MERCHANT.get().create(level);
                    if (merchant != null) {
                        merchant.moveTo(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5, rand.nextFloat() * 360f, 0f);
                        level.addFreshEntity(merchant);
                        player.displayClientMessage(Component.translatable("message.guzhenren.caravan_arrived"), true);
                    }
                }
            }
        }
    }

    private static BlockPos findSurfaceAround(ServerLevel level, BlockPos center, RandomSource rand, int minR, int maxR) {
        for (int tries = 0; tries < 8; tries++) {
            double angle = rand.nextDouble() * Math.PI * 2.0;
            double dist = minR + rand.nextDouble() * (maxR - minR);
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!level.hasChunkAt(new BlockPos(x, center.getY(), z))) continue;
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, y, z);
            if (y > level.getMinBuildHeight() + 5 && level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()) {
                return pos;
            }
        }
        return null;
    }
}
