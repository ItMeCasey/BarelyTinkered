package com.itmecasey.barelytinkered.core;

/** Material or part trait entry with stackable level. */
public record TraitInstance(String id, int level) {
    public TraitInstance {
        if (level < 1) {
            level = 1;
        }
    }
}
