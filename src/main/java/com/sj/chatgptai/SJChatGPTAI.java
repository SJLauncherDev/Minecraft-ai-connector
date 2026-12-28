package com.sj.chatgptai;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;

public final class SJChatGPTAI implements ModInitializer {
    public static final String MOD_ID = "sjchatgptai";

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(
                Commands.literal("ai")
                    .then(Commands.argument("message", StringArgumentType.greedyString())
                        .executes(context -> {
                            String message = StringArgumentType.getString(context, "message");
                            context.getSource().sendSuccess(
                                () -> Component.literal(
                                    "[SJ AI] Message received. ChatGPT connection is the next development step."
                                ),
                                false
                            );
                            return 1;
                        })
                    )
            )
        );
    }
}
