package com.eka.connector;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonArray;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.CommandNode;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class MinecraftAIConnectorClient implements ClientModInitializer {
    private static final String BACKEND_URL = System.getProperty(
        "minecraftaiconnector.backendUrl",
        "http://127.0.0.1:8000/chat"
    );
    private static final String MEMORY_URL = System.getProperty(
        "minecraftaiconnector.memoryUrl",
        "http://127.0.0.1:8000/memory/snapshot"
    );
    private static final String MEMORY_TOKEN = System.getProperty(
        "minecraftaiconnector.memoryToken",
        ""
    ).trim();
    private static final String BACKEND_TOKEN = System.getProperty(
        "minecraftaiconnector.backendToken",
        ""
    ).trim();
    private static final String PROVIDER = System.getProperty(
        "minecraftaiconnector.provider",
        "openai"
    ).trim().toLowerCase();
    private static final String MODEL = System.getProperty(
        "minecraftaiconnector.model",
        ""
    ).trim();
    private static final PrivacySettings PRIVACY = PrivacySettings.load();
    private static String lastInventorySnapshotKey = "";
    private static long lastInventorySnapshotTick = Long.MIN_VALUE;
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!PRIVACY.memorySync || (!PRIVACY.inventorySync && !PRIVACY.coordinatesSync && !PRIVACY.gameHistorySync)\n                || MEMORY_TOKEN.isEmpty() || client.player == null || client.level == null) {
                lastInventorySnapshotKey = "";
                lastInventorySnapshotTick = Long.MIN_VALUE;
                return;
            }
            Player player = client.player;
            String playerUuid = player.getUUID().toString();
            String worldId = resolveWorldId(client);
            String playerName = player.getName().getString();
            JsonArray inventory = PRIVACY.inventorySync ? captureInventory(player) : new JsonArray();
            JsonObject gameContext = PRIVACY.gameHistorySync ? captureGameContext(player, client) : new JsonObject();
            if (PRIVACY.coordinatesSync) {
                gameContext.addProperty("x", player.getX());
                gameContext.addProperty("y", player.getY());
                gameContext.addProperty("z", player.getZ());
            }
            String snapshotKey = playerUuid + "|" + worldId + "|" + inventory + "|" + gameContext;
            long currentTick = client.level.getGameTime();
            boolean inventoryChanged = !snapshotKey.equals(lastInventorySnapshotKey);
            boolean refreshDue = lastInventorySnapshotTick == Long.MIN_VALUE
                || currentTick - lastInventorySnapshotTick >= 200;
            if (inventoryChanged || refreshDue) {
                lastInventorySnapshotKey = snapshotKey;
                lastInventorySnapshotTick = currentTick;
                sendInventorySnapshot(playerUuid, worldId, playerName, inventory,
                    captureGameContext(player, client), captureCommandTree(client));
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(
                ClientCommandManager.literal("aiprivacy")
                    .executes(context -> {
                        context.getSource().sendFeedback(Component.literal(PRIVACY.describe()));
                        return 1;
                    })
                    .then(ClientCommandManager.literal("memory")
                        .then(ClientCommandManager.literal("on").executes(context -> {
                            PRIVACY.set("memory", true);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Memory sync enabled."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(context -> {
                            PRIVACY.set("memory", false);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Memory sync disabled."));
                            return 1;
                        })))
                    .then(ClientCommandManager.literal("inventory")
                        .then(ClientCommandManager.literal("on").executes(context -> {
                            PRIVACY.set("inventory", true);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Inventory sync enabled."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(context -> {
                            PRIVACY.set("inventory", false);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Inventory sync disabled."));
                            return 1;
                        })))
                    .then(ClientCommandManager.literal("coordinates")
                        .then(ClientCommandManager.literal("on").executes(context -> {
                            PRIVACY.set("coordinates", true);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Coordinate sync enabled."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(context -> {
                            PRIVACY.set("coordinates", false);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Coordinate sync disabled."));
                            return 1;
                        })))
                    .then(ClientCommandManager.literal("history")
                        .then(ClientCommandManager.literal("on").executes(context -> {
                            PRIVACY.set("history", true);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Game history sync enabled."));
                            return 1;
                        }))
                        .then(ClientCommandManager.literal("off").executes(context -> {
                            PRIVACY.set("history", false);
                            context.getSource().sendFeedback(Component.literal("[Minecraft AI] Game history sync disabled."));
                            return 1;
                        })))
            )
        );
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
            dispatcher.register(
                ClientCommandManager.literal("ai")
                    .then(ClientCommandManager.argument("message", StringArgumentType.greedyString())
                        .executes(context -> {
                            String message = StringArgumentType.getString(context, "message").trim();
                            if (message.isEmpty()) {
                                context.getSource().sendFeedback(Component.literal("[Minecraft AI] Please enter a message."));
                                return 0;
                            }

                            context.getSource().sendFeedback(
                                Component.literal("[Minecraft AI] Thinking (" + PROVIDER + ")...")
                            );
                            if (message.equalsIgnoreCase("privacy")) {\n                                context.getSource().sendFeedback(Component.literal(PRIVACY.describe()));\n                                return 1;\n                            }\n                            askBackend(message);
                            return 1;
                        })
                    )
            )
        );
    }

    private static String resolveWorldId(Minecraft client) {
        String dimension = client.level.dimension().toString();
        if (client.getSingleplayerServer() != null) {
            return client.getSingleplayerServer().getWorldData().getLevelName() + "|" + dimension;
        }
        if (client.getCurrentServer() != null) {
            return client.getCurrentServer().ip + "|" + dimension;
        }
        return "unknown|" + dimension;
    }

    private static JsonObject captureCommandTree(Minecraft client) {
        JsonObject tree = new JsonObject();
        JsonArray children = new JsonArray();
        tree.add("children", children);
        if (client.getConnection() == null) {
            return tree;
        }
        int[] count = new int[] {0};
        for (CommandNode<?> node : client.getConnection().getCommands().getRoot().getChildren()) {
            JsonObject encoded = encodeCommandNode(node, 0, count);
            if (encoded != null) {
                children.add(encoded);
            }
            if (count[0] >= 1500) {
                break;
            }
        }
        return tree;
    }

    private static JsonObject encodeCommandNode(CommandNode<?> node, int depth, int[] count) {
        if (node == null || depth > 12 || count[0] >= 1500) {
            return null;
        }
        count[0]++;
        JsonObject encoded = new JsonObject();
        encoded.addProperty("name", node.getName());
        encoded.addProperty("executable", node.getCommand() != null);
        JsonArray children = new JsonArray();
        encoded.add("children", children);
        for (CommandNode<?> child : node.getChildren()) {
            JsonObject nested = encodeCommandNode(child, depth + 1, count);
            if (nested != null) {
                children.add(nested);
            }
            if (count[0] >= 1500) {
                break;
            }
        }
        return encoded;
    }

    private static JsonArray captureInventory(Player player) {
        JsonArray inventory = new JsonArray();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.isEmpty()) {
                continue;
            }
            JsonObject item = new JsonObject();
            item.addProperty("item_id", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
            item.addProperty("count", stack.getCount());
            item.addProperty("slot", slot);
            inventory.add(item);
        }
        return inventory;
    }

    private static JsonObject captureGameContext(Player player, Minecraft client) {
        JsonObject context = new JsonObject();
        context.addProperty("dimension", client.level.dimension().toString());
        context.addProperty("x", player.getX());
        context.addProperty("y", player.getY());
        context.addProperty("z", player.getZ());
        context.addProperty("health", player.getHealth());
        context.addProperty("hunger", player.getFoodData().getFoodLevel());
        context.addProperty("experience_level", player.experienceLevel);
        return context;
    }

    private static void sendInventorySnapshot(
        String playerUuid, String worldId, String playerName, JsonArray inventory,
        JsonObject gameContext, JsonObject commandTree
    ) {
        if (MEMORY_TOKEN.isEmpty()) {
            return;
        }
        JsonObject snapshot = new JsonObject();
        snapshot.addProperty("player_uuid", playerUuid);
        snapshot.addProperty("player_name", playerName);
        snapshot.addProperty("world_id", worldId);
        snapshot.add("inventory", inventory);
        snapshot.add("game_context", gameContext);
        if (PRIVACY.gameHistorySync && commandTree != null && commandTree.has("children")
            && commandTree.getAsJsonArray("children").size() > 0) {
            snapshot.add("command_tree", commandTree);
        }
        CompletableFuture.runAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(MEMORY_URL))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + MEMORY_TOKEN)
                    .POST(HttpRequest.BodyPublishers.ofString(snapshot.toString()))
                    .build();
                HTTP.send(request, HttpResponse.BodyHandlers.discarding());
            } catch (Exception ignored) {
                // Memory sync is best-effort; never interrupt Minecraft gameplay.
            }
        });
    }

    private static void askBackend(String message) {
        JsonObject payload = new JsonObject();
        payload.addProperty("message", message);
        payload.addProperty("provider", PROVIDER);
        if (!MODEL.isEmpty()) {
            payload.addProperty("model", MODEL);
        }

        Minecraft minecraft = Minecraft.getInstance();
        Player player = minecraft.player;
        if (player != null && minecraft.level != null) {
            JsonObject gameContext = new JsonObject();
            String playerUuid = player.getUUID().toString();
            String playerName = player.getName().getString();
            String worldId = resolveWorldId(minecraft);
            gameContext.addProperty("player_name", playerName);
            gameContext.addProperty("player_uuid", playerUuid);
            gameContext.addProperty("world_id", worldId);
            gameContext.addProperty("dimension", worldId);
            gameContext.addProperty("x", player.getX());
            gameContext.addProperty("y", player.getY());
            gameContext.addProperty("z", player.getZ());
            gameContext.addProperty("health", player.getHealth());
            gameContext.addProperty("hunger", player.getFoodData().getFoodLevel());
            payload.add("game_context", gameContext);
            JsonArray inventory = captureInventory(player);
            payload.add("inventory", inventory);
            sendInventorySnapshot(playerUuid, worldId, playerName, inventory,
                captureGameContext(player, minecraft), captureCommandTree(minecraft));
        }

        CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BACKEND_URL))
                    .timeout(Duration.ofSeconds(130))
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + BACKEND_TOKEN)
                    .POST(HttpRequest.BodyPublishers.ofString(payload.toString()))
                    .build();

                HttpResponse<String> response = HTTP.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
                );

                if (response.statusCode() < 200 || response.statusCode() >= 300) {
                    throw new IllegalStateException("Backend returned HTTP " + response.statusCode());
                }

                JsonObject body = JsonParser.parseString(response.body()).getAsJsonObject();
                return body.has("reply")
                    ? body.get("reply").getAsString()
                    : "The backend returned an empty response.";
            } catch (Exception exception) {
                throw new RuntimeException(exception.getMessage(), exception);
            }
        }).whenComplete((reply, error) -> Minecraft.getInstance().execute(() -> {
            Minecraft currentMinecraft = Minecraft.getInstance();
            if (currentMinecraft.player == null) {
                return;
            }

            if (error != null) {
                Throwable cause = error.getCause() != null ? error.getCause() : error;
                currentMinecraft.player.displayClientMessage(
                    Component.literal("[Minecraft AI] Connection failed: " + cause.getMessage()),
                    false
                );
            } else {
                currentMinecraft.player.displayClientMessage(
                    Component.literal("[Minecraft AI] " + reply),
                    false
                );
            }
        }));
    }
}
