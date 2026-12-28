package com.eka.connector;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

public final class MinecraftAIConnectorClient implements ClientModInitializer {
    private static final String BACKEND_URL = System.getProperty(
        "minecraftaiconnector.backendUrl",
        "http://127.0.0.1:8000/chat"
    );
    private static final String PROVIDER = System.getProperty(
        "minecraftaiconnector.provider",
        "openai"
    ).trim().toLowerCase();
    private static final String MODEL = System.getProperty(
        "minecraftaiconnector.model",
        ""
    ).trim();
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    @Override
    public void onInitializeClient() {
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
                            askBackend(message);
                            return 1;
                        })
                    )
            )
        );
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
            gameContext.addProperty("dimension", player.level().dimension().location().toString());
            gameContext.addProperty("x", player.getX());
            gameContext.addProperty("y", player.getY());
            gameContext.addProperty("z", player.getZ());
            gameContext.addProperty("health", player.getHealth());
            gameContext.addProperty("hunger", player.getFoodData().getFoodLevel());
            payload.add("game_context", gameContext);
        }

        CompletableFuture.supplyAsync(() -> {
            try {
                HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(BACKEND_URL))
                    .timeout(Duration.ofSeconds(130))
                    .header("Content-Type", "application/json")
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
