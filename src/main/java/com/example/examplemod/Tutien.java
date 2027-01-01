package com.example.examplemod;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import org.slf4j.Logger;

import com.example.examplemod.client.FlightHandler;
import com.example.examplemod.client.TutienHud;
import com.example.examplemod.client.TutienVfxHandler;
import com.example.examplemod.common.TutienParticles;
import com.example.examplemod.common.TutienRegistrar;
import com.example.examplemod.common.network.TutienNetwork;
import com.example.examplemod.core.TutienRealmManager;
import com.example.examplemod.data.TutienDataLoader;

// Main mod class for the TuTien (Xianxia / cultivation) mod.
// Boots the realm system, data loading, networking and registries.
@Mod(Tutien.MODID)
public final class Tutien {
    public static final String MODID = "tutien";
    private static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Creative tab: the mod's cultivation items (realm seal orbs, pills, ...)
    public static final RegistryObject<CreativeModeTab> TUTIEN_TAB = CREATIVE_MODE_TABS.register("tutien", () ->
            CreativeModeTab.builder()
                    .title(net.minecraft.network.chat.Component.literal("Tu Tiên"))
                    .icon(() -> TutienItems.REALM_SEAL_ORB.get().getDefaultInstance())
                    .displayItems((parameters, output) -> {
                        output.accept(TutienItems.REALM_SEAL_ORB.get());
                        output.accept(TutienItems.BREAKTHROUGH_PILL.get());
                    })
                    .build());

    private static volatile boolean initialized = false;

    public Tutien(FMLJavaModLoadingContext context) {
        var modBusGroup = context.getModBusGroup();

        FMLCommonSetupEvent.getBus(modBusGroup).addListener(this::commonSetup);
        FMLClientSetupEvent.getBus(modBusGroup).addListener(this::clientSetup);

        ITEMS.register(modBusGroup);
        CREATIVE_MODE_TABS.register(modBusGroup);
        // Attributes must register before FMLCommonSetupEvent: EntityAttributeModificationEvent
        // (which adds them to entity types) fires after registration and before common setup.
        TutienRegistrar.register(modBusGroup);
        // Particle types register on the same bus, before client setup, so the
        // RegisterParticleProvidersEvent (client) can resolve them.
        TutienParticles.register(modBusGroup);

        context.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            TutienDataLoader.load(event.getSide().isClient());
            TutienRealmManager.INSTANCE.setServer(event.getSide().isDedicatedServer());
            TutienNetwork.register();
            LOGGER.info("[TuTien] Core systems registered: 36 realms / {} groups loaded",
                    TutienRealmManager.INSTANCE.getGroupCount());
            initialized = true;
        });
    }

    private void clientSetup(final FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            // Client-only one-time setup: the HUD overlay layers and the flight movement
            // handler are delivered on their own dedicated event buses, so they must be
            // registered explicitly (they cannot be subscribed via @Mod.EventBusSubscriber).
            TutienHud.registerOverlays();
            FlightHandler.register();
            TutienVfxHandler.register();
            LOGGER.info("[TuTien] Client setup complete");
        });
    }

    public static boolean isInitialized() {
        return initialized;
    }

    @Mod.EventBusSubscriber(modid = MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static class ClientModEvents {
        @SubscribeEvent
        public static void onClientSetup(FMLClientSetupEvent event) {
            LOGGER.info("[TuTien] Client side ready");
        }
    }
}
