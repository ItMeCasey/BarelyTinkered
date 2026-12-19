package com.itmecasey.barelytinkered.api;

import java.util.function.Consumer;

/**
 * Registration surface passed to {@link BarelyTinkeredPlugin#register(BarelyTinkeredRegistry)} and returned by {@link BarelyTinkeredApi#registry()}.
 */
public interface BarelyTinkeredRegistry {
    String registerMaterial(MaterialBuilder builder);
    String registerMaterialJson(String json);

    String registerPart(PartBuilder builder);
    String registerPartJson(String json);

    String registerGearType(GearTypeBuilder builder);
    String registerGearTypeJson(String json);

    String registerAssembly(AssemblyBuilder builder);
    String registerAssemblyJson(String json);

    String registerAugment(AugmentBuilder builder);
    String registerAugmentJson(String json);

    String registerAlloy(AlloyBuilder builder);
    String registerAlloyJson(String json);

    boolean removeMaterial(String id);
    boolean removePart(String id);
    boolean removeGearType(String id);
    boolean removeAssembly(String id);
    boolean removeAugment(String id);
    boolean removeAlloy(String id);

    void onTrait(String traitId, HookType hook, Consumer<HookContext> listener);
    void onAugment(String augmentId, HookType hook, Consumer<HookContext> listener);
    void onEvent(TinkerEventType type, Consumer<TinkerEvent> listener);
}
