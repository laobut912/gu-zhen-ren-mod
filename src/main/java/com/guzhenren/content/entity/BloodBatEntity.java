package com.guzhenren.content.entity;

import com.guzhenren.api.GuPath;
import com.guzhenren.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Huyết Sát Bức (Ác Thú Huyết Đạo): Bay lượn cơ động, cắn hút máu và phóng tia Huyết Sát Quang!
 */
public class BloodBatEntity extends WildBeastEntity {
    public BloodBatEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.moveControl = new FlyingMoveControl(this, 20, true);
        this.xpReward = 14;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.FLYING_SPEED, 0.55)
                .add(Attributes.MOVEMENT_SPEED, 0.30)
                .add(Attributes.ATTACK_DAMAGE, 5.5)
                .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
        nav.setCanOpenDoors(false);
        nav.setCanFloat(true);
        return nav;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.3, true));
        this.goalSelector.addGoal(4, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit) {
            this.heal(2.5f + getKingTier() * 1.2f);
            if (this.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, target.getX(), target.getY() + 1.0, target.getZ(), 5, 0.2, 0.2, 0.2, 0.05);
            }
        }
        return hit;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel level) {
            if (this.tickCount % 95 == 0 && this.getTarget() instanceof LivingEntity target && target.isAlive()) {
                double distSq = this.distanceToSqr(target);
                if (distSq >= 9.0 && distSq <= 169.0) {
                    fireBloodBolt(level, target);
                }
            }
        }
    }

    private void fireBloodBolt(ServerLevel level, LivingEntity target) {
        triggerAttackAnimation(10);
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 dir = to.subtract(from);
        double dist = Math.max(1.0, dir.length());
        Vec3 step = dir.scale(1.0 / dist);
        for (double d = 0.6; d <= dist; d += 0.65) {
            Vec3 p = from.add(step.scale(d));
            level.sendParticles(ParticleTypes.CRIMSON_SPORE, p.x, p.y, p.z, 3, 0.1, 0.1, 0.1, 0.01);
        }
        float dmg = 4.0f + getKingTier() * 2.0f;
        if (target.hurt(level.damageSources().indirectMagic(this, this), dmg)) {
            this.heal(dmg * 0.4f);
        }
        level.playSound(null, this.blockPosition(), SoundEvents.PHANTOM_BITE, this.getSoundSource(), 0.8f, 1.3f);
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        if (level.random.nextFloat() < 0.75f) {
            this.spawnAtLocation(new ItemStack(ModItems.BLOOD_ESSENCE.get(), 1 + level.random.nextInt(2)));
        }
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        // Không nhận sát thương rơi khi bay
    }

    @Override
    public GuPath getPreferredPath() {
        return GuPath.BLOOD;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }
}
