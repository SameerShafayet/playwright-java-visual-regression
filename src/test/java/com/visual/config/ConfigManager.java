package com.visual.config;

import org.aeonbits.owner.ConfigCache;

public final class ConfigManager {
    private ConfigManager() {}

    public static FrameworkConfig get() {
        return ConfigCache.getOrCreate(FrameworkConfig.class);
    }
}
