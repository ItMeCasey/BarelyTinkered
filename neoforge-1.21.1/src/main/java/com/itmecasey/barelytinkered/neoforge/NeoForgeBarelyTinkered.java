package com.itmecasey.barelytinkered.neoforge;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.data.TinkerDataReloadListener;
import com.itmecasey.barelytinkered.hook.TinkerEvents;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.item.ItemEntity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

/** NeoForge entry point. All content and logic live in common/ and version-1.21.1/; this class only wires NeoForge into them. */
@Mod(BarelyTinkered.MODID)
public final class NeoForgeBarelyTinkered {
    public NeoForgeBarelyTinkered(IEventBus modBus, net.neoforged.fml.ModContainer container) {
        modBus.addListener(NeoForgeBarelyTinkered::register);
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.COMMON, NeoForgeConfig.SPEC);
        NeoForgeConfig.install();
        com.itmecasey.barelytinkered.script.TinkerScripts.install(net.neoforged.fml.loading.FMLPaths.GAMEDIR.get());
        modBus.addListener(NeoForgeBarelyTinkered::registerPayloads);
        com.itmecasey.barelytinkered.data.TinkerSync.sender = (player, data) -> PacketDistributor.sendToPlayer(player, new SyncPayload(data));
        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::onDatapackSync);

        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::onBreakBlock);
        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::onBlockDrops);
        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::onLivingDeath);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.living.LivingDamageEvent.Post e) ->
                TinkerEvents.onLivingDamage(e.getEntity(), e.getSource(), e.getOriginalDamage()));
        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::onPlayerTick);
        NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.entity.player.PlayerContainerEvent.Open e) ->
                TinkerEvents.onContainerOpen(e.getEntity(), e.getContainer()));
        NeoForge.EVENT_BUS.addListener(NeoForgeBarelyTinkered::addServerReloadListeners);

        if (FMLEnvironment.dist == Dist.CLIENT) {
            NeoForgeClientSetup.install(modBus);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks((name, block) -> helper.register(ModContent.id(name), block)));
        event.register(Registries.ARMOR_MATERIAL, helper -> ModContent.registerArmorMaterials((name, material) -> helper.register(ModContent.id(name), material)));
        event.register(Registries.ITEM, helper -> {
            ModContent.registerItems((name, item) -> helper.register(ModContent.id(name), item));
            ModContent.registerItemAliases(net.minecraft.core.registries.BuiltInRegistries.ITEM::addAlias);
        });
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> ModContent.registerDataComponents((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ModContent.registerBlockEntities((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.MENU, helper -> ModContent.registerMenus((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.ENTITY_TYPE, helper -> ModContent.registerEntities((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
    }

    private static void onBreakBlock(BlockEvent.BreakEvent event) {
        TinkerEvents.onBlockBreak(event.getPlayer(), event.getPlayer().level(), event.getPos(), event.getState());
    }

    private static void onBlockDrops(BlockDropsEvent event) {
        java.util.List<ItemEntity> drops = event.getDrops();
        TinkerEvents.onBlockDrops(event.getLevel(), event.getPos(), event.getState(), event.getTool(), event.getBreaker(), drops);
    }

    private static void onLivingDeath(LivingDeathEvent event) {
        TinkerEvents.onLivingDeath(event.getEntity(), event.getSource());
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        TinkerEvents.onPlayerTick(event.getEntity());
    }

    private static void addServerReloadListeners(AddReloadListenerEvent event) {
        event.addListener(new TinkerDataReloadListener());
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        event.registrar("1").optional().playToClient(SyncPayload.TYPE, SyncPayload.CODEC, SyncPayload::handle);
    }

    private static void onDatapackSync(OnDatapackSyncEvent event) {
        event.getRelevantPlayers().forEach(com.itmecasey.barelytinkered.data.TinkerSync::sendTo);
    }
}
