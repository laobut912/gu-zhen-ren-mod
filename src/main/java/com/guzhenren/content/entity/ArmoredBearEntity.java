package com.guzhenren.content.entity;

import com.guzhenren.api.GuPath;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Thiết Giáp Hùng (Cự Thú Lực Đạo): Giáp dày, sát thương nặng, định kỳ giáng trọng chưởng gây địa chấn hất tung!
 */
public class ArmoredBearEntity extends WildBeastEntity {
    public ArmoredBearEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0)
                .add(Attributes.ARMOR, 8.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ATTACK_DAMAGE, 9.0)
                .add(Attributes.ATTACK_KNOCKBACK, 1.5)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.65)
                .add(Attributes.FOLLOW_RANGE, 22.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.05, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.75));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel level) {
            if (this.tickCount % 100 == 0 && this.getTarget() instanceof LivingEntity target && target.isAlive()) {
                if (this.distanceToSqr(target) <= 36.0) {
                    performEarthSlam(level);
                }
            }
        }
    }

    private void performEarthSlam(ServerLevel level) {
        triggerAttackAnimation(14);
        level.sendParticles(ParticleTypes.EXPLOSION, this.getX(), this.getY() + 0.5, this.getZ(), 3, 1.2, 0.2, 1.2, 0.05);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, this.getX(), this.getY() + 0.3, this.getZ(), 20, 2.2, 0.2, 2.2, 0.05);
        float dmg = 6.5f + getKingTier() * 3.0f;
        AABB box = this.getBoundingBox().inflate(5.5);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box,
                t -> t != this && t.isAlive() && !(t instanceof ArmoredBearEntity))) {
            e.hurt(level.damageSources().mobAttack(this), dmg);
            Vec3 push = e.position().subtract(this.position()).normalize().scale(1.1);
            e.push(push.x, 0.55, push.z);
            e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1));
        }
        level.playSound(null, this.blockPosition(), SoundEvents.RAVAGER_ROAR, this.getSoundSource(), 0.9f, 0.75f);
    }

    @Override
    public GuPath getPreferredPath() {
        return GuPath.STRENGTH;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.POLAR_BEAR_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.POLAR_BEAR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.POLAR_BEAR_DEATH;
    }
}
