package com.itmecasey.barelytinkered.forge;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.client.ModularProjectileRenderer;
import com.itmecasey.barelytinkered.client.TinkerColors;
import com.itmecasey.barelytinkered.client.screen.AssemblyTableScreen;
import com.itmecasey.barelytinkered.client.screen.SmeltryScreen;
import com.itmecasey.barelytinkered.client.screen.StationScreens;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterColorHandlersEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Client-only wiring, kept in its own class so a dedicated server never loads the client types it names. */
final class ForgeClientSetup {
    private ForgeClientSetup() {}

    static void install(FMLJavaModLoadingContext context) {
        IEventBus modBus = context.getModEventBus();
        modBus.addListener((FMLClientSetupEvent e) -> e.enqueueWork(() -> {
            MenuScreens.register(ModContent.FORGING_ANVIL_MENU, StationScreens.ForgingAnvil::new);
            MenuScreens.register(ModContent.SMELTRY_MENU, SmeltryScreen::new);
            MenuScreens.register(ModContent.SEWING_MACHINE_MENU, StationScreens.SewingMachine::new);
            MenuScreens.register(ModContent.PART_BENCH_MENU, StationScreens.PartBench::new);
            MenuScreens.register(ModContent.ASSEMBLY_TABLE_MENU, AssemblyTableScreen::new);
        }));
        modBus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(ModContent.MODULAR_PROJECTILE, ModularProjectileRenderer::new));
        modBus.addListener((RegisterColorHandlersEvent.Item e) -> TinkerColors.register((color, item) -> e.register(color, item)));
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
}
