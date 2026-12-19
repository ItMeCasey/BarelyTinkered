package com.itmecasey.barelytinkered.menu;

import com.itmecasey.barelytinkered.ModContent;
import com.itmecasey.barelytinkered.block.AssemblyTableBlockEntity;
import com.itmecasey.barelytinkered.core.GearInstanceData;
import com.itmecasey.barelytinkered.core.GearInstanceData.PartInstance;
import com.itmecasey.barelytinkered.core.StationServices;
import com.itmecasey.barelytinkered.core.TinkerDataRegistry;
import com.itmecasey.barelytinkered.data.TinkerItemTags;
import com.itmecasey.barelytinkered.data.TinkerStacks;
import com.itmecasey.barelytinkered.item.AugmentItem;
import com.itmecasey.barelytinkered.item.ModularPartItem;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ResultContainer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** 5-Tab Assembly Table menu: Assemble, Socket/Extract, Repair, Disassemble, and In-Place Part Swap. */
public class AssemblyTableMenu extends BaseStationMenu {
    /** Part slots on the table: laid out as a ring, clockwise from the top; the fifth is the optional binding collar. */
    public static final int STAGING_SLOTS = 5;

    public static final int MODE_ASSEMBLE = 0;
    public static final int MODE_SOCKET = 1;
    public static final int MODE_REPAIR = 2;
    public static final int MODE_DISASSEMBLE = 3;
    public static final int MODE_SWAP_PART = 4;

    private final Container stagingContainer;
    private final ResultContainer outputContainer = new ResultContainer();
    private final @Nullable AssemblyTableBlockEntity blockEntity;
    private int activeMode = MODE_ASSEMBLE;
    private ItemStack pendingExtractedAugment = ItemStack.EMPTY;
    private List<ItemStack> pendingDisassemblyParts = List.of();
    private int repairConsumedUnits;

    public AssemblyTableMenu(int containerId, Inventory playerInv) {
        this(containerId, playerInv, null);
    }

    public AssemblyTableMenu(int containerId, Inventory playerInv, @Nullable AssemblyTableBlockEntity be) {
        super(ModContent.ASSEMBLY_TABLE_MENU, containerId, playerInv, STAGING_SLOTS, STAGING_SLOTS, 102);
        this.blockEntity = be;

        this.stagingContainer = new SimpleContainer(STAGING_SLOTS) {
            @Override public void setChanged() {
                super.setChanged();
                if (ready) AssemblyTableMenu.this.slotsChanged(this);
            }
        };
        if (be != null) {
            for (int i = 0; i < STAGING_SLOTS; i++) {
                this.stagingContainer.setItem(i, be.getItem(i).copy());
            }
        }

        this.addDataSlot(new DataSlot() {
            @Override public int get() { return activeMode; }
            @Override public void set(int val) {
                activeMode = Math.max(0, Math.min(4, val));
                recalculateOutput();
            }
        });

        int[][] coords = {
            { 42, 37 },
            { 60, 50 },
            { 53, 71 },
            { 31, 71 },
            { 24, 50 }
        };

        for (int i = 0; i < STAGING_SLOTS; i++) {
            final int slotIdx = i;
            this.addSlot(new Slot(stagingContainer, slotIdx, coords[i][0], coords[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return isValidForSlot(slotIdx, stack);
                }

                @Override
                public int getMaxStackSize() {
                    return (activeMode == MODE_REPAIR && slotIdx == 1) ? 64 : 1;
                }
            });
        }

        this.addSlot(new Slot(outputContainer, 0, 121, 50) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }

            @Override
            public void onTake(Player player, ItemStack taken) {
                com.itmecasey.barelytinkered.data.TinkerSounds.play(player, com.itmecasey.barelytinkered.data.TinkerSounds.ASSEMBLY_TABLE);
                String scriptMode = switch (activeMode) {
                    case MODE_SOCKET -> "socket";
                    case MODE_REPAIR -> "repair";
                    case MODE_DISASSEMBLE -> "disassemble";
                    case MODE_SWAP_PART -> "swap";
                    default -> "assemble";
                };
                String scriptAugment = "";
                if (activeMode == MODE_SOCKET) {
                    scriptAugment = resolveAugmentId(stagingContainer.getItem(1), TinkerDataRegistry.instance());
                    if (scriptAugment.isEmpty()) {
                        scriptAugment = resolveAugmentId(pendingExtractedAugment, TinkerDataRegistry.instance());
                    }
                    if (stagingContainer.getItem(1).isEmpty()) {
                        scriptMode = "extract";
                    }
                }
                consumeAndGrantSideOutputs(player);
                com.itmecasey.barelytinkered.script.ScriptHooks.assemblyTaken(player, scriptMode, taken, scriptAugment);
                super.onTake(player, taken);
            }
        });

        addPlayerSlots(playerInv, 8, 102);
        ready = true;
        recalculateOutput();
    }

    public int activeMode() {
        return activeMode;
    }

    @Nullable
    public GearInstanceData previewGear() {
        ItemStack out = outputContainer.getItem(0);
        if (!out.isEmpty()) {
            var opt = TinkerStacks.readGear(out);
            if (opt.isPresent()) return opt.get();
        }
        ItemStack s0 = stagingContainer.getItem(0);
        return TinkerStacks.readGear(s0).orElse(null);
    }

    @Override
    public boolean clickMenuButton(Player player, int id) {
        if (id >= 0 && id <= 4) {
            this.activeMode = id;
            recalculateOutput();
            return true;
        }
        return false;
    }

    private static String resolveAugmentId(ItemStack stack, TinkerDataRegistry reg) {
        if (stack.isEmpty()) {
            return "";
        }
        if (stack.getItem() instanceof AugmentItem a) {
            return a.augmentId();
        }
        String itemId = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return reg.findAugmentByItem(itemId).map(com.itmecasey.barelytinkered.core.AugmentDef::id).orElse("");
    }

    private boolean isValidForSlot(int slotIdx, ItemStack stack) {
        return switch (activeMode) {
            case MODE_ASSEMBLE -> stack.getItem() instanceof ModularPartItem;
            case MODE_SOCKET -> switch (slotIdx) {
                case 0 -> TinkerStacks.readGear(stack).isPresent();
                case 1 -> !resolveAugmentId(stack, TinkerDataRegistry.instance()).isEmpty();
                case 2 -> stack.is(ModContent.item("extraction_catalyst"));
                default -> false;
            };
            case MODE_REPAIR -> switch (slotIdx) {
                case 0 -> TinkerStacks.readGear(stack).isPresent();
                case 1 -> TinkerItemTags.findMaterial(stack).isPresent();
                default -> false;
            };
            case MODE_DISASSEMBLE -> slotIdx == 0 && TinkerStacks.readGear(stack).isPresent();
            case MODE_SWAP_PART -> switch (slotIdx) {
                case 0 -> TinkerStacks.readGear(stack).isPresent();
                case 1 -> stack.getItem() instanceof ModularPartItem;
                default -> false;
            };
            default -> false;
        };
    }

    @Override
    public void slotsChanged(Container container) {
        super.slotsChanged(container);
        syncToBlockEntity(stagingContainer, blockEntity, STAGING_SLOTS);
        recalculateOutput();
    }

    private void recalculateOutput() {
        pendingExtractedAugment = ItemStack.EMPTY;
        pendingDisassemblyParts = List.of();
        repairConsumedUnits = 0;
        TinkerDataRegistry reg = TinkerDataRegistry.instance();
        reg.ensureLoadedFromClasspath();

        switch (activeMode) {
            case MODE_ASSEMBLE -> {
                List<PartInstance> parts = new ArrayList<>(STAGING_SLOTS);
                for (int i = 0; i < STAGING_SLOTS; i++) {
                    TinkerStacks.readPart(stagingContainer.getItem(i)).ifPresent(parts::add);
                }
                if (parts.size() != countNonEmpty()) {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                    return;
                }
                var res = StationServices.tryAssemble(parts, reg);
                outputContainer.setItem(0, res.map(r -> TinkerStacks.createGearStack(r.gear(), r.outputCount())).orElse(ItemStack.EMPTY));
            }
            case MODE_SOCKET -> {
                ItemStack gearStack = stagingContainer.getItem(0);
                ItemStack augStack = stagingContainer.getItem(1);
                ItemStack catStack = stagingContainer.getItem(2);
                var gearOpt = TinkerStacks.readGear(gearStack);
                if (gearOpt.isEmpty()) {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                    return;
                }
                String socketAugId = resolveAugmentId(augStack, reg);
                if (!socketAugId.isEmpty()) {
                    var res = StationServices.trySocketAugment(gearOpt.get(), socketAugId, reg);
                    outputContainer.setItem(0, res.map(g -> copyWithPreservedVanillaData(gearStack, g)).orElse(ItemStack.EMPTY));
                } else if (augStack.isEmpty() && catStack.is(ModContent.item("extraction_catalyst"))) {
                    var res = StationServices.tryExtractAugment(gearOpt.get(), true, reg);
                    if (res.isPresent()) {
                        outputContainer.setItem(0, copyWithPreservedVanillaData(gearStack, res.get().gear()));
                        reg.getAugment(res.get().extractedAugmentId()).ifPresent(def -> {
                            Item disp = BuiltInRegistries.ITEM.getValue(Identifier.parse(def.displayItem()));
                            pendingExtractedAugment = new ItemStack(disp);
                        });
                    } else {
                        outputContainer.setItem(0, ItemStack.EMPTY);
                    }
                } else {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                }
            }
            case MODE_REPAIR -> {
                ItemStack gearStack = stagingContainer.getItem(0);
                ItemStack matStack = stagingContainer.getItem(1);
                var gearOpt = TinkerStacks.readGear(gearStack);
                var matOpt = TinkerItemTags.findMaterial(matStack);
                if (gearOpt.isEmpty() || matOpt.isEmpty()) {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                    return;
                }
                var res = StationServices.tryRepair(gearOpt.get(), matOpt.get().id(), matStack.getCount(), reg);
                if (res.isPresent()) {
                    repairConsumedUnits = res.get().materialConsumed();
                    outputContainer.setItem(0, copyWithPreservedVanillaData(gearStack, res.get().gear()));
                } else {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                }
            }
            case MODE_DISASSEMBLE -> {
                ItemStack gearStack = stagingContainer.getItem(0);
                var gearOpt = TinkerStacks.readGear(gearStack);
                if (gearOpt.isEmpty()) {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                    return;
                }
                var partsOpt = StationServices.tryDisassemble(gearOpt.get());
                if (partsOpt.isPresent() && !partsOpt.get().isEmpty()) {
                    List<ItemStack> stacks = new ArrayList<>();
                    for (PartInstance p : partsOpt.get()) {
                        stacks.add(TinkerStacks.createPartStack(p.partId(), p.materialId()));
                    }
                    outputContainer.setItem(0, stacks.get(0));
                    pendingDisassemblyParts = stacks.size() > 1 ? stacks.subList(1, stacks.size()) : List.of();
                } else {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                }
            }
            case MODE_SWAP_PART -> {
                ItemStack gearStack = stagingContainer.getItem(0);
                ItemStack partStack = stagingContainer.getItem(1);
                var gearOpt = TinkerStacks.readGear(gearStack);
                var partOpt = TinkerStacks.readPart(partStack);
                if (gearOpt.isEmpty() || partOpt.isEmpty()) {
                    outputContainer.setItem(0, ItemStack.EMPTY);
                    return;
                }
                var res = StationServices.trySwapPart(gearOpt.get(), partOpt.get(), reg);
                outputContainer.setItem(0, res.map(g -> copyWithPreservedVanillaData(gearStack, g)).orElse(ItemStack.EMPTY));
            }
        }
    }

    private ItemStack copyWithPreservedVanillaData(ItemStack original, GearInstanceData next) {
        ItemStack copy = original.copyWithCount(1);
        TinkerStacks.writeGear(copy, next);
        return copy;
    }

    private int countNonEmpty() {
        int c = 0;
        for (int i = 0; i < STAGING_SLOTS; i++) {
            if (!stagingContainer.getItem(i).isEmpty()) c++;
        }
        return c;
    }

    private void consumeAndGrantSideOutputs(Player player) {
        switch (activeMode) {
            case MODE_ASSEMBLE -> {
                for (int i = 0; i < STAGING_SLOTS; i++) {
                    if (!stagingContainer.getItem(i).isEmpty()) {
                        stagingContainer.removeItem(i, 1);
                    }
                }
            }
            case MODE_SOCKET -> {
                stagingContainer.removeItem(0, 1);
                if (!stagingContainer.getItem(1).isEmpty()) {
                    stagingContainer.removeItem(1, 1);
                } else if (!stagingContainer.getItem(2).isEmpty()) {
                    stagingContainer.removeItem(2, 1);
                    if (!pendingExtractedAugment.isEmpty()) {
                        player.getInventory().placeItemBackInInventory(pendingExtractedAugment.copy(), net.minecraft.util.Prediction.SERVER_ONLY);
                    }
                }
            }
            case MODE_REPAIR -> {
                stagingContainer.removeItem(0, 1);
                stagingContainer.removeItem(1, Math.max(1, repairConsumedUnits));
            }
            case MODE_DISASSEMBLE -> {
                stagingContainer.removeItem(0, 1);
                for (ItemStack extra : pendingDisassemblyParts) {
                    player.getInventory().placeItemBackInInventory(extra.copy(), net.minecraft.util.Prediction.SERVER_ONLY);
                }
            }
            case MODE_SWAP_PART -> {
                stagingContainer.removeItem(0, 1);
                stagingContainer.removeItem(1, 1);
            }
        }
        slotsChanged(stagingContainer);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        syncToBlockEntity(stagingContainer, blockEntity, STAGING_SLOTS);
    }

    @Override
    public boolean stillValid(Player player) {
        return blockEntity == null || blockEntity.stillValid(player);
    }
}
