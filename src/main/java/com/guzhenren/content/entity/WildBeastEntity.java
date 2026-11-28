package com.guzhenren.content.entity;

import com.guzhenren.api.GuPath;
import com.guzhenren.registry.ModItems;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Lớp cha chung cho các loài Hoang Thú 3D (Điện Nhãn Lang, Thiết Giáp Hùng, Huyết Sát Bức).
 * Đồng bộ trạng thái đòn đánh (cho animation GeckoLib) và bậc Thú Vương (scale thân hình + hào quang).
 */
public abstract class WildBeastEntity extends Monster {
    private static final EntityDataAccessor<Integer> DATA_ATTACK_TICKS =
            SynchedEntityData.defineId(WildBeastEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_KING_TIER =
            SynchedEntityData.defineId(WildBeastEntity.class, EntityDataSerializers.INT);

    protected WildBeastEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ATTACK_TICKS, 0);
        builder.define(DATA_KING_TIER, 0);
    }

    public int getAttackTicks() {
        return this.entityData.get(DATA_ATTACK_TICKS);
    }

    public void triggerAttackAnimation(int durationTicks) {
        this.entityData.set(DATA_ATTACK_TICKS, durationTicks);
    }

    public int getKingTier() {
        return this.entityData.get(DATA_KING_TIER);
    }

    public void setKingTier(int tier) {
        this.entityData.set(DATA_KING_TIER, Math.clamp(tier, 0, 3));
    }

    public float getVisualScale() {
        return switch (getKingTier()) {
            case 1 -> 1.22f;
            case 2 -> 1.42f;
            case 3 -> 1.65f;
            default -> 1.0f;
        };
    }

    /** Lưu Phái đặc trưng của loài Hoang Thú này (để Thú Vương mang đúng Cổ ký sinh theo loài). */
    public abstract GuPath getPreferredPath();

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide) {
            int atk = getAttackTicks();
            if (atk > 0) {
                this.entityData.set(DATA_ATTACK_TICKS, atk - 1);
            }
        }
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            triggerAttackAnimation(12);
        }
        return hit;
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (level.random.nextFloat() < 0.65f) {
            this.spawnAtLocation(new ItemStack(ModItems.BEAST_TENDON.get(), 1 + level.random.nextInt(2)));
        }
        if (level.random.nextFloat() < 0.55f) {
            this.spawnAtLocation(new ItemStack(ModItems.PRIMEVAL_STONE.get(), 1 + level.random.nextInt(3)));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("KingTier", getKingTier());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("KingTier")) {
            setKingTier(tag.getInt("KingTier"));
        }
    }
}
