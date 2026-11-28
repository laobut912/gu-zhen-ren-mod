package com.guzhenren;

import com.guzhenren.compat.curios.GuZhenRenCuriosCompat;
import com.guzhenren.config.GuZhenRenConfig;
import com.guzhenren.network.ModNetworking;
import com.guzhenren.registry.*;
import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import org.slf4j.Logger;

@Mod(GuZhenRenMod.MOD_ID)
public class GuZhenRenMod {
    public static final String MOD_ID = "guzhenren";
    public static final Logger LOGGER = LogUtils.getLogger();

    public GuZhenRenMod(IEventBus modEventBus, ModContainer modContainer) {
        LOGGER.info("Initializing Co Chan Nhan (Gu Zhen Ren) Mod on NeoForge 1.21.1...");
        modContainer.registerConfig(ModConfig.Type.SERVER, GuZhenRenConfig.SERVER_SPEC);

        ModDataComponents.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModMenus.register(modEventBus);
        ModEntities.register(modEventBus);

        modEventBus.addListener(ModDatapackRegistries::onNewDatapackRegistries);
        modEventBus.addListener(ModNetworking::registerPayloads);
        modEventBus.addListener(this::onCommonSetup);

        if (ModList.get().isLoaded("curios")) {
            modEventBus.addListener(GuZhenRenCuriosCompat::registerCapabilities);
        }
    }

    private void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(ModGameRules::init);
    }
}
