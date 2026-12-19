package com.itmecasey.barelytinkered.forge;

import com.itmecasey.barelytinkered.BarelyTinkered;
import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.data.TinkerDataReloadListener;
import com.itmecasey.barelytinkered.hook.TinkerEvents;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.AddReloadListenerEvent;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegisterEvent;

/** Forge entry point. All content and logic live in common/ and version-1.21.1/; this class only wires Forge into them. */
@Mod(BarelyTinkered.MODID)
public final class ForgeBarelyTinkered {
    private static net.minecraftforge.network.SimpleChannel channel;

    public ForgeBarelyTinkered(FMLJavaModLoadingContext context) {
        context.registerConfig(net.minecraftforge.fml.config.ModConfig.Type.COMMON, ForgeConfig.SPEC);
        ForgeConfig.install();
        IEventBus modBus = context.getModEventBus();
        modBus.addListener(ForgeBarelyTinkered::register);
        com.itmecasey.barelytinkered.script.TinkerScripts.install(net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get());

        channel = net.minecraftforge.network.ChannelBuilder.named(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(BarelyTinkered.MODID, "sync"))
                .networkProtocolVersion(1).optional().simpleChannel();
        channel.messageBuilder(SyncMessage.class).codec(SyncMessage.CODEC).consumerMainThread(SyncMessage::handle).add();
        com.itmecasey.barelytinkered.data.TinkerSync.sender = (player, data) ->
                channel.send(new SyncMessage(data), net.minecraftforge.network.PacketDistributor.PLAYER.with(player));

        MinecraftForge.EVENT_BUS.addListener((OnDatapackSyncEvent e) -> {
            List<ServerPlayer> players = e.getPlayer() != null ? List.of(e.getPlayer()) : e.getPlayerList().getPlayers();
            players.forEach(com.itmecasey.barelytinkered.data.TinkerSync::sendTo);
        });
        MinecraftForge.EVENT_BUS.addListener((BlockEvent.BreakEvent e) ->
                TinkerEvents.onBlockBreak(e.getPlayer(), e.getPlayer().level(), e.getPos(), e.getState()));
        MinecraftForge.EVENT_BUS.addListener((LivingDeathEvent e) -> TinkerEvents.onLivingDeath(e.getEntity(), e.getSource()));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.living.LivingDamageEvent e) ->
                TinkerEvents.onLivingDamage(e.getEntity(), e.getSource(), e.getAmount()));
        MinecraftForge.EVENT_BUS.addListener((TickEvent.PlayerTickEvent.Post e) -> TinkerEvents.onPlayerTick(e.player));
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.event.entity.player.PlayerContainerEvent.Open e) ->
                TinkerEvents.onContainerOpen(e.getEntity(), e.getContainer()));
        MinecraftForge.EVENT_BUS.addListener((AddReloadListenerEvent e) -> e.addListener(new TinkerDataReloadListener()));

        if (FMLEnvironment.dist.isClient()) {
            ForgeClientSetup.install(context);
        }
    }

    private static void register(RegisterEvent event) {
        event.register(Registries.BLOCK, helper -> ModContent.registerBlocks((name, block) -> helper.register(ModContent.id(name), block)));
        event.register(Registries.ARMOR_MATERIAL, helper -> ModContent.registerArmorMaterials((name, material) -> helper.register(ModContent.id(name), material)));
        event.register(Registries.ITEM, helper -> {
            ModContent.registerItems((name, item) -> helper.register(ModContent.id(name), item));
            ModContent.registerLegacyGearShims((name, item) -> helper.register(ModContent.id(name), item));
        });
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> ModContent.registerDataComponents((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.BLOCK_ENTITY_TYPE, helper -> ModContent.registerBlockEntities((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.MENU, helper -> ModContent.registerMenus((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.ENTITY_TYPE, helper -> ModContent.registerEntities((name, type) -> helper.register(ModContent.id(name), type)));
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(ModContent.id("main"), ModContent.creativeTab()));
        event.register(ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, helper -> helper.register(ModContent.id("tinker_drops"), TinkerDropsModifier.CODEC));
    }
}
