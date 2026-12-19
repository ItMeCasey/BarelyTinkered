package com.itmecasey.barelytinkered.dev;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import java.io.File;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * Development-only client tour (-PdevTools, env BARELYTINKERED_TOUR). Makes a flat creative world, fills the four stations,
 * opens their real menus from the server, presses a tab through the screen's own handler (never the OS cursor),
 * saves screenshots under run/screenshots and quits. Progress goes to the log as BT-TOUR lines.
 */
public final class Tour {
    private static Minecraft mc;

    private Tour() {}

    public static void start() {
        Thread t = new Thread(Tour::run, "barelytinkered-tour");
        t.setDaemon(true);
        t.start();
    }

    private static void log(String s) {
        System.out.println("BT-TOUR " + s);
    }

    private static void run() {
        boolean keepOpen = "showcase".equals(System.getenv("BARELYTINKERED_TOUR"));
        try {
            while ((mc = Minecraft.getInstance()) == null) {
                Thread.sleep(200);
            }
            while (mc.gui == null || mc.level != null || mc.gui.screen() == null) {
                Thread.sleep(500);
            }
            Thread.sleep(5000);
            if ("join".equals(System.getenv("BARELYTINKERED_TOUR"))) {
                joinTest();
                return;
            }
            String worldName = keepOpen ? "bt_showcase" : "bt_tour";
            log("creating a fresh flat world");
            onClient(() -> {
                LevelSettings settings = new LevelSettings(worldName, GameType.CREATIVE,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT);
                mc.createWorldOpenFlows().createFreshLevel(worldName, settings, new WorldOptions(0L, false, false),
                        registries -> registries.lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_PRESET)
                                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
            });
            while (!(mc.level != null && mc.player != null && mc.getSingleplayerServer() != null && mc.gui.screen() == null)) {
                Thread.sleep(500);
            }
            log("in the world");
            Thread.sleep(6000);
            tour();
            log("DONE");
        } catch (Throwable t) {
            log("FAILED " + t);
            t.printStackTrace();
        } finally {
            if (!keepOpen) {
                if (mc != null) {
                    mc.execute(() -> mc.stop());
                }
                try {
                    Thread.sleep(10000);
                } catch (InterruptedException ignored) {
                    // going down anyway
                }
                Runtime.getRuntime().halt(0);
            }
        }
    }

    private static String joinPort() {
        String p = System.getenv("BARELYTINKERED_JOIN_PORT");
        return p == null ? "8840" : p;
    }

    private static int steelHeadDurability() {
        return TinkerDataRegistry.instance().getMaterial("barelytinkered:steel").orElseThrow().parts().get("head").durability();
    }

    /** Joins the dedicated test server on 127.0.0.1:8840 (it carries a datapack that makes steel heads 999 durable) and logs what the client now holds. */
    private static void joinTest() throws Exception {
        TinkerDataRegistry.instance().ensureLoadedFromClasspath();
        log("SYNC before joining: testium known " + TinkerDataRegistry.instance().getMaterial("barelytinkered:testium").isPresent());
        onClient(() -> net.minecraft.client.gui.screens.ConnectScreen.startConnecting(new TitleScreen(), mc,
                net.minecraft.client.multiplayer.resolver.ServerAddress.parseString("127.0.0.1:" + joinPort()),
                new net.minecraft.client.multiplayer.ServerData("bt", "127.0.0.1:" + joinPort(), net.minecraft.client.multiplayer.ServerData.Type.OTHER), false, null));
        for (int i = 0; i < 120 && !(mc.level != null && mc.player != null); i++) {
            Thread.sleep(500);
        }
        Thread.sleep(4000);
        log("SYNC after joining: connected=" + (mc.level != null) + " testium known " + TinkerDataRegistry.instance().getMaterial("barelytinkered:testium").isPresent());
        log("DONE");
    }

    private static ItemStack part(String part, String material) {
        return TinkerStacks.createPartStack("barelytinkered:" + part, "barelytinkered:" + material);
    }

    private static ItemStack gear(List<PartInstance> parts) {
        var r = StationServices.tryAssemble(parts, TinkerDataRegistry.instance());
        if (r.isEmpty()) {
            throw new IllegalStateException("could not assemble " + parts);
        }
        return TinkerStacks.createGearStack(r.get().gear(), 1);
    }

    private static void tour() throws Exception {
        MinecraftServer server = mc.getSingleplayerServer();
        TinkerDataRegistry.instance().ensureLoadedFromClasspath();
        if ("gear".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            gearTour(server);
            return;
        }
        if ("trinityscreen".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            trinityScreen(server);
            return;
        }
        if ("trinity".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            trinityTest(server);
            return;
        }
        if ("verify".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            verifyTour(server);
            return;
        }
        if ("armor_attrs".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            armorAttrsCheck(server);
            return;
        }
        if ("migration".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            migrationTour(server);
            return;
        }
        if ("showcase".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            showcaseTour(server);
            return;
        }
        if ("augtest".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            augTest(server);
            return;
        }
        if ("scripts".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            scriptsTour(server);
            return;
        }
        if ("viewers".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            viewersTour();
            return;
        }
        if ("misc".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            miscTour(server);
            return;
        }
        if ("hold".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            holdTour(server);
            return;
        }
        if ("drops".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            dropsTour(server);
            return;
        }
        if ("stations".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            stationsTour(server);
            return;
        }
        if ("augments".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            augmentTour(server);
            return;
        }
        if ("tint".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            tintTour(server);
            return;
        }
        if ("gui".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            guiTour(server);
            return;
        }
        if ("themes".equals(System.getenv("BARELYTINKERED_TOUR"))) {
            themesTour(server);
            return;
        }

        // Hotbar with tinted parts and gear, no screen open.
        onServer(server, player -> {
            player.getInventory().setItem(0, part("pickaxe_head", "steel"));
            player.getInventory().setItem(1, part("pickaxe_head", "bronze"));
            player.getInventory().setItem(2, part("pickaxe_head", "nethersteel"));
            player.getInventory().setItem(3, part("sword_blade", "damascus_steel"));
            player.getInventory().setItem(4, gear(List.of(
                    new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:steel"),
                    new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood"))));
            player.getInventory().setItem(5, gear(List.of(
                    new PartInstance("barelytinkered:sword_blade", "barelytinkered:damascus_steel"),
                    new PartInstance("barelytinkered:sword_crossguard", "barelytinkered:bronze"),
                    new PartInstance("barelytinkered:tool_handle", "barelytinkered:steel"))));
            player.getInventory().setItem(6, gear(List.of(
                    new PartInstance("barelytinkered:chest_core", "barelytinkered:nethersteel"),
                    new PartInstance("barelytinkered:armor_plate", "barelytinkered:steel"),
                    new PartInstance("barelytinkered:armor_lining", "barelytinkered:phantom_membrane"))));
            player.getInventory().setItem(7, new ItemStack(ModContent.item("steel_ingot"), 8));
            player.getInventory().setItem(8, new ItemStack(ModContent.item("forging_hammer")));
        });
        Thread.sleep(1500);
        shot("hotbar");

        // Stations placed next to the player, inputs filled on the block entities, menus opened by the server.
        station(server, 3, ModContent.FORGING_ANVIL, new ItemStack[] {
                new ItemStack(ModContent.item("steel_ingot"), 3), ItemStack.EMPTY, new ItemStack(ModContent.item("forging_hammer")), ItemStack.EMPTY }, "forging_anvil");
        station(server, 4, ModContent.SEWING_MACHINE, new ItemStack[] {
                new ItemStack(Items.STRING, 3), new ItemStack(ModContent.item("thread_spool")), ItemStack.EMPTY }, "sewing_machine");
        station(server, 5, ModContent.PART_BENCH, new ItemStack[] { new ItemStack(Items.OAK_PLANKS, 2) }, "part_bench");
        station(server, 6, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                part("pickaxe_head", "steel"), part("tool_handle", "wood"), part("binding_collar", "leather"), ItemStack.EMPTY }, "assembly_table");

        // Socket mode: gear and an augment in the table, tab pressed through the screen's own click handler.
        ItemStack tool = gear(List.of(
                new PartInstance("barelytinkered:pickaxe_head", "barelytinkered:steel"),
                new PartInstance("barelytinkered:tool_handle", "barelytinkered:wood")));
        station(server, 6, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                tool, new ItemStack(ModContent.item("augment_blasting_charge")), ItemStack.EMPTY, ItemStack.EMPTY }, "assembly_before_tab", false);
        onClient(() -> {
            var screen = mc.gui.screen();
            int x = (screen.width - 176) / 2 + 8 + 28 + 6;
            int y = (screen.height - 184) / 2 + 6;
            boolean ok = screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false);
            log("socket tab click -> " + ok);
        });
        Thread.sleep(1200);
        shot("assembly_socket");
        onClient(() -> mc.player.closeContainer());
    }

    /** Finds a block by its registry path (portable across versions, which name registry keys differently). */
    private static net.minecraft.world.level.block.Block blockByPath(String path) {
        for (var b : net.minecraft.core.registries.BuiltInRegistries.BLOCK) {
            if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath().equals(path)) {
                return b;
            }
        }
        throw new IllegalStateException("no block " + path);
    }

    private static String verdict(boolean ok) {
        return ok ? "PASS" : "FAIL";
    }

    /** Presses the second tab (Socket mode) of the open Assembly Table through the screen's own click handler. */
    private static void clickSocketTab() throws Exception {
        onClient(() -> {
            var screen = mc.gui.screen();
            int x = (screen.width - 176) / 2 + 8 + 28 + 6;
            int y = (screen.height - 184) / 2 + 6;
            boolean ok = screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false);
            log("VERIFY socket tab click -> " + ok);
        });
        Thread.sleep(1200);
    }

    /** Blocks removed when the middle of an 11 x 11 x 3 stone wall is broken with this stack. */
    private static int wallBreak(MinecraftServer server, ItemStack tool) throws Exception {
        final int[] removed = new int[1];
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setYRot(0);
            player.setXRot(0);
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            fillBlocks(player, base.offset(-6, 0, 3), base.offset(6, 12, 8), Blocks.AIR.defaultBlockState());
            fillBlocks(player, base.offset(-5, 0, 4), base.offset(5, 10, 6), Blocks.STONE.defaultBlockState());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, tool);
            int before = solidCount(player, base.offset(-5, 0, 4), base.offset(5, 10, 6));
            player.gameMode.destroyBlock(base.offset(0, 5, 4));
            removed[0] = before - solidCount(player, base.offset(-5, 0, 4), base.offset(5, 10, 6));
        });
        Thread.sleep(400);
        return removed[0];
    }

    /**
     * One pass over everything added since 2026.12.1 (new materials and paper, Hollow Lattice, Blasting Charge radius, the Trinity Tool and
     * the five-slot Assembly Table). Every checkable line starts with VERIFY and ends in PASS or FAIL; screenshots are bt_verify_*.png.
     */
    private static void verifyTour(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        log("VERIFY registry: " + reg.allMaterials().size() + " materials, " + reg.allAugments().size() + " augments "
                + verdict(reg.allMaterials().size() == 28 && reg.allAugments().size() == 22));

        // 1. The eight new metals (with a paper binding) and the Trinity Tool in the hotbar
        String[] metals = {"lead", "nickel", "zinc", "aluminum", "invar", "constantan", "cobalt", "osmium"};
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            int slot = 0;
            player.getInventory().setItem(slot++, gear.get("trinity_tool"));
            for (String m : metals) {
                ItemStack st = gear(List.of(p("pickaxe_head", m), p("tool_handle", "wood"), p("binding_collar", "paper")));
                player.getInventory().setItem(slot++, st);
                var g = TinkerStacks.readGear(st).orElseThrow();
                log("VERIFY material " + m + " pickaxe with a paper binding: durability " + g.stats().maxDurability() + ", mining speed "
                        + g.stats().miningSpeed() + ", tier " + g.stats().miningLevel() + " " + verdict(g.stats().maxDurability() > 0));
            }
        });
        Thread.sleep(1500);
        shot("verify_hotbar");

        // 2. The five-slot ring with all five parts, and the Trinity Tool in the output slot
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                part("pickaxe_head", "steel"), part("axe_blade", "copper"), part("shovel_head", "gold"), part("tool_handle", "wood"), part("binding_collar", "paper") },
                "verify_ring", false);
        onClient(() -> {
            var out = mc.player.containerMenu.slots.get(5).getItem();
            log("VERIFY ring: output slot holds " + out.getItem() + " " + verdict(out.getItem() == ModContent.item("trinity_tool")));
        });
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);

        // 3. Hollow Lattice through the real table: socket mode, then the permanence check
        ItemStack tool = gear(List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood")));
        var plain = TinkerStacks.readGear(tool).orElseThrow();
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                tool, new ItemStack(ModContent.item("augment_hollow_lattice")), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY }, "verify_socket_before", false);
        clickSocketTab();
        onClient(() -> {
            var out = mc.player.containerMenu.slots.get(5).getItem();
            var g = TinkerStacks.readGear(out).orElse(null);
            if (g == null) {
                log("VERIFY hollow lattice socket: no output FAIL");
                return;
            }
            int level = g.augments().getOrDefault("barelytinkered:hollow_lattice", 0);
            log("VERIFY hollow lattice socket: rolled level " + level + ", durability " + plain.stats().maxDurability() + " -> " + g.stats().maxDurability()
                    + ", slots " + g.usedUpgradeSlots(TinkerDataRegistry.instance()) + " used of " + g.totalUpgradeSlots() + " (plain tool " + plain.totalUpgradeSlots() + ") "
                    + verdict(level >= 1 && level <= 4 && g.totalUpgradeSlots() == plain.totalUpgradeSlots() + 2 && g.stats().maxDurability() < plain.stats().maxDurability()));
        });
        shot("verify_socket_hollow");
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        ItemStack locked = withAugments(tool, java.util.Map.of("barelytinkered:hollow_lattice", 3));
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                locked, ItemStack.EMPTY, new ItemStack(ModContent.item("extraction_catalyst")), ItemStack.EMPTY, ItemStack.EMPTY }, "verify_extract_before", false);
        clickSocketTab();
        onClient(() -> {
            var out = mc.player.containerMenu.slots.get(5).getItem();
            log("VERIFY hollow lattice cannot be extracted (catalyst in the table): output empty " + verdict(out.isEmpty()));
        });
        shot("verify_extract_blocked");
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        int[] seen = new int[6];
        for (int i = 0; i < 400; i++) {
            var r = StationServices.trySocketAugment(plain, "barelytinkered:hollow_lattice", reg);
            if (r.isPresent()) {
                int lv = r.get().augments().getOrDefault("barelytinkered:hollow_lattice", 0);
                seen[Math.max(0, Math.min(5, lv))]++;
            }
        }
        log("VERIFY hollow lattice roll over 400 sockets: level1 " + seen[1] + ", level2 " + seen[2] + ", level3 " + seen[3] + ", level4 " + seen[4]
                + " (outside 1 to 4: " + (seen[0] + seen[5]) + ") " + verdict(seen[1] > 0 && seen[2] > 0 && seen[3] > 0 && seen[4] > 0 && seen[0] + seen[5] == 0));

        // 4. Blasting Charge radius: each level adds one block on every side of the tool's own area
        int[][] cases = {{1, 9}, {2, 25}, {3, 49}};
        for (int[] c : cases) {
            int removed = wallBreak(server, withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:blasting_charge", c[0])));
            log("VERIFY blasting charge " + c[0] + " on a pickaxe removed " + removed + " blocks (expected " + c[1] + ") " + verdict(removed == c[1]));
        }
        int[][] hammerCases = {{1, 25}, {2, 49}};
        for (int[] c : hammerCases) {
            int removed = wallBreak(server, withAugments(gear.get("hammer"), java.util.Map.of("barelytinkered:blasting_charge", c[0])));
            log("VERIFY blasting charge " + c[0] + " on a hammer removed " + removed + " blocks (expected " + c[1] + ") " + verdict(removed == c[1]));
        }

        // 5. Trinity Tool: mining rules, then strip, path, scrape and campfire through the real use handler
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setYRot(0);
            player.setXRot(30);
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            fillBlocks(player, base.offset(-6, -1, 2), base.offset(6, 8, 10), Blocks.AIR.defaultBlockState());
            ItemStack tri = gear.get("trinity_tool");
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, tri);
            var level = player.level();
            for (var state : List.of(Blocks.STONE.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.DIRT.defaultBlockState())) {
                log("VERIFY trinity mines " + state.getBlock() + ": speed " + tri.getDestroySpeed(state) + ", drops " + tri.isCorrectToolForDrops(state) + " "
                        + verdict(tri.getDestroySpeed(state) > 1.0F && tri.isCorrectToolForDrops(state)));
            }
            BlockPos logPos = base.offset(-2, 0, 4);
            BlockPos grassPos = base.offset(0, -1, 4);
            BlockPos copperPos = base.offset(2, 0, 4);
            BlockPos campPos = base.offset(0, 0, 6);
            level.setBlock(logPos, Blocks.OAK_LOG.defaultBlockState(), 3);
            level.setBlock(grassPos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
            level.setBlock(copperPos, blockByPath("oxidized_copper").defaultBlockState(), 3);
            level.setBlock(campPos, Blocks.CAMPFIRE.defaultBlockState(), 3);
            for (BlockPos q : List.of(logPos, grassPos, copperPos, campPos)) {
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(q).add(0, 0.5, 0), net.minecraft.core.Direction.UP, q, false);
                player.gameMode.useItemOn(player, level, tri, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
            }
            log("VERIFY trinity strips a log: " + level.getBlockState(logPos).getBlock() + " " + verdict(level.getBlockState(logPos).getBlock() == Blocks.STRIPPED_OAK_LOG));
            log("VERIFY trinity makes a path: " + level.getBlockState(grassPos).getBlock() + " " + verdict(level.getBlockState(grassPos).getBlock() == Blocks.DIRT_PATH));
            log("VERIFY trinity scrapes copper: " + level.getBlockState(copperPos).getBlock() + " " + verdict(level.getBlockState(copperPos).getBlock() != blockByPath("oxidized_copper")));
            log("VERIFY trinity puts out a campfire: lit=" + level.getBlockState(campPos).getValue(net.minecraft.world.level.block.CampfireBlock.LIT)
                    + " " + verdict(!level.getBlockState(campPos).getValue(net.minecraft.world.level.block.CampfireBlock.LIT)));
            log("VERIFY trinity durability used by four uses: " + TinkerStacks.readGear(tri).map(g -> g.damage()).orElse(-1)
                    + " " + verdict(TinkerStacks.readGear(tri).map(g -> g.damage()).orElse(-1) == 4));
        });
        Thread.sleep(1500);
        shot("verify_trinity_world");
        // 6. Haste Core: one slot at every level and +25%, +50%, +100% mining speed on the real item stack
        var hasteGear = StationServices.tryAssemble(List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood")), reg).orElseThrow().gear();
        float hasteBase = TinkerStacks.createGearStack(hasteGear, 1).getDestroySpeed(Blocks.STONE.defaultBlockState());
        double[] hasteWant = {1.25, 1.5, 2.0};
        for (int lv = 0; lv < 3; lv++) {
            hasteGear = StationServices.trySocketAugment(hasteGear, "barelytinkered:haste_core", reg).orElseThrow();
            float speed = TinkerStacks.createGearStack(hasteGear, 1).getDestroySpeed(Blocks.STONE.defaultBlockState());
            log("VERIFY haste core level " + (lv + 1) + ": stone mining speed " + hasteBase + " -> " + speed + ", slots used " + hasteGear.usedUpgradeSlots(reg)
                    + " " + verdict(Math.abs(speed / hasteBase - hasteWant[lv]) < 0.05 && hasteGear.usedUpgradeSlots(reg) == 1));
        }
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                tool, new ItemStack(ModContent.item("augment_haste_core")), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY }, "verify_haste_before", false);
        clickSocketTab();
        onClient(() -> {
            var out = mc.player.containerMenu.slots.get(5).getItem();
            var g = TinkerStacks.readGear(out).orElse(null);
            log("VERIFY haste core in the table: " + (g == null ? "no output" : "level " + g.augments().getOrDefault("barelytinkered:haste_core", 0)
                    + ", slots " + g.usedUpgradeSlots(TinkerDataRegistry.instance()) + " used of " + g.totalUpgradeSlots()) + " " + verdict(g != null));
        });
        shot("verify_haste_socket");
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        // 7. Eternal Core: +25% durability per level, one slot, unbreakable at level 5 (our own damage path and vanilla's component)
        var eternalBase = StationServices.tryAssemble(List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood")), reg).orElseThrow().gear();
        int baseDurability = eternalBase.stats().maxDurability();
        var eternalGear = eternalBase;
        var eternalFour = eternalBase;
        for (int lv = 1; lv <= 5; lv++) {
            eternalGear = StationServices.trySocketAugment(eternalGear, "barelytinkered:eternal_core", reg).orElseThrow();
            if (lv == 4) {
                eternalFour = eternalGear;
            }
            double want = lv == 5 ? 2.0 : 1.0 + 0.25 * lv;
            log("VERIFY eternal core level " + lv + ": durability " + baseDurability + " -> " + eternalGear.stats().maxDurability() + ", slots used "
                    + eternalGear.usedUpgradeSlots(reg) + ", unbreakable " + eternalGear.unbreakable(reg)
                    + " " + verdict(Math.abs(eternalGear.stats().maxDurability() / (double) baseDurability - want) < 0.03
                    && eternalGear.usedUpgradeSlots(reg) == 1 && eternalGear.unbreakable(reg) == (lv == 5)));
        }
        final var stackFour = TinkerStacks.createGearStack(eternalFour, 1);
        final var stackFive = TinkerStacks.createGearStack(eternalGear, 1);
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            com.itmecasey.barelytinkered.hook.TinkerHooks.damageGear(stackFour, 50, player);
            com.itmecasey.barelytinkered.hook.TinkerHooks.damageGear(stackFive, 50, player);
            int d4 = TinkerStacks.readGear(stackFour).map(g -> g.damage()).orElse(-1);
            int d5 = TinkerStacks.readGear(stackFive).map(g -> g.damage()).orElse(-1);
            boolean flag4 = stackFour.has(net.minecraft.core.component.DataComponents.UNBREAKABLE);
            boolean flag5 = stackFive.has(net.minecraft.core.component.DataComponents.UNBREAKABLE);
            log("VERIFY eternal core damage test (50 damage dealt): level 4 took " + d4 + ", level 5 took " + d5 + ", vanilla unbreakable flag " + flag4 + " / " + flag5
                    + " " + verdict(d4 == 50 && d5 == 0 && !flag4 && flag5));
        });
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                tool, new ItemStack(ModContent.item("augment_eternal_core")), ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY }, "verify_eternal_before", false);
        clickSocketTab();
        shot("verify_eternal_socket");
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        // 8. Enchantment config, read from the real config file (the run script wrote vanilla off, allow list [zenith, enchancement]), and the sweep
        if ("1".equals(System.getenv("BT_CONFIG_TEST"))) {
            log("VERIFY config file: minecraft " + com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("minecraft") + ", zenith "
                    + com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("zenith") + ", enchancement " + com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("enchancement")
                    + ", apotheosis " + com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("apotheosis") + " "
                    + verdict(!com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("minecraft") && com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("zenith")
                    && com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("enchancement") && !com.itmecasey.barelytinkered.core.EnchantmentPolicy.allowed("apotheosis")));
            final ItemStack enchantedGear = TinkerStacks.createGearStack(plain, 1);
            final ItemStack enchantedVanilla = new ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
            onServer(server, player -> {
                var holder = player.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT)
                        .getOrThrow(net.minecraft.world.item.enchantment.Enchantments.EFFICIENCY);
                net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(enchantedGear, m -> m.set(holder, 3));
                net.minecraft.world.item.enchantment.EnchantmentHelper.updateEnchantments(enchantedVanilla, m -> m.set(holder, 3));
                log("VERIFY config: both pickaxes enchanted before the sweep: " + enchantedGear.isEnchanted() + " / " + enchantedVanilla.isEnchanted());
                player.getInventory().setItem(0, enchantedGear);
                player.getInventory().setItem(1, enchantedVanilla);
            });
            Thread.sleep(1500);
            log("VERIFY config sweep: Barely Tinkered pickaxe enchanted " + enchantedGear.isEnchanted() + ", plain vanilla pickaxe enchanted " + enchantedVanilla.isEnchanted()
                    + " " + verdict(!enchantedGear.isEnchanted() && enchantedVanilla.isEnchanted()));
        }
        // 9. Smeltry: no list, no click. Without fuel nothing happens; with fuel it cooks bronze by itself over its duration and the output slot fills
        final net.minecraft.core.BlockPos[] smeltryPos = new net.minecraft.core.BlockPos[1];
        station(server, 3, ModContent.SMELTRY, new ItemStack[] {
                new ItemStack(net.minecraft.world.item.Items.COPPER_INGOT, 3), new ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 1),
                ItemStack.EMPTY, ItemStack.EMPTY }, "verify_smeltry_nofuel", false);
        Thread.sleep(1500);
        onClient(() -> {
            var menu = (com.itmecasey.barelytinkered.menu.SmeltryMenu) mc.player.containerMenu;
            var out = menu.slots.get(3).getItem();
            log("VERIFY smeltry without fuel: progress " + menu.progress() + ", output empty " + out.isEmpty() + " " + verdict(menu.progress() == 0 && out.isEmpty()));
        });
        onServer(server, player -> {
            smeltryPos[0] = player.blockPosition().offset(3, 0, 0);
            ((net.minecraft.world.Container) player.level().getBlockEntity(smeltryPos[0])).setItem(2, new ItemStack(net.minecraft.world.item.Items.COAL, 1));
        });
        Thread.sleep(2500);
        onClient(() -> {
            var menu = (com.itmecasey.barelytinkered.menu.SmeltryMenu) mc.player.containerMenu;
            log("VERIFY smeltry cooking: progress " + menu.progress() + " of " + menu.total() + " " + verdict(menu.progress() > 0 && menu.total() == 160 && menu.progress() < menu.total()));
        });
        shot("verify_smeltry");
        Thread.sleep(8000);
        onClient(() -> {
            var menu = (com.itmecasey.barelytinkered.menu.SmeltryMenu) mc.player.containerMenu;
            var out = menu.slots.get(3).getItem();
            log("VERIFY smeltry finished: output " + out.getCount() + " x " + out.getItem() + ", ingots and fuel used up "
                    + (menu.slots.get(0).getItem().isEmpty() && menu.slots.get(1).getItem().isEmpty() && menu.slots.get(2).getItem().isEmpty()) + " "
                    + verdict(out.getItem() == ModContent.item("bronze_ingot") && out.getCount() == 4 && menu.slots.get(0).getItem().isEmpty()
                    && menu.slots.get(1).getItem().isEmpty() && menu.slots.get(2).getItem().isEmpty()));
        });
        shot("verify_smeltry_done");
        clientShiftClick(3);
        Thread.sleep(600);
        onClient(() -> {
            var menu = mc.player.containerMenu;
            int bronze = 0;
            for (var slot : menu.slots) {
                if (slot.container == mc.player.getInventory() && slot.getItem().getItem() == ModContent.item("bronze_ingot")) {
                    bronze += slot.getItem().getCount();
                }
            }
            log("VERIFY smeltry take: output slot empty " + menu.slots.get(3).getItem().isEmpty() + ", bronze in the inventory " + bronze + " " + verdict(menu.slots.get(3).getItem().isEmpty() && bronze == 4));
        });
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        station(server, 3, ModContent.FORGING_ANVIL, new ItemStack[] { ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY }, "verify_anvil_no_alloys", false);
        onClient(() -> {
            var menu = (com.itmecasey.barelytinkered.menu.ForgingAnvilMenu) mc.player.containerMenu;
            int parts = reg.partsForStation(com.itmecasey.barelytinkered.core.StationType.FORGING_ANVIL).size();
            log("VERIFY forging anvil lists " + menu.totalOptions() + " options, all of them parts (" + parts + ") " + verdict(menu.totalOptions() == parts && parts > 0));
        });
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(600);
        armorAttrsCheck(server);
        bookTour();
        log("VERIFY done");
    }

    /** Verifies Option A canonical IDs and automatic zero-loss migration of legacy gear and parts. */
    private static void migrationTour(MinecraftServer server) throws Exception {
        // 1. Canonical IDs
        ItemStack pick = gear(List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood")));
        ItemStack partStack = TinkerStacks.createPartStack("barelytinkered:pickaxe_head", "barelytinkered:damascus_steel");
        String pickId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(pick.getItem()).toString();
        String partId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(partStack.getItem()).toString();
        String partMat = partStack.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.MATERIAL);
        log("VERIFY migration canonical ids: pick=" + pickId + " part=" + partId + " mat=" + partMat + " "
                + verdict(pickId.equals("barelytinkered:pickaxe") && partId.equals("barelytinkered:pickaxe_head") && "barelytinkered:damascus_steel".equals(partMat)));

        boolean hasForgeShims = !ModContent.legacyGearShims().isEmpty();
        BlockPos[] chestPos = new BlockPos[1];
        onServer(server, player -> {
            player.removeAllEffects();
            player.getInventory().clearContent();
            for (var eq : new net.minecraft.world.entity.EquipmentSlot[] {
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
                    net.minecraft.world.entity.EquipmentSlot.OFFHAND }) {
                player.setItemSlot(eq, ItemStack.EMPTY);
            }

            if (!hasForgeShims) {
                boolean aliasOk = true;
                for (var gt : com.itmecasey.barelytinkered.core.GearType.values()) {
                    var resolved = net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ModContent.id(gt.legacyItemId()));
                    if (resolved != ModContent.item(gt.itemId())) {
                        aliasOk = false;
                        log("VERIFY alias mismatch: " + gt.legacyItemId() + " -> " + resolved);
                    }
                }
                log("VERIFY migration neoforge aliases: " + verdict(aliasOk));
            }

            // Legacy armor stack (Forge shim if available, otherwise canonical item with legacy gear_data + legacy armor modifiers)
            ItemStack chestTemplate = gear(List.of(p("chest_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
            var cData = chestTemplate.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA);
            ItemStack legacyChest = hasForgeShims
                    ? new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ModContent.id("modular_chestplate")))
                    : chestTemplate.copy();
            legacyChest.set(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA,
                    new com.itmecasey.barelytinkered.data.TinkerDataComponents.GearComponentData("modular_chestplate", cData.parts(), cData.augments(), cData.bonusSlots(), false));
            legacyChest.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old Chestplate"));
            legacyChest.set(net.minecraft.core.component.DataComponents.DAMAGE, 7);
            var cs = TinkerStacks.readGear(legacyChest).orElseThrow().stats();
            var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
            var grp = net.minecraft.world.entity.EquipmentSlotGroup.bySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
                    new net.minecraft.world.entity.ai.attributes.AttributeModifier(ModContent.id("modular_armor"), cs.armor(),
                            net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), grp);
            legacyChest.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, legacyChest);

            // Legacy modular_part in inventory slot 0
            ItemStack legacyGenericPart = new ItemStack(ModContent.item("modular_part"), 2);
            legacyGenericPart.set(com.itmecasey.barelytinkered.data.TinkerDataComponents.PART_DATA,
                    new com.itmecasey.barelytinkered.data.TinkerDataComponents.PartEntry("barelytinkered:sword_blade", "barelytinkered:damascus_steel"));
            player.getInventory().setItem(0, legacyGenericPart);

            // Shorthand /give-style part in inventory slot 1 (no CMD tint)
            ItemStack givePart = new ItemStack(ModContent.item("pickaxe_head"));
            givePart.set(com.itmecasey.barelytinkered.data.TinkerDataComponents.MATERIAL, "damascus_steel");
            givePart.remove(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            player.getInventory().setItem(1, givePart);

            // Real /give shorthand gear command (no gear_type, unprefixed ids, no derived components)
            player.getInventory().setItem(2, ItemStack.EMPTY);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                    "give " + player.getScoreboardName()
                            + " barelytinkered:pickaxe[barelytinkered:gear_data={parts:[{part_id:\"pickaxe_head\",material_id:\"damascus_steel\"},{part_id:\"tool_handle\",material_id:\"wood\"},{part_id:\"binding_collar\",material_id:\"leather\"}],augments:{thermal_core:1}}]");

            // Chest containing legacy parts/<mat>/<part> and (on Forge) legacy modular_sword shim
            chestPos[0] = player.blockPosition().offset(2, 0, 0);
            player.level().setBlock(chestPos[0], Blocks.CHEST.defaultBlockState(), 3);
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) player.level().getBlockEntity(chestPos[0]);
            var legacyVariantItem = ModContent.partVariant(new PartInstance("barelytinkered:sword_blade", "barelytinkered:damascus_steel"));
            chest.setItem(0, new ItemStack(legacyVariantItem));
            ItemStack swordTemplate = withAugments(gear(List.of(p("sword_blade", "damascus_steel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood"))),
                    java.util.Map.of("barelytinkered:thermal_core", 1));
            var sData = swordTemplate.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA);
            ItemStack legacySword = hasForgeShims
                    ? new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(ModContent.id("modular_sword")))
                    : swordTemplate.copy();
            legacySword.set(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA,
                    new com.itmecasey.barelytinkered.data.TinkerDataComponents.GearComponentData("modular_sword", sData.parts(), sData.augments(), sData.bonusSlots(), false));
            legacySword.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal("Old Sword"));
            legacySword.set(net.minecraft.core.component.DataComponents.DAMAGE, 5);
            chest.setItem(1, legacySword);
            chest.setChanged();
        });
        Thread.sleep(1500);
        onServer(server, player -> {
            // Check worn armor migration
            ItemStack worn = player.getItemBySlot(net.minecraft.world.entity.EquipmentSlot.CHEST);
            var wData = worn.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA);
            String wId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(worn.getItem()).toString();
            String wName = worn.getHoverName().getString();
            int wDmg = worn.getOrDefault(net.minecraft.core.component.DataComponents.DAMAGE, 0);
            var wMods = worn.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
            boolean wNoLegacyAttr = wMods != null && wMods.modifiers().stream().noneMatch(e -> e.modifier().id().getPath().equals("modular_armor"));
            log("VERIFY migration worn chestplate: id=" + wId + " gearType=" + (wData == null ? "null" : wData.gearType())
                    + " name=" + wName + " dmg=" + wDmg + " noLegacyAttr=" + wNoLegacyAttr + " "
                    + verdict(wId.equals("barelytinkered:chestplate") && wData != null && wData.gearType().equals("chestplate")
                    && wName.equals("Old Chestplate") && wDmg == 7 && wNoLegacyAttr));

            // Check inventory legacy modular_part migration
            ItemStack invPart = player.getInventory().getItem(0);
            String ipId = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(invPart.getItem()).toString();
            String ipMat = invPart.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.MATERIAL);
            log("VERIFY migration inv modular_part: id=" + ipId + " count=" + invPart.getCount() + " mat=" + ipMat + " "
                    + verdict(ipId.equals("barelytinkered:sword_blade") && invPart.getCount() == 2 && "barelytinkered:damascus_steel".equals(ipMat)));

            // Check shorthand /give part normalization + tint sync
            ItemStack giveOut = player.getInventory().getItem(1);
            String gMat = giveOut.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.MATERIAL);
            var gCmd = giveOut.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            int wantTint = TinkerStacks.tintColor("barelytinkered:damascus_steel");
            boolean tintOk = gCmd != null && !gCmd.colors().isEmpty() && gCmd.colors().get(0) == wantTint;
            log("VERIFY migration shorthand material: mat=" + gMat + " tintOk=" + tintOk + " "
                    + verdict("barelytinkered:damascus_steel".equals(gMat) && tintOk));

            // Check shorthand /give gear normalization + derived component hydration
            ItemStack givenPick = player.getInventory().getItem(2);
            if (!givenPick.is(ModContent.item("pickaxe"))) {
                for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                    ItemStack st = player.getInventory().getItem(i);
                    if (st.is(ModContent.item("pickaxe"))) {
                        givenPick = st;
                        break;
                    }
                }
            }
            var gpData = givenPick.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA);
            var gpCmd = givenPick.get(net.minecraft.core.component.DataComponents.CUSTOM_MODEL_DATA);
            boolean gpCmdOk = gpCmd != null && gpCmd.colors().size() >= 4 && gpCmd.colors().get(3) == wantTint;
            boolean gpToolOk = givenPick.get(net.minecraft.core.component.DataComponents.TOOL) != null;
            var gpAttrs = givenPick.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
            boolean gpAttrsOk = gpAttrs != null && !gpAttrs.modifiers().isEmpty();
            int gpMaxDmg = givenPick.getMaxDamage();
            boolean gpOk = gpData != null
                    && "pickaxe".equals(gpData.gearType())
                    && gpData.parts().size() == 3
                    && "barelytinkered:pickaxe_head".equals(gpData.parts().get(0).partId())
                    && "barelytinkered:damascus_steel".equals(gpData.parts().get(0).materialId())
                    && Integer.valueOf(1).equals(gpData.augments().get("barelytinkered:thermal_core"))
                    && gpCmdOk && gpToolOk && gpAttrsOk && gpMaxDmg > 250;
            log("VERIFY migration shorthand give gear: type=" + (gpData == null ? "null" : gpData.gearType())
                    + " parts=" + (gpData == null ? 0 : gpData.parts().size())
                    + " thermal=" + (gpData == null ? 0 : gpData.augments().getOrDefault("barelytinkered:thermal_core", 0))
                    + " cmdTint=" + gpCmdOk + " tool=" + gpToolOk + " attrs=" + gpAttrsOk + " maxDmg=" + gpMaxDmg + " "
                    + verdict(gpOk));

            // Open chest to trigger PlayerContainerEvent.Open migration
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity) player.level().getBlockEntity(chestPos[0]);
            player.openMenu(chest);
            ItemStack cp0 = chest.getItem(0);
            ItemStack cp1 = chest.getItem(1);
            String cp0Id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(cp0.getItem()).toString();
            String cp0Mat = cp0.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.MATERIAL);
            String cp1Id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(cp1.getItem()).toString();
            var cp1Data = cp1.get(com.itmecasey.barelytinkered.data.TinkerDataComponents.GEAR_DATA);
            String cp1Name = cp1.getHoverName().getString();
            int cp1Dmg = cp1.getOrDefault(net.minecraft.core.component.DataComponents.DAMAGE, 0);
            log("VERIFY migration chest part: id=" + cp0Id + " mat=" + cp0Mat + " "
                    + verdict(cp0Id.equals("barelytinkered:sword_blade") && "barelytinkered:damascus_steel".equals(cp0Mat)));
            log("VERIFY migration chest sword: id=" + cp1Id + " gearType=" + (cp1Data == null ? "null" : cp1Data.gearType())
                    + " name=" + cp1Name + " dmg=" + cp1Dmg + " thermal=" + (cp1Data == null ? 0 : cp1Data.augments().getOrDefault("barelytinkered:thermal_core", 0)) + " "
                    + verdict(cp1Id.equals("barelytinkered:sword") && cp1Data != null && cp1Data.gearType().equals("sword")
                    && cp1Name.equals("Old Sword") && cp1Dmg == 5 && cp1Data.augments().getOrDefault("barelytinkered:thermal_core", 0) == 1));
        });
    }

    /** Equips a full modular armor set, removes one piece, and tests legacy modifier migration against real server attributes. */
    private static void armorAttrsCheck(MinecraftServer server) throws Exception {
        ItemStack helm = gear(List.of(p("helmet_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
        ItemStack chest = gear(List.of(p("chest_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
        ItemStack legs = gear(List.of(p("leggings_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
        ItemStack boots = gear(List.of(p("boots_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
        var hs = TinkerStacks.readGear(helm).orElseThrow().stats();
        var cs = TinkerStacks.readGear(chest).orElseThrow().stats();
        var ls = TinkerStacks.readGear(legs).orElseThrow().stats();
        var bs = TinkerStacks.readGear(boots).orElseThrow().stats();
        double expArmor4 = hs.armor() + cs.armor() + ls.armor() + bs.armor();
        double expTough4 = hs.toughness() + cs.toughness() + ls.toughness() + bs.toughness();
        double expKb4 = hs.knockbackResistance() + cs.knockbackResistance() + ls.knockbackResistance() + bs.knockbackResistance();
        double expSpeed4 = hs.movementSpeed() + cs.movementSpeed() + ls.movementSpeed() + bs.movementSpeed();
        double expArmor3 = cs.armor() + ls.armor() + bs.armor();
        double expTough3 = cs.toughness() + ls.toughness() + bs.toughness();
        double expKb3 = cs.knockbackResistance() + ls.knockbackResistance() + bs.knockbackResistance();
        double expSpeed3 = cs.movementSpeed() + ls.movementSpeed() + bs.movementSpeed();

        double[] baseSpeed = new double[1];
        onServer(server, player -> {
            player.removeAllEffects();
            for (var eq : new net.minecraft.world.entity.EquipmentSlot[] {
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) {
                player.setItemSlot(eq, ItemStack.EMPTY);
            }
            baseSpeed[0] = player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, helm.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, chest.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, legs.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, boots.copy());
        });
        Thread.sleep(1000);
        onServer(server, player -> {
            double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double tough = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
            double kb = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            double expSpd = baseSpeed[0] * (1.0 + expSpeed4);
            boolean ok = Math.abs(armor - expArmor4) < 0.05 && Math.abs(tough - expTough4) < 0.05
                    && Math.abs(kb - expKb4) < 0.01 && Math.abs(speed - expSpd) < 0.001;
            log("VERIFY armor full set: armor=" + armor + "/" + expArmor4 + " tough=" + tough + "/" + expTough4
                    + " kb=" + kb + "/" + expKb4 + " speed=" + speed + "/" + expSpd + " " + verdict(ok));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, ItemStack.EMPTY);
        });
        Thread.sleep(1000);
        onServer(server, player -> {
            double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double tough = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
            double kb = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            double expSpd = baseSpeed[0] * (1.0 + expSpeed3);
            boolean ok = Math.abs(armor - expArmor3) < 0.05 && Math.abs(tough - expTough3) < 0.05
                    && Math.abs(kb - expKb3) < 0.01 && Math.abs(speed - expSpd) < 0.001;
            log("VERIFY armor 3 pieces: armor=" + armor + "/" + expArmor3 + " tough=" + tough + "/" + expTough3
                    + " kb=" + kb + "/" + expKb3 + " speed=" + speed + "/" + expSpd + " " + verdict(ok));

            // Simulate pre-fix saved stacks carrying shared unsuffixed modifier IDs.
            ItemStack[] pieces = { helm.copy(), chest.copy(), legs.copy(), boots.copy() };
            net.minecraft.world.entity.EquipmentSlot[] slots = {
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET };
            com.itmecasey.barelytinkered.core.GearInstanceData.ComputedGearStats[] stats = { hs, cs, ls, bs };
            for (int i = 0; i < 4; i++) {
                var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
                var group = net.minecraft.world.entity.EquipmentSlotGroup.bySlot(slots[i]);
                builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_armor"),
                                stats[i].armor(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
                builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_toughness"),
                                stats[i].toughness(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
                builder.add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_kb"),
                                stats[i].knockbackResistance(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
                builder.add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                        new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_speed"),
                                stats[i].movementSpeed(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE), group);
                pieces[i].set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
                player.setItemSlot(slots[i], pieces[i]);
            }
        });
        Thread.sleep(1500);
        onServer(server, player -> {
            boolean noLegacy = true;
            for (var eq : new net.minecraft.world.entity.EquipmentSlot[] {
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) {
                var mods = player.getItemBySlot(eq).get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
                if (mods == null || mods.modifiers().isEmpty()) {
                    noLegacy = false;
                    break;
                }
                for (var e : mods.modifiers()) {
                    String path = e.modifier().id().getPath();
                    if (path.equals("modular_armor") || path.equals("modular_toughness") || path.equals("modular_kb") || path.equals("modular_speed")) {
                        noLegacy = false;
                    }
                }
            }
            double armor = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double tough = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
            double kb = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
            double speed = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
            double expSpd = baseSpeed[0] * (1.0 + expSpeed4);
            boolean ok = noLegacy && Math.abs(armor - expArmor4) < 0.05 && Math.abs(tough - expTough4) < 0.05
                    && Math.abs(kb - expKb4) < 0.01 && Math.abs(speed - expSpd) < 0.001;
            log("VERIFY armor legacy migration: noLegacy=" + noLegacy + " armor=" + armor + "/" + expArmor4
                    + " tough=" + tough + "/" + expTough4 + " kb=" + kb + "/" + expKb4 + " speed=" + speed + "/" + expSpd + " " + verdict(ok));
        });
        // Check 4: Weapon & tool in mainhand/offhand alongside full worn armor
        ItemStack sword = withAugments(gear(List.of(p("sword_blade", "damascus_steel"), p("sword_crossguard", "bronze"), p("tool_handle", "steel"))),
                java.util.Map.of("barelytinkered:telescopic_shaft", 2));
        ItemStack pick = gear(List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood")));
        var sws = TinkerStacks.readGear(sword).orElseThrow().stats();
        double[] toolBase = new double[4];
        onServer(server, player -> {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            toolBase[0] = player.getAttributeBaseValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
            toolBase[1] = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
            toolBase[2] = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, sword.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, pick.copy());
        });
        Thread.sleep(1000);
        final boolean[] mainOk = new boolean[1];
        onServer(server, player -> {
            double dmg = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            double aspd = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
            double bre = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
            double ere = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE);
            double arm = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double expDmg = Math.max(1.0, sws.attackDamage());
            double expAspd = toolBase[0] + sws.attackSpeed();
            double expBre = toolBase[1] + 2.0;
            double expEre = toolBase[2] + 1.5;
            mainOk[0] = Math.abs(dmg - expDmg) < 0.05 && Math.abs(aspd - expAspd) < 0.05
                    && Math.abs(bre - expBre) < 0.05 && Math.abs(ere - expEre) < 0.05 && Math.abs(arm - expArmor4) < 0.05;
            log("VERIFY weapon/tool mainhand+offhand: dmg=" + dmg + "/" + expDmg + " aspd=" + aspd + "/" + expAspd
                    + " reach=" + bre + "/" + expBre + " ereach=" + ere + "/" + expEre + " armor=" + arm + "/" + expArmor4 + " " + verdict(mainOk[0]));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        });
        Thread.sleep(1000);
        onServer(server, player -> {
            double dmg = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
            double aspd = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_SPEED);
            double bre = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.BLOCK_INTERACTION_RANGE);
            double ere = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ENTITY_INTERACTION_RANGE);
            double arm = player.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
            double expDmg = Math.max(1.0, sws.attackDamage());
            double expAspd = toolBase[0] + sws.attackSpeed();
            double expBre = toolBase[1] + 2.0;
            double expEre = toolBase[2] + 1.5;
            boolean ok = mainOk[0] && Math.abs(dmg - expDmg) < 0.05 && Math.abs(aspd - expAspd) < 0.05
                    && Math.abs(bre - expBre) < 0.05 && Math.abs(ere - expEre) < 0.05 && Math.abs(arm - expArmor4) < 0.05;
            log("VERIFY weapon/tool after offhand cleared: dmg=" + dmg + "/" + expDmg + " aspd=" + aspd + "/" + expAspd
                    + " reach=" + bre + "/" + expBre + " ereach=" + ere + "/" + expEre + " armor=" + arm + "/" + expArmor4 + " " + verdict(ok));
            for (var eq : new net.minecraft.world.entity.EquipmentSlot[] {
                    net.minecraft.world.entity.EquipmentSlot.MAINHAND, net.minecraft.world.entity.EquipmentSlot.OFFHAND,
                    net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
                    net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) {
                player.setItemSlot(eq, ItemStack.EMPTY);
            }
        });
    }

    /** Builds a live playable showcase on a lit platform with stations, armor stands, legacy test chests, and equipped gear. */
    private static void showcaseTour(MinecraftServer server) throws Exception {
        var allGear = assembleAll();
        onServer(server, player -> {
            var level = player.level();
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "weather clear");
            player.removeAllEffects();
            player.setGameMode(GameType.SURVIVAL);

            BlockPos origin = player.blockPosition();
            for (int dx = -10; dx <= 10; dx++) {
                for (int dz = -7; dz <= 5; dz++) {
                    boolean border = Math.abs(dx) == 10 || dz == -7 || dz == 5;
                    level.setBlock(origin.offset(dx, -1, dz),
                            (border ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE).defaultBlockState(), 3);
                    for (int dy = 0; dy <= 5; dy++) {
                        level.setBlock(origin.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            for (int[] c : new int[][] {{-10, -7}, {10, -7}, {-10, 5}, {10, 5}}) {
                level.setBlock(origin.offset(c[0], -1, c[1]), Blocks.GLOWSTONE.defaultBlockState(), 3);
            }

            // 5 stations along z = -5
            Block[] stations = {
                    ModContent.FORGING_ANVIL, ModContent.SMELTRY, ModContent.SEWING_MACHINE,
                    ModContent.PART_BENCH, ModContent.ASSEMBLY_TABLE
            };
            for (int i = 0; i < stations.length; i++) {
                level.setBlock(origin.offset(-4 + i * 2, 0, -5), stations[i].defaultBlockState(), 3);
            }

            // 4 armor stands along z = -2
            ItemStack damHelm = gear(List.of(p("helmet_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
            ItemStack damChest = gear(List.of(p("chest_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
            ItemStack damLegs = gear(List.of(p("leggings_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));
            ItemStack damBoots = gear(List.of(p("boots_core", "damascus_steel"), p("armor_plate", "damascus_steel"), p("armor_lining", "phantom_membrane")));

            spawnArmorStand(level, origin.offset(-3, 0, -2), "Damascus Steel (24.52 Armor)",
                    damHelm.copy(), damChest.copy(), damLegs.copy(), damBoots.copy());
            spawnArmorStand(level, origin.offset(-1, 0, -2), "Nethersteel Set",
                    gear(List.of(p("helmet_core", "nethersteel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane"))),
                    gear(List.of(p("chest_core", "nethersteel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane"))),
                    gear(List.of(p("leggings_core", "nethersteel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane"))),
                    gear(List.of(p("boots_core", "nethersteel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane"))));
            spawnArmorStand(level, origin.offset(1, 0, -2), "Steel + Leather Set",
                    gear(List.of(p("helmet_core", "steel"), p("armor_plate", "steel"), p("armor_lining", "leather"))),
                    gear(List.of(p("chest_core", "steel"), p("armor_plate", "steel"), p("armor_lining", "leather"))),
                    gear(List.of(p("leggings_core", "steel"), p("armor_plate", "steel"), p("armor_lining", "leather"))),
                    gear(List.of(p("boots_core", "steel"), p("armor_plate", "steel"), p("armor_lining", "leather"))));
            spawnArmorStand(level, origin.offset(3, 0, -2), "Augmented Flight Set",
                    withAugments(allGear.get("helmet"), java.util.Map.of("barelytinkered:aquatic_lung", 1, "barelytinkered:night_optics", 1)),
                    withAugments(allGear.get("chestplate"), java.util.Map.of("barelytinkered:flight_core", 1, "barelytinkered:nourishing_weave", 3, "barelytinkered:ember_ward", 1)),
                    withAugments(allGear.get("leggings"), java.util.Map.of("barelytinkered:swift_stride", 2, "barelytinkered:hunger_ward", 3)),
                    withAugments(allGear.get("boots"), java.util.Map.of("barelytinkered:spring_heel", 2)));

            // 3 labeled chests along z = +3
            fillShowcaseChest(level, origin.offset(-3, 0, 3), "Issue #1 Armor & Legacy Test", new ItemStack[] {
                    damHelm.copy(), damChest.copy(), damLegs.copy(), damBoots.copy(),
                    legacyArmorStack(damHelm, net.minecraft.world.entity.EquipmentSlot.HEAD, "Legacy Damascus Helmet"),
                    legacyArmorStack(damChest, net.minecraft.world.entity.EquipmentSlot.CHEST, "Legacy Damascus Chestplate"),
                    legacyArmorStack(damLegs, net.minecraft.world.entity.EquipmentSlot.LEGS, "Legacy Damascus Leggings"),
                    legacyArmorStack(damBoots, net.minecraft.world.entity.EquipmentSlot.FEET, "Legacy Damascus Boots"),
                    new ItemStack(Items.IRON_HELMET), new ItemStack(Items.IRON_CHESTPLATE),
                    new ItemStack(Items.IRON_LEGGINGS), new ItemStack(Items.IRON_BOOTS),
                    new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE),
                    new ItemStack(Items.DIAMOND_LEGGINGS), new ItemStack(Items.DIAMOND_BOOTS),
                    new ItemStack(Items.ZOMBIE_SPAWN_EGG, 16), new ItemStack(Items.HUSK_SPAWN_EGG, 16)
            });

            ItemStack arrowStack = allGear.get("arrow").copy();
            arrowStack.setCount(64);
            ItemStack boltStack = allGear.get("bolt").copy();
            boltStack.setCount(64);
            fillShowcaseChest(level, origin.offset(0, 0, 3), "Weapons & Tools", new ItemStack[] {
                    withAugments(allGear.get("sword"), java.util.Map.of("barelytinkered:telescopic_shaft", 2)),
                    allGear.get("trinity_tool").copy(),
                    withAugments(allGear.get("hammer"), java.util.Map.of("barelytinkered:blasting_charge", 2)),
                    withAugments(allGear.get("pickaxe"), java.util.Map.of("barelytinkered:vein_resonator", 2, "barelytinkered:haste_core", 2)),
                    allGear.get("bow").copy(), arrowStack,
                    allGear.get("crossbow").copy(), boltStack,
                    allGear.get("warhammer").copy(), allGear.get("scimitar").copy(),
                    allGear.get("cleaver").copy(), allGear.get("spear").copy(),
                    allGear.get("throwing_knife").copy(), allGear.get("javelin").copy()
            });

            fillShowcaseChest(level, origin.offset(3, 0, 3), "Stations, Materials & Augments", new ItemStack[] {
                    new ItemStack(ModContent.item("forging_hammer")),
                    new ItemStack(ModContent.item("thread_spool")),
                    new ItemStack(ModContent.item("beeswax_resin")),
                    new ItemStack(ModContent.item("extraction_catalyst")),
                    new ItemStack(ModContent.item("guide_book")),
                    new ItemStack(ModContent.item("damascus_steel_ingot"), 64),
                    new ItemStack(ModContent.item("nethersteel_ingot"), 64),
                    new ItemStack(ModContent.item("steel_ingot"), 64),
                    new ItemStack(ModContent.item("bronze_ingot"), 64),
                    new ItemStack(Items.IRON_INGOT, 64),
                    new ItemStack(Items.DIAMOND, 64),
                    new ItemStack(Items.PHANTOM_MEMBRANE, 64),
                    new ItemStack(Items.LEATHER, 64),
                    new ItemStack(Items.COAL, 64),
                    new ItemStack(ModContent.item("augment_flight_core")),
                    new ItemStack(ModContent.item("augment_haste_core")),
                    new ItemStack(ModContent.item("augment_eternal_core")),
                    new ItemStack(ModContent.item("augment_hollow_lattice")),
                    new ItemStack(ModContent.item("augment_blasting_charge")),
                    new ItemStack(ModContent.item("augment_telescopic_shaft"))
            });

            // Equip player in full Damascus Steel set + hotbar tools
            player.getInventory().clearContent();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, damHelm.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, damChest.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, damLegs.copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, damBoots.copy());
            player.getInventory().setItem(0, withAugments(allGear.get("sword"), java.util.Map.of("barelytinkered:telescopic_shaft", 2)));
            player.getInventory().setItem(1, withAugments(allGear.get("pickaxe"), java.util.Map.of("barelytinkered:haste_core", 2)));
            player.getInventory().setItem(2, allGear.get("trinity_tool").copy());
            player.getInventory().setItem(3, new ItemStack(ModContent.item("guide_book")));
            player.getInventory().setItem(4, new ItemStack(ModContent.item("forging_hammer")));
            player.getInventory().setItem(8, new ItemStack(Items.COOKED_BEEF, 64));

            player.teleportTo(origin.getX() + 0.5, origin.getY(), origin.getZ() + 0.5);
            player.setYRot(180.0F);
            player.setXRot(8.0F);

            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                    "tellraw @a [{\"text\":\"[Barely Tinkered Showcase] \",\"color\":\"gold\",\"bold\":true},"
                    + "{\"text\":\"Wearing full Damascus Steel + Phantom Membrane (24.52 armor, 17.36 toughness, 0.96 KB, +20% speed). Try /attribute @s minecraft:armor get or open the chests behind you (includes legacy pre-fix armor to test auto-migration)!\",\"color\":\"white\"}]");
        });
        log("SHOWCASE READY");
    }

    private static void spawnArmorStand(net.minecraft.server.level.ServerLevel level, BlockPos pos, String label,
            ItemStack head, ItemStack chest, ItemStack legs, ItemStack feet) {
        var stand = net.minecraft.world.entity.EntityTypes.ARMOR_STAND.spawn(level, pos, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        if (stand != null) {
            stand.setYRot(0.0F);
            stand.setNoGravity(true);
            stand.setCustomName(net.minecraft.network.chat.Component.literal(label));
            stand.setCustomNameVisible(true);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, head);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, chest);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, legs);
            stand.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, feet);
        }
    }

    private static void fillShowcaseChest(net.minecraft.server.level.ServerLevel level, BlockPos pos, String title, ItemStack[] items) {
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity chest) {
            chest.setComponents(net.minecraft.core.component.DataComponentMap.builder()
                    .set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(title))
                    .build());
            for (int i = 0; i < items.length && i < chest.getContainerSize(); i++) {
                chest.setItem(i, items[i]);
            }
            chest.setChanged();
        }
    }

    private static ItemStack legacyArmorStack(ItemStack base, net.minecraft.world.entity.EquipmentSlot slot, String label) {
        ItemStack out = base.copy();
        var s = TinkerStacks.readGear(out).orElseThrow().stats();
        var builder = net.minecraft.world.item.component.ItemAttributeModifiers.builder();
        var group = net.minecraft.world.entity.EquipmentSlotGroup.bySlot(slot);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_armor"),
                        s.armor(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_toughness"),
                        s.toughness(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_kb"),
                        s.knockbackResistance(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE), group);
        builder.add(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED,
                new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", "modular_speed"),
                        s.movementSpeed(), net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE), group);
        out.set(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
        out.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, net.minecraft.network.chat.Component.literal(label));
        return out;
    }

    /** Opens the guide book on the client and takes a screenshot of each chapter, plus one scrolled down. */
    private static void bookTour() throws Exception {
        onClient(() -> com.itmecasey.barelytinkered.client.screen.GuideBookScreen.open());
        Thread.sleep(1200);
        final String[] names = {"materials", "parts", "augments", "stations"};
        for (int i = 0; i < 4; i++) {
            final int tab = i;
            onClient(() -> {
                var screen = mc.gui.screen();
                int x = (screen.width - 320) / 2 + 8 + 37;
                int y = (screen.height - 200) / 2 + 22 + tab * 26 + 12;
                screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(0, 0)), false);
                if (tab == 0) {
                    log("VERIFY book: screen is " + screen.getClass().getSimpleName() + " " + verdict(screen.getClass().getSimpleName().equals("GuideBookScreen")));
                }
            });
            Thread.sleep(700);
            shot("verify_book_" + names[i]);
            if (i == 2) {
                onClient(() -> {
                    var screen = mc.gui.screen();
                    screen.mouseScrolled(screen.width / 2.0, screen.height / 2.0, 0.0, -12.0);
                });
                Thread.sleep(600);
                shot("verify_book_augments_scrolled");
            }
        }
        onClient(() -> mc.gui.setScreen(null));
        Thread.sleep(500);
    }

    private static PartInstance p(String part, String material) {
        return new PartInstance("barelytinkered:" + part, "barelytinkered:" + material);
    }

    /** One finished piece of every gear type, assembled through the same rules the Assembly Table uses; logs any that do not assemble. */
    private static java.util.Map<String, ItemStack> assembleAll() {
        java.util.Map<String, List<PartInstance>> recipes = new java.util.LinkedHashMap<>();
        recipes.put("pickaxe", List.of(p("pickaxe_head", "steel"), p("tool_handle", "wood"), p("binding_collar", "leather")));
        recipes.put("sword", List.of(p("sword_blade", "damascus_steel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood")));
        recipes.put("warhammer", List.of(p("warhammer_head", "steel"), p("long_shaft", "wood")));
        recipes.put("bow", List.of(p("bow_limb", "wood"), p("bow_limb", "wood"), p("bowstring", "string"), p("tool_handle", "wood")));
        recipes.put("crossbow", List.of(p("crossbow_stock", "wood"), p("crossbow_prod", "wood"), p("bowstring", "string")));
        recipes.put("throwing_knife", List.of(p("throwing_blade", "steel"), p("tool_handle", "wood")));
        recipes.put("javelin", List.of(p("javelin_head", "steel"), p("long_shaft", "wood")));
        recipes.put("axe", List.of(p("axe_blade", "steel"), p("tool_handle", "wood")));
        recipes.put("shovel", List.of(p("shovel_head", "bronze"), p("tool_handle", "wood")));
        recipes.put("hammer", List.of(p("heavy_plate", "steel"), p("tool_handle", "wood")));
        recipes.put("trinity_tool", List.of(p("pickaxe_head", "steel"), p("axe_blade", "copper"), p("shovel_head", "gold"), p("tool_handle", "wood")));
        recipes.put("scimitar", List.of(p("scimitar_blade", "steel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood")));
        recipes.put("cleaver", List.of(p("cleaver_blade", "steel"), p("long_shaft", "wood"), p("binding_collar", "leather")));
        recipes.put("spear", List.of(p("spear_tip", "steel"), p("long_shaft", "wood")));
        recipes.put("arrow", List.of(p("arrow_tip", "flint"), p("arrow_shaft", "wood"), p("armor_lining", "string")));
        recipes.put("bolt", List.of(p("bolt_tip", "steel"), p("bolt_shaft", "wood"), p("armor_lining", "string")));
        recipes.put("helmet", List.of(p("helmet_core", "steel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane")));
        recipes.put("chestplate", List.of(p("chest_core", "steel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane")));
        recipes.put("leggings", List.of(p("leggings_core", "steel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane")));
        recipes.put("boots", List.of(p("boots_core", "steel"), p("armor_plate", "nethersteel"), p("armor_lining", "phantom_membrane")));
        java.util.Map<String, ItemStack> out = new java.util.LinkedHashMap<>();
        for (var e : recipes.entrySet()) {
            var r = StationServices.tryAssemble(e.getValue(), TinkerDataRegistry.instance());
            if (r.isEmpty()) {
                log("ASSEMBLE FAIL " + e.getKey());
                continue;
            }
            String got = r.get().gear().gearType().itemId();
            log("ASSEMBLE " + e.getKey() + " -> " + got + (got.equals("modular_" + e.getKey()) ? "" : "  (EXPECTED modular_" + e.getKey() + ")"));
            out.put(e.getKey(), TinkerStacks.createGearStack(r.get().gear(), r.get().outputCount()));
        }
        return out;
    }

    private static void gearTour(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        String[] hotbar = { "pickaxe", "sword", "warhammer", "bow", "crossbow", "throwing_knife", "javelin", "axe", "shovel" };
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            int slot = 0;
            for (String k : hotbar) {
                if (gear.containsKey(k)) {
                    player.getInventory().setItem(slot, gear.get(k).copy());
                }
                slot++;
            }
            int inv = 9;
            for (var e : gear.entrySet()) {
                if (java.util.Arrays.asList(hotbar).contains(e.getKey())) {
                    continue;
                }
                player.getInventory().setItem(inv++, e.getValue().copy());
            }
        });
        Thread.sleep(1500);
        onClient(() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        Thread.sleep(1500);
        shot("gear_inventory");
        onClient(() -> mc.player.closeContainer());
        Thread.sleep(800);

        for (int slot = 0; slot < 5; slot++) {
            final int s = slot;
            onClient(() -> mc.player.getInventory().setSelectedSlot(s));
            Thread.sleep(1500);
            shot("gear_hand_" + hotbar[slot]);
        }

        onServer(server, player -> {
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, gear.get("helmet").copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, gear.get("chestplate").copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, gear.get("leggings").copy());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, gear.get("boots").copy());
        });
        onClient(() -> {
            mc.player.getInventory().setSelectedSlot(1);
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
        });
        Thread.sleep(2500);
        shot("gear_armor_front");
        onClient(() -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        Thread.sleep(1500);
        shot("gear_armor_back");
    }

    private static int solidCount(ServerPlayer player, BlockPos from, BlockPos to) {
        int n = 0;
        for (BlockPos q : BlockPos.betweenClosed(from, to)) {
            if (!player.level().getBlockState(q).isAir()) {
                n++;
            }
        }
        return n;
    }

    private static void fillBlocks(ServerPlayer player, BlockPos from, BlockPos to, net.minecraft.world.level.block.state.BlockState state) {
        for (BlockPos q : BlockPos.betweenClosed(from, to)) {
            player.level().setBlock(q, state, 3);
        }
    }

    /** Screenshots of the Trinity Tool next to the tools it replaces, and of the five-slot Assembly Table with all five parts and its output. */
    private static void trinityScreen(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            player.getInventory().setItem(0, gear.get("trinity_tool"));
            player.getInventory().setItem(1, gear.get("pickaxe"));
            player.getInventory().setItem(2, gear.get("axe"));
            player.getInventory().setItem(3, gear.get("shovel"));
            player.getInventory().setItem(4, gear.get("bow"));
            player.getInventory().setSelectedSlot(0);
        });
        Thread.sleep(1500);
        shot("trinity_hotbar");
        for (String key : new String[] {"pickaxe", "axe", "trinity_tool"}) {
            onServer(server, player -> player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, gear.get(key).copy()));
            Thread.sleep(1200);
            shot("trinity_hand_" + key);
        }
        station(server, 3, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                part("pickaxe_head", "steel"), part("axe_blade", "copper"), part("shovel_head", "gold"), part("tool_handle", "wood"), part("binding_collar", "leather") },
                "trinity_assembly", false);
        onClient(() -> {
            var menu = mc.player.containerMenu;
            log("TRINITYSCREEN output slot holds " + menu.slots.get(5).getItem().getItem() + " (slot count " + menu.slots.size() + ")");
        });
        onClient(() -> mc.player.closeContainer());
        log("TRINITYSCREEN done");
    }

    /** Server-side checks of the Trinity Tool: it mines with all three tools and strips, makes paths and scrapes like an axe and a shovel. */
    private static void trinityTest(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setYRot(0);
            player.setXRot(0);
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            fillBlocks(player, base.offset(-4, -1, 2), base.offset(4, 6, 8), Blocks.AIR.defaultBlockState());
            ItemStack tool = gear.get("trinity_tool");
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, tool);
            var level = player.level();
            // mining: correct tool and a faster speed than the bare hand on stone (pickaxe), log (axe) and dirt (shovel)
            for (var state : List.of(Blocks.STONE.defaultBlockState(), Blocks.OAK_LOG.defaultBlockState(), Blocks.DIRT.defaultBlockState())) {
                log("TRINITY mines " + state.getBlock() + ": speed " + tool.getDestroySpeed(state) + ", correct tool for drops " + tool.isCorrectToolForDrops(state));
            }
            // use on blocks: log strips, grass makes a path, oxidized copper scrapes, a lit campfire goes out
            BlockPos logPos = base.offset(-2, 0, 4);
            BlockPos grassPos = base.offset(0, -1, 4);
            BlockPos copperPos = base.offset(2, 0, 4);
            BlockPos campPos = base.offset(0, 0, 6);
            level.setBlock(logPos, Blocks.OAK_LOG.defaultBlockState(), 3);
            level.setBlock(grassPos, Blocks.GRASS_BLOCK.defaultBlockState(), 3);
            level.setBlock(copperPos, net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(net.minecraft.resources.Identifier.parse("minecraft:oxidized_copper")).defaultBlockState(), 3);
            level.setBlock(campPos, Blocks.CAMPFIRE.defaultBlockState(), 3);
            int before = tool.getDamageValue();
            for (BlockPos q : List.of(logPos, grassPos, copperPos, campPos)) {
                var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(q).add(0, 0.5, 0), net.minecraft.core.Direction.UP, q, false);
                var result = player.gameMode.useItemOn(player, level, tool, net.minecraft.world.InteractionHand.MAIN_HAND, hit);
                log("TRINITY use on " + level.getBlockState(q).getBlock() + " (was clicked): " + result);
            }
            log("TRINITY results: log=" + level.getBlockState(logPos).getBlock() + " grass=" + level.getBlockState(grassPos).getBlock()
                    + " copper=" + level.getBlockState(copperPos).getBlock() + " campfire lit=" + level.getBlockState(campPos).getValue(net.minecraft.world.level.block.CampfireBlock.LIT));
            log("TRINITY durability used by the four uses: " + (TinkerStacks.readGear(tool).map(g -> g.damage()).orElse(-1)));
        });
        Thread.sleep(500);
        log("TRINITY done");
        onClient(() -> mc.stop());
    }

    /** Server-side checks of the mining and combat augments; every line starts with AUG. */
    private static void augTest(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setYRot(0);
            player.setXRot(0);
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            // clear a stage: air above the ground in a 15 x 12 x 12 box ahead of the player, then place the test pieces
            fillBlocks(player, base.offset(-7, -1, 2), base.offset(7, 10, 13), Blocks.AIR.defaultBlockState());
            // 1. Blasting Charge: a 7 x 7 x 3 stone wall; break its middle with the blasting pickaxe
            fillBlocks(player, base.offset(-3, 0, 4), base.offset(3, 6, 6), Blocks.STONE.defaultBlockState());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:blasting_charge", 1)));
            int before = solidCount(player, base.offset(-3, 0, 4), base.offset(3, 6, 6));
            player.gameMode.destroyBlock(base.offset(0, 3, 4));
            int after = solidCount(player, base.offset(-3, 0, 4), base.offset(3, 6, 6));
            log("AUG blasting_charge 1: removed " + (before - after) + " stone blocks (3x3 area expects 9)");
        });
        Thread.sleep(500);
        onServer(server, player -> {
            // 2. Vein Resonator: a line of 8 iron ore, break the end
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            fillBlocks(player, base.offset(-3, 8, 8), base.offset(4, 8, 8), Blocks.IRON_ORE.defaultBlockState());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:vein_resonator", 1)));
            int before = solidCount(player, base.offset(-3, 8, 8), base.offset(4, 8, 8));
            player.gameMode.destroyBlock(base.offset(-3, 8, 8));
            int after = solidCount(player, base.offset(-3, 8, 8), base.offset(4, 8, 8));
            log("AUG vein_resonator 1: removed " + (before - after) + " of " + before + " ore blocks");
            // 3. Silken Mesh: stone drops itself
            for (var e : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40))) {
                e.discard();
            }
            BlockPos silk = base.offset(6, 0, 8);
            player.level().setBlock(silk, Blocks.STONE.defaultBlockState(), 3);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:silken_mesh", 1)));
            player.gameMode.destroyBlock(silk);
        });
        Thread.sleep(800);
        onServer(server, player -> {
            StringBuilder sb = new StringBuilder("AUG silken_mesh 1: stone broken drops:");
            for (var e : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(20))) {
                sb.append(' ').append(e.getItem().getItem()).append('x').append(e.getItem().getCount());
            }
            log(sb.toString());
            // clear item entities, then 4. Prospector Lens (fortune): 20 diamond ores at level 3 and at level 0
            for (var e : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40))) {
                e.discard();
            }
            BlockPos base = player.blockPosition().offset(0, 1, 0);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:prospector_lens", 3)));
            for (int i = 0; i < 20; i++) {
                BlockPos q = base.offset(-7 + (i % 15), 9, 10 + i / 15);
                player.level().setBlock(q, Blocks.DIAMOND_ORE.defaultBlockState(), 3);
                player.gameMode.destroyBlock(q);
            }
        });
        Thread.sleep(800);
        onServer(server, player -> {
            int diamonds = 0;
            for (var e : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(40))) {
                if (e.getItem().is(net.minecraft.world.item.Items.DIAMOND)) {
                    diamonds += e.getItem().getCount();
                }
            }
            log("AUG prospector_lens 3: 20 diamond ores gave " + diamonds + " diamonds (20 without it)");
        });
        // 5. Combat: Siphoning Fang heals, Serrated Edge and Thermal Core hurt/ignite, Soul Snare drops xp
        onServer(server, player -> {
            player.setHealth(10.0F);
            var pig = net.minecraft.world.entity.EntityTypes.PIG.spawn(player.level(), player.blockPosition().offset(0, 0, 2), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            pig.setHealth(20.0F);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, withAugments(gear.get("sword"),
                    java.util.Map.of("barelytinkered:siphoning_fang", 2, "barelytinkered:thermal_core", 1, "barelytinkered:soul_snare", 2)));
            float hp = player.getHealth();
            player.attack(pig);
            log("AUG siphoning_fang 2: player health " + hp + " -> " + player.getHealth() + "; thermal_core pig on fire=" + pig.isOnFire() + "; pig health " + pig.getHealth());
            pig.kill(player.level());
        });
        Thread.sleep(800);
        onServer(server, player -> {
            int orbs = player.level().getEntitiesOfClass(net.minecraft.world.entity.ExperienceOrb.class, player.getBoundingBox().inflate(20)).size();
            log("AUG soul_snare 2: experience orbs near the kill: " + orbs);
            var stack = withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:telescopic_shaft", 2));
            var mods = stack.get(net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS);
            log("AUG telescopic_shaft 2: attribute modifiers " + (mods == null ? "none" : mods.modifiers().size()));
            log("AUG DONE");
        });
    }

    /** Takes the output of a station's menu through the menu's own click handling, which is what fires the script events. */
    private static void takeOutput(MinecraftServer server, Block block, ItemStack[] inputs, String name) throws Exception {
        onServer(server, player -> {
            BlockPos pos = player.blockPosition().offset(5, 0, 0);
            player.level().setBlock(pos, block.defaultBlockState(), 3);
            BlockEntity be = player.level().getBlockEntity(pos);
            net.minecraft.world.Container c = (net.minecraft.world.Container) be;
            for (int i = 0; i < inputs.length; i++) {
                c.setItem(i, inputs[i].copy());
            }
            player.openMenu((MenuProvider) be);
        });
        Thread.sleep(800);
        onServer(server, player -> {
            var menu = player.containerMenu;
            int out = -1;
            for (int i = 0; i < menu.slots.size() - 36; i++) {
                var slot = menu.slots.get(i);
                if (slot.hasItem() && !slot.mayPlace(slot.getItem())) {
                    out = i;
                }
            }
            log("SCRIPTS " + name + ": output slot " + out + (out >= 0 ? " holds " + menu.slots.get(out).getItem().getItem() : ""));
            if (out >= 0) {
                menu.clicked(out, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, player);
            }
            player.closeContainer();
        });
        Thread.sleep(500);
    }

    /** Drives the station menus and the gear damage hook so a script listening to the events sees them; the script logs BT-MODJS lines. */
    private static void scriptsTour(MinecraftServer server) throws Exception {
        onServer(server, player -> player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
        takeOutput(server, ModContent.FORGING_ANVIL, new ItemStack[] {
                new ItemStack(ModContent.item("steel_ingot"), 3), ItemStack.EMPTY, new ItemStack(ModContent.item("forging_hammer")), ItemStack.EMPTY }, "forging_anvil");
        takeOutput(server, ModContent.ASSEMBLY_TABLE, new ItemStack[] {
                part("pickaxe_head", "steel"), part("tool_handle", "wood"), part("binding_collar", "leather"), ItemStack.EMPTY }, "assembly_table");
        var gear = assembleAll();
        onServer(server, player -> {
            ItemStack pick = gear.get("pickaxe").copy();
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND, pick);
            com.itmecasey.barelytinkered.hook.TinkerHooks.damageGear(pick, 100000, player);
            log("SCRIPTS pickaxe broken=" + TinkerStacks.readGear(pick).map(g -> g.broken()).orElse(false));
        });
        onServer(server, player -> {
            // Verify public Java API (com.itmecasey.barelytinkered.api) end-to-end
            boolean apiOk = com.itmecasey.barelytinkered.api.BarelyTinkeredApi.isAvailable()
                    && com.itmecasey.barelytinkered.api.TinkerStackApi.isAvailable();
            String e1 = com.itmecasey.barelytinkered.api.BarelyTinkeredApi.registerMaterial(
                    com.itmecasey.barelytinkered.api.MaterialBuilder.create("myaddon:mythril")
                            .tier(4).palette("#1a3b5c", "#3a84b8", "#9be2ff").ingredientItem("minecraft:diamond")
                            .head(900, 10.0, 4, 5.0, 0.2).handle(1.2, 1.1, 1).armorCore(500, 6.0, 3.0, 0.15));
            String e2 = com.itmecasey.barelytinkered.api.BarelyTinkeredApi.registerPart(
                    com.itmecasey.barelytinkered.api.PartBuilder.create("myaddon:halberd_head")
                            .station(com.itmecasey.barelytinkered.api.Station.FORGING_ANVIL).category("head")
                            .materialCost(3).modelTemplate("spear_tip").statWeights(1.2, 0.8, 1.35, 0.85, 1.0, 1.0));
            String e3 = com.itmecasey.barelytinkered.api.BarelyTinkeredApi.registerGearType(
                    com.itmecasey.barelytinkered.api.GearTypeBuilder.create("myaddon:halberd")
                            .displayName("Halberd").baseType(com.itmecasey.barelytinkered.api.BaseGearType.SPEAR)
                            .categories("barelytinkered:melee_weapons", "myaddon:halberd").damageBonus(4.0).bonusUpgradeSlots(1));
            String e4 = com.itmecasey.barelytinkered.api.BarelyTinkeredApi.registerGearType(
                    com.itmecasey.barelytinkered.api.GearTypeBuilder.create("myaddon:paladin_helm")
                            .displayName("Paladin Helm").baseType(com.itmecasey.barelytinkered.api.BaseGearType.HELMET)
                            .categories("barelytinkered:armor", "myaddon:paladin_armor").armorBonus(2.0).toughnessBonus(1.5));
            ItemStack apiPart = com.itmecasey.barelytinkered.api.TinkerStackApi.createPart("myaddon:halberd_head", "myaddon:mythril");
            ItemStack apiWeapon = com.itmecasey.barelytinkered.api.TinkerStackApi.createGear("myaddon:halberd",
                    List.of(new com.itmecasey.barelytinkered.api.PartSnapshot("myaddon:halberd_head", "myaddon:mythril"),
                            new com.itmecasey.barelytinkered.api.PartSnapshot("barelytinkered:long_shaft", "barelytinkered:wood")));
            ItemStack apiHelm = com.itmecasey.barelytinkered.api.TinkerStackApi.createGear("myaddon:paladin_helm",
                    List.of(new com.itmecasey.barelytinkered.api.PartSnapshot("barelytinkered:helmet_core", "myaddon:mythril"),
                            new com.itmecasey.barelytinkered.api.PartSnapshot("barelytinkered:armor_plate", "barelytinkered:steel"),
                            new com.itmecasey.barelytinkered.api.PartSnapshot("barelytinkered:armor_lining", "barelytinkered:leather")));
            var wSnap = com.itmecasey.barelytinkered.api.TinkerStackApi.readGear(apiWeapon).orElse(null);
            var hSnap = com.itmecasey.barelytinkered.api.TinkerStackApi.readGear(apiHelm).orElse(null);
            boolean partOk = com.itmecasey.barelytinkered.api.TinkerStackApi.readPart(apiPart)
                    .map(p -> "myaddon:halberd_head".equals(p.partId()) && "myaddon:mythril".equals(p.materialId())).orElse(false);
            boolean ok = apiOk && (e1 + e2 + e3 + e4).isEmpty() && partOk
                    && wSnap != null && "myaddon:halberd".equals(wSnap.gearType()) && "Mythril Halberd".equals(apiWeapon.getHoverName().getString())
                    && hSnap != null && "myaddon:paladin_helm".equals(hSnap.gearType()) && "Mythril Paladin Helm".equals(apiHelm.getHoverName().getString());
            log("VERIFY java api: avail=" + apiOk + " part=" + partOk
                    + " weapon=" + (wSnap == null ? "null" : wSnap.gearType())
                    + " helm=" + (hSnap == null ? "null" : hSnap.gearType()) + " " + verdict(ok));
            com.itmecasey.barelytinkered.api.BarelyTinkeredApi.removeGearType("myaddon:halberd");
            com.itmecasey.barelytinkered.api.BarelyTinkeredApi.removeGearType("myaddon:paladin_helm");
            com.itmecasey.barelytinkered.api.BarelyTinkeredApi.removePart("myaddon:halberd_head");
            com.itmecasey.barelytinkered.api.BarelyTinkeredApi.removeMaterial("myaddon:mythril");
        });
        if (TinkerDataRegistry.instance().getGearType("mypack:scythe").isPresent()) {
            onServer(server, player -> {
                var api = com.itmecasey.barelytinkered.script.TinkerScripts.API;
                var reg = TinkerDataRegistry.instance();

                ItemStack blade = api.makePart("mypack:scythe_blade", "mypack:ruby");
                var readBlade = TinkerStacks.readPart(blade).orElse(null);
                log("VERIFY modjs makePart: " + verdict(readBlade != null
                        && "mypack:scythe_blade".equals(readBlade.partId())
                        && "mypack:ruby".equals(readBlade.materialId())));

                ItemStack augItem = api.makeAugment("mypack:frost_edge");
                log("VERIFY modjs makeAugment: " + verdict(augItem.is(Items.BLUE_ICE)));

                ItemStack scythe = api.makeGear("mypack:scythe",
                        List.of(
                                java.util.Map.of("part_id", "mypack:scythe_blade", "material_id", "mypack:ruby"),
                                java.util.Map.of("part_id", "barelytinkered:long_shaft", "material_id", "barelytinkered:wood")
                        ));
                var sGear = TinkerStacks.readGear(scythe).orElse(null);
                String sName = scythe.getHoverName().getString();
                log("VERIFY modjs makeGear: name=" + sName + " id=" + (sGear == null ? "null" : sGear.effectiveGearId())
                        + " aoeW=" + (sGear == null ? 0 : sGear.stats().nativeAoeWidth()) + " "
                        + verdict(sGear != null && "mypack:scythe".equals(sGear.effectiveGearId())
                        && "Ruby Scythe".equals(sName) && sGear.stats().nativeAoeWidth() == 3));

                var asmParts = List.of(
                        new PartInstance("mypack:scythe_blade", "mypack:ruby"),
                        new PartInstance("barelytinkered:long_shaft", "barelytinkered:wood")
                );
                var asm = StationServices.tryAssemble(asmParts, reg).orElse(null);
                var sock = asm == null ? null : StationServices.trySocketAugment(asm.gear(), "mypack:frost_edge", reg).orElse(null);
                log("VERIFY modjs assemble+socket: " + verdict(asm != null && sock != null
                        && "mypack:scythe".equals(asm.gear().effectiveGearId())
                        && Integer.valueOf(1).equals(sock.augments().get("mypack:frost_edge"))));

                if (sock != null) {
                    ItemStack frosted = TinkerStacks.createGearStack(sock, 1);
                    var level = player.level();
                    var target = net.minecraft.world.entity.EntityTypes.PIG.spawn(level, player.blockPosition().offset(2, 0, 0), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
                    if (target != null) {
                        float hpBefore = target.getHealth();
                        com.itmecasey.barelytinkered.hook.TinkerHooks.applyCombatAugments(frosted, sock, player, target, 8.0F, false);
                        boolean hasSlow = target.hasEffect(net.minecraft.world.effect.MobEffects.SLOWNESS);
                        float hpAfter = target.getHealth();
                        target.discard();
                        log("VERIFY modjs onAugment attack: slow=" + hasSlow + " hp=" + hpBefore + "->" + hpAfter + " "
                                + verdict(hasSlow && hpAfter < hpBefore));
                    } else {
                        log("VERIFY modjs onAugment attack: FAIL (no target)");
                    }
                }

                com.itmecasey.barelytinkered.compat.ViewerData.reset();
                var pages = com.itmecasey.barelytinkered.compat.ViewerData.all();
                boolean hasAsmPage = pages.stream().anyMatch(p -> p.kind() == com.itmecasey.barelytinkered.compat.ViewerData.Kind.ASSEMBLY && p.id().equals("scythe"));
                boolean hasAugPage = pages.stream().anyMatch(p -> p.kind() == com.itmecasey.barelytinkered.compat.ViewerData.Kind.AUGMENT && p.id().equals("frost_edge"));
                log("VERIFY modjs viewer pages: asm=" + hasAsmPage + " aug=" + hasAugPage + " " + verdict(hasAsmPage && hasAugPage));
            });
        }
        Thread.sleep(1000);
        log("SCRIPTS DONE");
    }

    private static java.lang.reflect.Method beiOpen;

    private static boolean beiShow(java.lang.reflect.Method open, String path) throws ReflectiveOperationException {
        // BEI draws its recipe popup over a screen, so open the inventory first
        mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
        Thread t = new Thread(() -> {
            try {
                Thread.sleep(1200);
                mc.execute(() -> {
                    try {
                        open.invoke(null, List.of("barelytinkered:" + path));
                    } catch (ReflectiveOperationException e) {
                        log("VIEWER bei open failed " + e);
                    }
                });
            } catch (InterruptedException ignored) {
                // done
            }
        });
        t.start();
        return true;
    }

    /** Opens the recipe viewer's screen (JEI, REI or BEI, whichever is installed) on each of the mod's categories and takes a frame of each. */
    private static void viewersTour() throws Exception {
        String viewer = System.getenv("BARELYTINKERED_VIEWER") == null ? "jei" : System.getenv("BARELYTINKERED_VIEWER");
        java.lang.reflect.Method show;
        if (viewer.equals("bei")) {
            // BEI: its facade opens the recipe popup on a category by type uid
            Class<?> facade = Class.forName("com.itmecasey.bei.client.ViewerFacade");
            var open = facade.getMethod("showCategories", List.class);
            show = new Object() {
                java.lang.reflect.Method viaProxy() throws Exception {
                    return Tour.class.getDeclaredMethod("beiShow", java.lang.reflect.Method.class, String.class);
                }
            }.viaProxy();
            beiOpen = open;
        } else {
            Class<?> plugin = Class.forName(viewer.equals("rei") ? "com.itmecasey.barelytinkered.compat.rei.TinkerReiPlugin"
                    : "com.itmecasey.barelytinkered.compat.jei.TinkerJeiPlugin");
            show = plugin.getMethod("show", String.class);
        }
        Thread.sleep(8000);
        for (var page : com.itmecasey.barelytinkered.compat.ViewerData.all()) {
            if (page.kind() == com.itmecasey.barelytinkered.compat.ViewerData.Kind.AUGMENT
                    || page.kind() == com.itmecasey.barelytinkered.compat.ViewerData.Kind.ASSEMBLY
                    || page.kind() == com.itmecasey.barelytinkered.compat.ViewerData.Kind.ALLOY) {
                log("PAGE " + page.kind() + " " + page.id() + " inputs=" + page.inputs().size() + " | " + page.note().getString());
            }
        }
        for (String path : new String[] { "forging_anvil", "sewing_machine", "part_bench", "assembly_table", "alloying", "augments" }) {
            boolean[] ok = new boolean[1];
            onClient(() -> {
                try {
                    ok[0] = viewer.equals("bei") ? beiShow(beiOpen, path) : (Boolean) show.invoke(null, path);
                } catch (ReflectiveOperationException e) {
                    log("VIEWER open failed " + e);
                }
            });
            log("VIEWER " + viewer + " " + path + " opened=" + ok[0]);
            Thread.sleep(2500);
            shot("viewer_" + viewer + "_" + path);
            onClient(() -> mc.gui.setScreen(null));
            Thread.sleep(700);
        }
    }

    /** Ingots, the forging hammer and the small items in the inventory screen. */
    private static void miscTour(MinecraftServer server) throws Exception {
        String[] ids = { "brass_ingot", "bronze_ingot", "damascus_steel_ingot", "electrum_ingot", "nethersteel_ingot", "steel_ingot",
                "forging_hammer", "thread_spool", "beeswax_resin", "extraction_catalyst" };
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (int i = 0; i < ids.length; i++) {
                player.getInventory().setItem(i < 9 ? i : 9, new ItemStack(ModContent.item(ids[i])));
            }
        });
        Thread.sleep(1200);
        onClient(() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
        Thread.sleep(1500);
        shot("misc_inventory");
    }

    /** One held-item shot each of the pieces whose art was redone by hand. */
    private static void holdTour(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        String[] names = { "scimitar", "bolt", "shovel", "cleaver", "throwing_knife", "arrow", "sword", "spear" };
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            for (int i = 0; i < names.length; i++) {
                player.getInventory().setItem(i, gear.get(names[i]).copy());
            }
        });
        Thread.sleep(1500);
        for (int i = 0; i < names.length; i++) {
            final int s = i;
            onClient(() -> mc.player.getInventory().setSelectedSlot(s));
            Thread.sleep(1200);
            shot("hold_" + names[i]);
        }
    }

    /** Breaks iron ore with a pickaxe carrying Thermal Core and logs the item drops: the loader's drop hook must smelt them. */
    private static void dropsTour(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.MAINHAND,
                    withAugments(gear.get("pickaxe"), java.util.Map.of("barelytinkered:thermal_core", 1)));
            BlockPos pos = player.blockPosition().offset(2, 0, 0);
            player.level().setBlock(pos, Blocks.IRON_ORE.defaultBlockState(), 3);
            boolean ok = player.gameMode.destroyBlock(pos);
            log("DROPS destroyBlock -> " + ok);
        });
        Thread.sleep(1500);
        onServer(server, player -> {
            StringBuilder sb = new StringBuilder("DROPS items near player:");
            for (var e : player.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(6))) {
                sb.append(' ').append(e.getItem().getItem().toString()).append('x').append(e.getItem().getCount());
            }
            sb.append(" | inventory iron ingots: ").append(player.getInventory().countItem(net.minecraft.world.item.Items.IRON_INGOT));
            log(sb.toString());
        });
    }

    /** The four station blocks in a row facing the player, then one close shot of each. */
    private static void stationsTour(MinecraftServer server) throws Exception {
        Block[] blocks = { ModContent.FORGING_ANVIL, ModContent.SEWING_MACHINE, ModContent.PART_BENCH, ModContent.ASSEMBLY_TABLE };
        String[] names = { "forging_anvil", "sewing_machine", "part_bench", "assembly_table" };
        final BlockPos[] base = new BlockPos[1];
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
            base[0] = player.blockPosition();
            for (int i = 0; i < 4; i++) {
                BlockPos pos = base[0].offset(i * 3 - 4, 0, 5);
                player.level().setBlock(pos, blocks[i].defaultBlockState().setValue(com.itmecasey.barelytinkered.block.StationBlock.FACING, net.minecraft.core.Direction.NORTH), 3);
            }
            player.teleportTo(base[0].getX() + 0.5, base[0].getY(), base[0].getZ() - 1.5);
            player.setYRot(0);
            player.setXRot(22);
        });
        Thread.sleep(2500);
        shot("stations_row");
        for (int i = 0; i < 4; i++) {
            final int k = i;
            onServer(server, player -> {
                player.teleportTo(base[0].getX() + (k * 3 - 4) + 0.5, base[0].getY(), base[0].getZ() + 2.9);
                player.setYRot(0);
                player.setXRot(38);
            });
            Thread.sleep(1500);
            shot("station_" + names[i]);
        }
        onServer(server, player -> {
            player.teleportTo(base[0].getX() + 2.5, base[0].getY(), base[0].getZ() + 8.5);
            player.setYRot(-135);
            player.setXRot(28);
        });
        Thread.sleep(1500);
        shot("stations_side");
    }

    private static ItemStack withAugments(ItemStack stack, java.util.Map<String, Integer> augments) {
        var g = TinkerStacks.readGear(stack).orElseThrow();
        var out = stack.copy();
        TinkerStacks.writeGear(out, new com.itmecasey.barelytinkered.core.GearInstanceData(g.gearType(), g.parts(), new java.util.HashMap<>(augments),
                g.bonusSlots(), g.damage(), g.broken(), g.stats()));
        return out;
    }

    /** Wears augmented armor in survival and logs what the tick effects did on the server. */
    private static void augmentTour(MinecraftServer server) throws Exception {
        var gear = assembleAll();
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getFoodData().setFoodLevel(6);
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, withAugments(gear.get("helmet"), java.util.Map.of("barelytinkered:aquatic_lung", 1, "barelytinkered:night_optics", 1)));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, withAugments(gear.get("chestplate"), java.util.Map.of("barelytinkered:flight_core", 1, "barelytinkered:nourishing_weave", 3, "barelytinkered:ember_ward", 1)));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.LEGS, withAugments(gear.get("leggings"), java.util.Map.of("barelytinkered:swift_stride", 2, "barelytinkered:hunger_ward", 3)));
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.FEET, withAugments(gear.get("boots"), java.util.Map.of("barelytinkered:spring_heel", 2)));
        });
        Thread.sleep(6000);
        onServer(server, player -> {
            StringBuilder sb = new StringBuilder("AUGMENTS worn: mayfly=" + player.getAbilities().mayfly + " food=" + player.getFoodData().getFoodLevel() + " effects=");
            player.getActiveEffects().forEach(e -> sb.append(e.getEffect().getRegisteredName()).append(':').append(e.getAmplifier()).append(' '));
            log(sb.toString());
            player.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.item.ItemStack.EMPTY);
        });
        Thread.sleep(2000);
        onServer(server, player -> log("AUGMENTS chest removed: mayfly=" + player.getAbilities().mayfly));
    }

    /** Same tool in several materials next to the vanilla iron one, at noon, to judge brightness and held size. */
    private static void tintTour(MinecraftServer server) throws Exception {
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "time set noon");
            String[] mats = { "steel", "bronze", "damascus_steel", "nethersteel" };
            int slot = 0;
            for (String m : mats) {
                player.getInventory().setItem(slot++, gear(List.of(p("pickaxe_head", m), p("tool_handle", "wood"))));
            }
            player.getInventory().setItem(4, new ItemStack(Items.IRON_PICKAXE));
            player.getInventory().setItem(5, gear(List.of(p("sword_blade", "steel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood"))));
            player.getInventory().setItem(6, gear(List.of(p("sword_blade", "nethersteel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood"))));
            player.getInventory().setItem(7, new ItemStack(Items.IRON_SWORD));
            player.getInventory().setItem(8, gear(List.of(p("scimitar_blade", "steel"), p("sword_crossguard", "bronze"), p("tool_handle", "wood"))));
        });
        Thread.sleep(3000);
        shot("tint_hotbar");
        for (int slot : new int[] { 0, 1, 3, 4, 5, 7, 8 }) {
            final int s2 = slot;
            onClient(() -> mc.player.getInventory().setSelectedSlot(s2));
            Thread.sleep(1500);
            shot("tint_hand_" + slot);
        }
    }


    private static void station(MinecraftServer server, int dx, Block block, ItemStack[] inputs, String name) throws Exception {
        station(server, dx, block, inputs, name, true);
    }

    private static void station(MinecraftServer server, int dx, Block block, ItemStack[] inputs, String name, boolean close) throws Exception {
        onServer(server, player -> {
            BlockPos pos = player.blockPosition().offset(dx, 0, 0);
            player.level().setBlock(pos, block.defaultBlockState(), 3);
            BlockEntity be = player.level().getBlockEntity(pos);
            if (!(be instanceof MenuProvider provider) || !(be instanceof net.minecraft.world.Container c)) {
                throw new IllegalStateException(name + " has no block entity menu");
            }
            for (int i = 0; i < inputs.length; i++) {
                c.setItem(i, inputs[i].copy());
            }
            player.openMenu(provider);
        });
        Thread.sleep(2000);
        shot(name);
        if (close) {
            onClient(() -> mc.player.closeContainer());
            Thread.sleep(800);
        }
    }

    /** A real client shift-click on a slot of the open menu (what the player does with the mouse), through the game mode so the server hears it. */
    private static void clientShiftClick(int slotIndex) throws Exception {
        onClient(() -> {
            try {
                for (Method m : mc.gameMode.getClass().getMethods()) {
                    Class<?>[] p = m.getParameterTypes();
                    if (p.length == 5 && p[3] == net.minecraft.world.inventory.ContainerInput.class) {
                        m.invoke(mc.gameMode, mc.player.containerMenu.containerId, slotIndex, 0,
                                net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
                        return;
                    }
                }
                throw new IllegalStateException("no container click method");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        Thread.sleep(700);
    }

    private static int hotbarSlot(int hotbar) {
        for (var slot : mc.player.containerMenu.slots) {
            if (slot.container == mc.player.getInventory() && slot.getContainerSlot() == hotbar) {
                return slot.index;
            }
        }
        return -1;
    }

    private static String slotsText(MinecraftServer server) throws Exception {
        StringBuilder out = new StringBuilder();
        onServer(server, player -> {
            var menu = player.containerMenu;
            for (int i = 0; i < menu.slots.size() - 36; i++) {
                out.append(i).append('=').append(menu.slots.get(i).getItem().isEmpty() ? "-" : menu.slots.get(i).getItem().getCount() + "x" + menu.slots.get(i).getItem().getItem()).append(' ');
            }
        });
        return out.toString();
    }

    /** Screens with titles, the assembly list and ghosts, and real client shift-clicks into inputs and out of outputs. */
    private static void guiTour(MinecraftServer server) throws Exception {
        for (String id : new String[] { "station.forging_anvil.craft", "station.sewing_machine.craft", "station.part_bench.craft", "station.assembly_table.craft" }) {
            Object[] found = new Object[1];
            onClient(() -> {
                try {
                    var key = net.minecraft.resources.Identifier.fromNamespaceAndPath("barelytinkered", id);
                    for (Method m : mc.getSoundManager().getClass().getMethods()) {
                        if (m.getName().equals("getSoundEvent") && m.getParameterCount() == 1) {
                            found[0] = m.invoke(mc.getSoundManager(), key);
                        }
                    }
                } catch (ReflectiveOperationException e) {
                    log("SOUND lookup failed " + e);
                }
            });
            log("SOUND " + id + " loaded=" + (found[0] != null));
        }
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().setItem(0, new ItemStack(ModContent.item("steel_ingot"), 16));
            player.getInventory().setItem(1, part("pickaxe_head", "steel"));
            player.getInventory().setItem(2, part("tool_handle", "wood"));
            player.getInventory().setItem(3, part("binding_collar", "leather"));
        });
        Thread.sleep(800);
        // Forging Anvil and Sewing Machine: titles and list layout
        station(server, 5, ModContent.FORGING_ANVIL, new ItemStack[0], "gui_forging_anvil");
        station(server, 5, ModContent.SEWING_MACHINE, new ItemStack[0], "gui_sewing_machine");
        // Part Bench: title, list, shift-click an ingot in, then the part out
        station(server, 5, ModContent.PART_BENCH, new ItemStack[0], "gui_part_bench", false);
        log("SHIFT part_bench before " + slotsText(server));
        clientShiftClick(hotbarSlot(0));
        log("SHIFT part_bench after ingot in " + slotsText(server));
        clientShiftClick(1);
        log("SHIFT part_bench after output out " + slotsText(server));
        onServer(server, player -> {
            int parts = 0;
            for (ItemStack st : player.getInventory().getNonEquipmentItems()) {
                if (TinkerStacks.readPart(st).isPresent()) {
                    parts += st.getCount();
                }
            }
            log("SHIFT part_bench part items in inventory: " + parts);
            player.closeContainer();
        });
        Thread.sleep(600);
        // Assembly Table: choose Pickaxe in the list, ghosts, shift-click parts in, output out
        station(server, 5, ModContent.ASSEMBLY_TABLE, new ItemStack[0], "gui_assembly_empty", false);
        onClient(() -> {
            try {
                var f = mc.gui.screen().getClass().getDeclaredField("selectedRow");
                f.setAccessible(true);
                f.setInt(mc.gui.screen(), 1);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        Thread.sleep(500);
        shot("gui_assembly_ghosts");
        clientShiftClick(hotbarSlot(1));
        clientShiftClick(hotbarSlot(2));
        log("SHIFT assembly after parts in " + slotsText(server));
        shot("gui_assembly_filled");
        clientShiftClick(4);
        log("SHIFT assembly after output out " + slotsText(server));
        onServer(server, player -> {
            int gear = 0;
            for (ItemStack st : player.getInventory().getNonEquipmentItems()) {
                if (st.is(ModContent.item("pickaxe"))) {
                    gear += st.getCount();
                }
            }
            log("SHIFT assembly pickaxes in inventory: " + gear);
            player.closeContainer();
        });
        if ("jei".equals(System.getenv("BARELYTINKERED_VIEWER"))) {
            Thread.sleep(8000);
            Class<?> plugin = Class.forName("com.itmecasey.barelytinkered.compat.jei.TinkerJeiPlugin");
            var pages = plugin.getMethod("recipePagesFor", ItemStack.class);
            for (ItemStack probe : new ItemStack[] { part("pickaxe_head", "steel"), part("sword_blade", "iron"), part("tool_handle", "wood"), part("chest_core", "steel") }) {
                int[] n = new int[1];
                onClient(() -> {
                    try {
                        n[0] = (Integer) pages.invoke(null, probe);
                    } catch (ReflectiveOperationException e) {
                        log("JEI focus failed " + e);
                    }
                });
                log("JEIFOCUS " + TinkerStacks.readPart(probe).orElseThrow().partId() + " " + TinkerStacks.readPart(probe).orElseThrow().materialId() + " pages=" + n[0]);
            }
        }
        if ("bei".equals(System.getenv("BARELYTINKERED_VIEWER"))) {
            Thread.sleep(800);
            onClient(() -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player)));
            Thread.sleep(8000);
            for (String text : new String[] { "@barelytinkered", "@barelytinkered modular" }) {
                onClient(() -> {
                    try {
                        Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("setSearchText", String.class).invoke(null, text);
                    } catch (ReflectiveOperationException e) {
                        log("BEI search failed " + e);
                    }
                });
                Thread.sleep(2500);
                shot("gui_bei_list_" + (text.contains("modular") ? "modular" : "all"));
            }
        }
    }

    /** Every station in dark, medium and light, switched the way the mode button does it. */
    private static void themesTour(MinecraftServer server) throws Exception {
        var gameDir = mc.gameDirectory.toPath();
        while (!com.itmecasey.barelytinkered.core.GuiTheme.get(gameDir).folder.equals("dark")) {
            com.itmecasey.barelytinkered.core.GuiTheme.cycle(gameDir);
        }
        onServer(server, player -> {
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().setItem(0, part("pickaxe_head", "steel"));
            player.getInventory().setItem(1, part("tool_handle", "wood"));
            player.getInventory().setItem(2, part("sword_blade", "iron"));
            player.getInventory().setItem(3, new ItemStack(ModContent.item("steel_ingot"), 8));
        });
        Thread.sleep(800);
        for (int i = 0; i < 3; i++) {
            String theme = com.itmecasey.barelytinkered.core.GuiTheme.get(gameDir).folder;
            station(server, 5, ModContent.FORGING_ANVIL, new ItemStack[0], "theme_" + theme + "_forging_anvil");
            station(server, 5, ModContent.SMELTRY, new ItemStack[0], "theme_" + theme + "_smeltry");
            station(server, 5, ModContent.SEWING_MACHINE, new ItemStack[0], "theme_" + theme + "_sewing_machine");
            station(server, 5, ModContent.PART_BENCH, new ItemStack[0], "theme_" + theme + "_part_bench");
            station(server, 5, ModContent.ASSEMBLY_TABLE, new ItemStack[0], "theme_" + theme + "_assembly_empty", false);
            onClient(() -> {
                try {
                    var f = mc.gui.screen().getClass().getDeclaredField("selectedRow");
                    f.setAccessible(true);
                    f.setInt(mc.gui.screen(), 1);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            });
            Thread.sleep(500);
            shot("theme_" + theme + "_assembly");
            onClient(() -> mc.player.closeContainer());
            Thread.sleep(600);
            com.itmecasey.barelytinkered.core.GuiTheme.cycle(gameDir);
        }
    }

    private static void onServer(MinecraftServer server, Consumer<ServerPlayer> r) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        server.execute(() -> {
            try {
                r.accept(server.getPlayerList().getPlayers().get(0));
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        done.get(30, TimeUnit.SECONDS);
    }

    private static void onClient(Runnable r) throws Exception {
        CompletableFuture<Void> done = new CompletableFuture<>();
        mc.execute(() -> {
            try {
                r.run();
                done.complete(null);
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        done.get(60, TimeUnit.SECONDS);
    }

    private static void shot(String name) throws Exception {
        log("shot " + name);
        CompletableFuture<Void> done = new CompletableFuture<>();
        String file = "bt_" + name + ".png";
        onClient(() -> {
            try {
                Object target = mc.gameRenderer.mainRenderTarget();
                for (Method m : Class.forName("net.minecraft.client.Screenshot").getMethods()) {
                    if (!m.getName().equals("grab") || !Modifier.isStatic(m.getModifiers())) {
                        continue;
                    }
                    Class<?>[] p = m.getParameterTypes();
                    Consumer<Object> after = msg -> done.complete(null);
                    if (p.length == 4) {
                        m.invoke(null, mc.gameDirectory, file, target, after);
                    } else if (p.length == 5) {
                        m.invoke(null, mc.gameDirectory, file, target, 1, after);
                    } else {
                        continue;
                    }
                    return;
                }
                throw new IllegalStateException("no Screenshot.grab");
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        done.get(60, TimeUnit.SECONDS);
        log("saved " + new File(mc.gameDirectory, "screenshots/" + file));
    }
}
