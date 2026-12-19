package com.itmecasey.barelytinkered.core;

import com.itmecasey.barelytinkered.BarelyTinkered;
import java.util.ArrayList;
import java.util.List;

/** Data-driven Assembly Table recipe mapping a multiset of parts to a built-in {@link GearType} or custom {@link GearTypeDef}. */
public record AssemblyRecipeDef(
        String id,
        String gearType,
        String label,
        String group,
        List<List<String>> requiredSlots,
        List<String> optionalParts,
        int outputCount
) {
    public AssemblyRecipeDef {
        gearType = gearType == null ? "" : gearType;
        label = label == null ? "" : label;
        group = group == null ? "" : group;
        List<List<String>> normReq = new ArrayList<>(requiredSlots == null ? 0 : requiredSlots.size());
        if (requiredSlots != null) {
            for (List<String> slot : requiredSlots) {
                List<String> normSlot = new ArrayList<>(slot.size());
                for (String s : slot) {
                    normSlot.add(normalizePartId(s));
                }
                normReq.add(List.copyOf(normSlot));
            }
        }
        requiredSlots = List.copyOf(normReq);
        List<String> normOpt = new ArrayList<>(optionalParts == null ? 0 : optionalParts.size());
        if (optionalParts != null) {
            for (String s : optionalParts) {
                normOpt.add(normalizePartId(s));
            }
        }
        optionalParts = List.copyOf(normOpt);
    }

    public static String normalizePartId(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        return id.contains(":") ? id : BarelyTinkered.MODID + ":" + id;
    }

    /** First part ID of each required slot (for ghosts, recipe viewers, and sample items). */
    public List<String> representativeRequiredParts() {
        List<String> out = new ArrayList<>(requiredSlots.size());
        for (List<String> slot : requiredSlots) {
            if (!slot.isEmpty()) {
                out.add(slot.get(0));
            }
        }
        return List.copyOf(out);
    }

    /** Exact multiset match: every input part fills one distinct required or optional slot, and all required slots are filled. */
    public boolean matches(List<GearInstanceData.PartInstance> parts) {
        if (parts == null) {
            return false;
        }
        int n = parts.size();
        int reqCount = requiredSlots.size();
        if (n < reqCount || n > reqCount + optionalParts.size()) {
            return false;
        }
        String[] partIds = new String[n];
        for (int i = 0; i < n; i++) {
            partIds[i] = normalizePartId(parts.get(i).partId());
        }
        boolean[] usedInput = new boolean[n];
        return matchRequired(partIds, usedInput, 0);
    }

    private boolean matchRequired(String[] partIds, boolean[] usedInput, int slotIdx) {
        if (slotIdx == requiredSlots.size()) {
            return matchOptionals(partIds, usedInput);
        }
        List<String> accepted = requiredSlots.get(slotIdx);
        for (int i = 0; i < partIds.length; i++) {
            if (usedInput[i] || !accepted.contains(partIds[i])) {
                continue;
            }
            usedInput[i] = true;
            if (matchRequired(partIds, usedInput, slotIdx + 1)) {
                return true;
            }
            usedInput[i] = false;
        }
        return false;
    }

    private boolean matchOptionals(String[] partIds, boolean[] usedInput) {
        boolean[] usedOpt = new boolean[optionalParts.size()];
        for (int i = 0; i < partIds.length; i++) {
            if (usedInput[i]) {
                continue;
            }
            String pid = partIds[i];
            boolean matched = false;
            for (int j = 0; j < optionalParts.size(); j++) {
                if (!usedOpt[j] && optionalParts.get(j).equals(pid)) {
                    usedOpt[j] = true;
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return false;
            }
        }
        return true;
    }
}
