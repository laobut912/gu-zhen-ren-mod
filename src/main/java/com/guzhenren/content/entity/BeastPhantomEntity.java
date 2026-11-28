package com.guzhenren.content.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Thực thể Thú Lực Hư Ảnh (Beast Strength Phantom):
 * Xuất hiện gầm vang trên đỉnh đầu / sau lưng Cổ Sư Lực Đạo khi bộc phát sát chiêu hoặc nội tại Thú Lực!
 */
public class BeastPhantomEntity extends Entity {
    private static final EntityDataAccessor<Integer> MAX_LIFE =
            SynchedEntityData.defineId(BeastPhantomEntity.class, EntityDataSerializers.INT);

    public BeastPhantomEntity(EntityType<? extends BeastPhantomEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(MAX_LIFE, 26);
    }

    public int getMaxLife() {
        return this.entityData.get(MAX_LIFE);
    }

    public void setMaxLife(int ticks) {
        this.entityData.set(MAX_LIFE, ticks);
    }

    @Override
    public void tick() {
        super.tick();
        this.setDeltaMovement(0.0, 0.035, 0.0);
        this.setPos(this.getX(), this.getY() + 0.035, this.getZ());

        if (this.level().isClientSide) {
            this.level().addParticle(ParticleTypes.FLAME,
                    this.getX() + (this.random.nextDouble() - 0.5) * 1.2,
                    this.getY() + this.random.nextDouble() * 1.4,
                    this.getZ() + (this.random.nextDouble() - 0.5) * 1.2,
                    0.0, 0.04, 0.0);
        } else if (this.tickCount >= getMaxLife()) {
            this.discard();
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag compound) {
        if (compound.contains("MaxLife")) {
            setMaxLife(compound.getInt("MaxLife"));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag compound) {
        compound.putInt("MaxLife", getMaxLife());
    }
}
