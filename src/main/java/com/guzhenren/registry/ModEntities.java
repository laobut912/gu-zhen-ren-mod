package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.compat.geckolib.GeckoLibCompat;
import com.guzhenren.content.entity.BeastPhantomEntity;
import com.guzhenren.content.entity.CaravanMerchantEntity;
import com.guzhenren.content.entity.WildGuEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@EventBusSubscriber(modid = GuZhenRenMod.MOD_ID)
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

    public static final DeferredHolder<EntityType<?>, EntityType<WildGuEntity>> WILD_GU =
            ENTITIES.register("wild_gu", () -> EntityType.Builder.of(WildGuEntity::new, MobCategory.AMBIENT)
                    .sized(0.55f, 0.55f)
                    .clientTrackingRange(6)
                    .updateInterval(2)
                    .build("wild_gu"));

    public static final DeferredHolder<EntityType<?>, EntityType<CaravanMerchantEntity>> CARAVAN_MERCHANT =
            ENTITIES.register("caravan_merchant", () -> EntityType.Builder.of(CaravanMerchantEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("caravan_merchant"));

    private ModEntities() {}

    @SubscribeEvent
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(CARAVAN_MERCHANT.get(), CaravanMerchantEntity.createAttributes().build());
    }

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
