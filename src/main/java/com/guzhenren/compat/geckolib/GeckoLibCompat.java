package com.guzhenren.compat.geckolib;

import com.guzhenren.content.entity.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Cầu nối tạo thực thể GeckoLib 4 cho Thú Lực Hư Ảnh và 3 loài Hoang Thú 3D
 * (chỉ được nạp class khi GeckoLib 4 hiện diện trên classpath).
 */
public final class GeckoLibCompat {
    private GeckoLibCompat() {}

    public static EntityType.EntityFactory<BeastPhantomEntity> createGeckoPhantomFactory() {
        return GeckoPhantomEntity::new;
    }

    public static EntityType.EntityFactory<LightningWolfEntity> createLightningWolfFactory() {
        return GeckoLightningWolfEntity::new;
    }

    public static EntityType.EntityFactory<ArmoredBearEntity> createArmoredBearFactory() {
        return GeckoArmoredBearEntity::new;
    }

    public static EntityType.EntityFactory<BloodBatEntity> createBloodBatFactory() {
        return GeckoBloodBatEntity::new;
    }

    private static <T extends WildBeastEntity & GeoEntity> void registerBeastControllers(
            T entity,
            AnimatableManager.ControllerRegistrar controllers,
            String name
    ) {
        RawAnimation idle = RawAnimation.begin().thenLoop("animation." + name + ".idle");
        RawAnimation walk = RawAnimation.begin().thenLoop("animation." + name + ".walk");
        RawAnimation attack = RawAnimation.begin().thenPlay("animation." + name + ".attack");

        controllers.add(new AnimationController<>(entity, "move_controller", 3, state ->
                state.setAndContinue(state.isMoving() ? walk : idle)));
        controllers.add(new AnimationController<>(entity, "attack_controller", 2, state -> {
            if (entity.getAttackTicks() > 0) {
                return state.setAndContinue(attack);
            }
            state.getController().forceAnimationReset();
            return PlayState.STOP;
        }));
    }

    public static final class GeckoLightningWolfEntity extends LightningWolfEntity implements GeoEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public GeckoLightningWolfEntity(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            registerBeastControllers(this, controllers, "lightning_wolf");
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }

    public static final class GeckoArmoredBearEntity extends ArmoredBearEntity implements GeoEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public GeckoArmoredBearEntity(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            registerBeastControllers(this, controllers, "armored_bear");
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }

    public static final class GeckoBloodBatEntity extends BloodBatEntity implements GeoEntity {
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public GeckoBloodBatEntity(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            registerBeastControllers(this, controllers, "blood_bat");
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return cache;
        }
    }
}
