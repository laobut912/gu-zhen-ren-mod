package com.guzhenren.compat.geckolib;

import com.guzhenren.content.entity.BeastPhantomEntity;
import net.minecraft.world.entity.EntityType;

public final class GeckoLibCompat {
    private GeckoLibCompat() {}

    public static EntityType.EntityFactory<BeastPhantomEntity> createGeckoPhantomFactory() {
        return GeckoPhantomEntity::new;
    }
}
