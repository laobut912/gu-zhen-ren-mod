package com.guzhenren.compat.geckolib;

import com.guzhenren.content.entity.BeastPhantomEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * Thực thể Thú Lực Hư Ảnh 3D có xương hoạt ảnh (GeckoLib 4 GeoEntity).
 */
public class GeckoPhantomEntity extends BeastPhantomEntity implements GeoEntity {
    private static final RawAnimation ROAR_ANIM = RawAnimation.begin().thenLoop("animation.beast_phantom.roar");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public GeckoPhantomEntity(EntityType<? extends BeastPhantomEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "roar_controller", 2, state -> state.setAndContinue(ROAR_ANIM)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
