package com.itmecasey.barelytinkered;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Shared mod constants and runtime flags for Barely Tinkered. */
public final class BarelyTinkered {
    public static final String MODID = "barelytinkered";
    public static final String NAME = "Barely Tinkered";
    public static final Logger LOGGER = LoggerFactory.getLogger(NAME);
    public static final boolean DEV = Boolean.getBoolean("barelytinkered.dev");

    private BarelyTinkered() {}
}
