package com.itmecasey.barelytinkered.client.screen;

import com.itmecasey.barelytinkered.core.AlloyRecipeDef;
import com.itmecasey.barelytinkered.core.PartDef;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.menu.ForgingAnvilMenu;
import com.itmecasey.barelytinkered.menu.PartBenchMenu;
import com.itmecasey.barelytinkered.menu.SewingMachineMenu;
import com.itmecasey.barelytinkered.menu.SmeltryMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The three list-driven station screens. */
public final class StationScreens {
    private StationScreens() {}

    private static List<String> partLabels(List<PartDef> parts) {
        List<String> out = new ArrayList<>(parts.size());
        for (PartDef p : parts) {
            out.add(TinkerStacks.prettyId(p.id()));
        }
        return out;
    }

    public static final class ForgingAnvil extends SelectorStationScreen<ForgingAnvilMenu> {
        public ForgingAnvil(ForgingAnvilMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, "forging_anvil");
        }

        @Override
        protected List<String> labels() {
            return partLabels(menu.parts());
        }

        @Override
        protected int selectedIndex() {
            return menu.selectedIndex();
        }

        @Override
        protected void select(int index) {
            sendButton(index);
        }
    }

    public static final class Smeltry extends SelectorStationScreen<SmeltryMenu> {
        public Smeltry(SmeltryMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, "smeltry");
        }

        @Override
        protected List<String> labels() {
            List<String> out = new ArrayList<>();
            for (AlloyRecipeDef a : menu.alloys()) {
                out.add(TinkerStacks.prettyId(a.resultItem()));
            }
            return out;
        }

        @Override
        protected int selectedIndex() {
            return menu.selectedIndex();
        }

        @Override
        protected void select(int index) {
            sendButton(index);
        }
    }

    public static final class SewingMachine extends SelectorStationScreen<SewingMachineMenu> {
        public SewingMachine(SewingMachineMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, "sewing_machine");
        }

        @Override
        protected List<String> labels() {
            return partLabels(menu.parts());
        }

        @Override
        protected int selectedIndex() {
            return menu.selectedIndex();
        }

        @Override
        protected void select(int index) {
            sendButton(index);
        }
    }

    public static final class PartBench extends SelectorStationScreen<PartBenchMenu> {
        public PartBench(PartBenchMenu menu, Inventory inv, Component title) {
            super(menu, inv, title, "part_bench");
        }

        @Override
        protected List<String> labels() {
            return partLabels(menu.availableParts());
        }

        @Override
        protected int selectedIndex() {
            return menu.selectedIndex();
        }

        @Override
        protected void select(int index) {
            sendButton(index);
        }
    }
}
