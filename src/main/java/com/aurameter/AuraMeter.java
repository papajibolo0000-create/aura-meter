package com.aurameter;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;

public class AuraMeter implements ModInitializer {
    public static final String MOD_ID = "aurameter";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.playS2C().register(AuraPayload.TYPE, AuraPayload.CODEC);
        AuraManager.init();
        AuraCommands.register();
    }
}
