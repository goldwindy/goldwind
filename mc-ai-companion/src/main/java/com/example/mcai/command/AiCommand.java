package com.example.mcai.command;

import com.example.mcai.action.ActionExecutor;
import com.example.mcai.llm.LlmClient;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class AiCommand {
    private AiCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(CommandManager.literal("ai")
                .then(CommandManager.argument("text", StringArgumentType.greedyString())
                    .executes(context -> run(context.getSource(), StringArgumentType.getString(context, "text"))))));
    }

    private static int run(ServerCommandSource source, String message) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(Text.literal("该命令只能由玩家执行"));
            return 0;
        }

        source.sendFeedback(() -> Text.literal("AI 正在思考…"), false);

        LlmClient.chat(player, message).whenComplete((reply, error) ->
            source.getServer().execute(() -> {
                if (error != null) {
                    player.sendMessage(Text.literal("[AI] 请求失败: " + rootMessage(error)), false);
                    return;
                }
                player.sendMessage(Text.literal("[AI] " + reply.reply()), false);
                reply.actions().forEach(action ->
                    ActionExecutor.run(source.getServer(), player, action, source));
            }));
        return 1;
    }

    private static String rootMessage(Throwable error) {
        Throwable cause = error;
        while (cause.getCause() != null) {
            cause = cause.getCause();
        }
        return cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage();
    }
}
