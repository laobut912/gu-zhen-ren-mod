package com.guzhenren.registry;

import com.guzhenren.GuZhenRenMod;
import com.guzhenren.compat.geckolib.GeckoLibCompat;
import com.guzhenren.content.entity.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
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

    // ==================== 3 HOANG THÚ 3D GECKOLIB ====================
    public static final DeferredHolder<EntityType<?>, EntityType<LightningWolfEntity>> LIGHTNING_WOLF =
            ENTITIES.register("lightning_wolf", () -> {
                EntityType.EntityFactory<LightningWolfEntity> factory = ModList.get().isLoaded("geckolib")
                        ? GeckoLibCompat.createLightningWolfFactory()
                        : LightningWolfEntity::new;
                return EntityType.Builder.of(factory, MobCategory.MONSTER)
                        .sized(0.95f, 1.05f)
                        .clientTrackingRange(10)
                        .build("lightning_wolf");
            });

    public static final DeferredHolder<EntityType<?>, EntityType<ArmoredBearEntity>> ARMORED_BEAR =
            ENTITIES.register("armored_bear", () -> {
                EntityType.EntityFactory<ArmoredBearEntity> factory = ModList.get().isLoaded("geckolib")
                        ? GeckoLibCompat.createArmoredBearFactory()
                        : ArmoredBearEntity::new;
                return EntityType.Builder.of(factory, MobCategory.MONSTER)
                        .sized(1.45f, 1.85f)
                        .clientTrackingRange(10)
                        .build("armored_bear");
            });

    public static final DeferredHolder<EntityType<?>, EntityType<BloodBatEntity>> BLOOD_BAT =
            ENTITIES.register("blood_bat", () -> {
                EntityType.EntityFactory<BloodBatEntity> factory = ModList.get().isLoaded("geckolib")
                        ? GeckoLibCompat.createBloodBatFactory()
                        : BloodBatEntity::new;
                return EntityType.Builder.of(factory, MobCategory.MONSTER)
                        .sized(0.95f, 0.95f)
                        .clientTrackingRange(10)
                        .build("blood_bat");
            });

    private ModEntities() {}

    @SubscribeEvent
    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(CARAVAN_MERCHANT.get(), CaravanMerchantEntity.createAttributes().build());
        event.put(LIGHTNING_WOLF.get(), LightningWolfEntity.createAttributes().build());
        event.put(ARMORED_BEAR.get(), ArmoredBearEntity.createAttributes().build());
        event.put(BLOOD_BAT.get(), BloodBatEntity.createAttributes().build());
    }

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(LIGHTNING_WOLF.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(ARMORED_BEAR.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(BLOOD_BAT.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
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
