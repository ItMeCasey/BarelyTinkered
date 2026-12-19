package com.itmecasey.barelytinkered.api;

/**
 * Payload delivered to {@link BarelyTinkeredRegistry#onEvent} listeners.
 * Fields that do not apply to an event are empty strings or {@code null}.
 */
public record TinkerEvent(
        TinkerEventType type,
        Object player,
        String playerName,
        Object stack,
        String station,
        String partId,
        String materialId,
        String augmentId,
        String gearType
) {
    public TinkerEvent {
        playerName = playerName == null ? "" : playerName;
        station = station == null ? "" : station;
        partId = partId == null ? "" : partId;
        materialId = materialId == null ? "" : materialId;
        augmentId = augmentId == null ? "" : augmentId;
        gearType = gearType == null ? "" : gearType;
    }
}
