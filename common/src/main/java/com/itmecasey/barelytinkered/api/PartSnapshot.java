package com.itmecasey.barelytinkered.api;

/**
 * Immutable reference to a modular part and the material it is made from.
 */
public record PartSnapshot(String partId, String materialId) {
}
