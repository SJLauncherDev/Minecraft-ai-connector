package com.eka.connector;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** Persistent opt-in controls for data sent from the Minecraft client. */
final class PrivacySettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("minecraft-ai-connector-privacy.json");

    boolean memorySync = false;
    boolean inventorySync = false;
    boolean coordinatesSync = false;
    boolean gameHistorySync = false;

    static PrivacySettings load() {
        try {
            if (Files.exists(FILE)) {
                PrivacySettings loaded = GSON.fromJson(Files.readString(FILE), PrivacySettings.class);
                if (loaded != null) return loaded;
            }
        } catch (Exception ignored) {
            // Fail closed: malformed or unreadable settings must not enable data sharing.
        }
        PrivacySettings settings = new PrivacySettings();
        settings.save();
        return settings;
    }

    synchronized void set(String key, boolean enabled) {
        switch (key) {
            case "memory" -> memorySync = enabled;
            case "inventory" -> inventorySync = enabled;
            case "coordinates" -> coordinatesSync = enabled;
            case "history" -> gameHistorySync = enabled;
            default -> throw new IllegalArgumentException("Unknown privacy setting");
        }
        save();
    }

    synchronized void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException ignored) {
            // If persistence fails, the in-memory value remains conservative.
        }
    }

    String describe() {
        return "[Minecraft AI Privacy] memory=" + memorySync + ", inventory=" + inventorySync
            + ", coordinates=" + coordinatesSync + ", history=" + gameHistorySync
            + ". Config: " + FILE.getFileName();
    }
}
