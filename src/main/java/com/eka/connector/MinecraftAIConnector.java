package com.eka.connector;

import net.fabricmc.api.ModInitializer;

public final class MinecraftAIConnector implements ModInitializer {
    public static final String MOD_ID = "minecraft_ai_connector";

    @Override
    public void onInitialize() {
        // Client-side /ai command is registered by MinecraftAIConnectorClient.
    }
}
