package com.guzhenren.content.entity;

import com.guzhenren.api.GuPath;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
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
import net.minecraft.world.phys.Vec3;

/**
 * Điện Nhãn Lang (Thanh Mao Sơn): Tốc độ cực cao, mắt lôi quang, có thể phóng Lôi Điện Quang Tiễn khi truy đuổi!
 */
public class LightningWolfEntity extends WildBeastEntity {
    public LightningWolfEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 12;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 32.0)
                .add(Attributes.MOVEMENT_SPEED, 0.36)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 26.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, 0.45f));
        this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.25, true));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10.0f));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && this.level() instanceof ServerLevel level) {
            if (this.tickCount % 90 == 0 && this.getTarget() instanceof LivingEntity target && target.isAlive()) {
                double distSq = this.distanceToSqr(target);
                if (distSq >= 9.0 && distSq <= 169.0) {
                    fireLightningBolt(level, target);
                }
            }
        }
    }

    private void fireLightningBolt(ServerLevel level, LivingEntity target) {
        triggerAttackAnimation(10);
        Vec3 from = this.getEyePosition();
        Vec3 to = target.getEyePosition();
        Vec3 dir = to.subtract(from);
        double dist = Math.max(1.0, dir.length());
        Vec3 step = dir.scale(1.0 / dist);
        for (double d = 0.6; d <= dist; d += 0.6) {
            Vec3 p = from.add(step.scale(d));
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0.02);
        }
        float dmg = 4.0f + getKingTier() * 2.0f;
        target.hurt(level.damageSources().indirectMagic(this, this), dmg);
        level.playSound(null, this.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, this.getSoundSource(), 0.55f, 1.6f);
    }

    @Override
    public GuPath getPreferredPath() {
        return GuPath.MOON;
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.WOLF_GROWL;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOLF_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOLF_DEATH;
    }
}
