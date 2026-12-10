package com.itmecasey.barelytinkered.neoforge;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.client.ModularProjectileRenderer;
import com.itmecasey.barelytinkered.client.screen.AssemblyTableScreen;
import com.itmecasey.barelytinkered.client.screen.SmeltryScreen;
import com.itmecasey.barelytinkered.client.screen.StationScreens;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** Client-only wiring, kept in its own class so a dedicated server never loads the client types it names. */
final class NeoForgeClientSetup {
    private NeoForgeClientSetup() {}

    static void install(IEventBus modBus) {
        modBus.addListener(NeoForgeClientSetup::registerScreens);
        modBus.addListener(NeoForgeClientSetup::registerRenderers);
        modBus.addListener(NeoForgeClientSetup::registerColors);
        startDevTour();
    }

    /** Starts the development tour when BARELYTINKERED_TOUR is set and this build was made with -PdevTools; does nothing otherwise. */
    private static void startDevTour() {
        if (System.getenv("BARELYTINKERED_TOUR") == null) {
            return;
        }
        try {
            Class.forName("com.itmecasey.barelytinkered.dev.Tour").getMethod("start").invoke(null);
        } catch (ReflectiveOperationException e) {
            // release build: no tour classes
        }
    }

    private static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ModContent.FORGING_ANVIL_MENU, StationScreens.ForgingAnvil::new);
        event.register(ModContent.SMELTRY_MENU, SmeltryScreen::new);
        event.register(ModContent.SEWING_MACHINE_MENU, StationScreens.SewingMachine::new);
        event.register(ModContent.PART_BENCH_MENU, StationScreens.PartBench::new);
        event.register(ModContent.ASSEMBLY_TABLE_MENU, AssemblyTableScreen::new);
    }

    private static void registerColors(RegisterColorHandlersEvent.Item event) {
        com.itmecasey.barelytinkered.client.TinkerColors.register((color, item) -> event.register(color, item));
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModContent.MODULAR_PROJECTILE, ModularProjectileRenderer::new);
    }
}
