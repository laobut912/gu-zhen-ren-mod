package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.compat.geckolib.GeckoLibCompat;
import com.guzhenren.content.entity.BeastPhantomEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, GuZhenRenMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<BeastPhantomEntity>> BEAST_PHANTOM =
            ENTITIES.register("beast_phantom", () -> {
                EntityType.EntityFactory<BeastPhantomEntity> factory = ModList.get().isLoaded("geckolib")
                        ? GeckoLibCompat.createGeckoPhantomFactory()
                        : BeastPhantomEntity::new;
                return EntityType.Builder.of(factory, MobCategory.MISC)
                        .sized(1.4f, 1.8f)
                        .clientTrackingRange(8)
                        .updateInterval(2)
                        .build("beast_phantom");
            });

    private ModEntities() {}

    public static void spawnBeastPhantom(ServerLevel level, ServerPlayer caster, int durationTicks) {
        BeastPhantomEntity phantom = BEAST_PHANTOM.get().create(level);
        if (phantom != null) {
            phantom.moveTo(caster.getX(), caster.getY() + 1.15, caster.getZ(), caster.getYRot(), 0.0f);
            phantom.setMaxLife(durationTicks);
            level.addFreshEntity(phantom);
        }
    }

    public static void register(IEventBus eventBus) {
        ENTITIES.register(eventBus);
    }
}
