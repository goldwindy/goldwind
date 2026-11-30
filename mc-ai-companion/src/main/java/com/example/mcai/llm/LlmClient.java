package com.example.mcai.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.server.network.ServerPlayerEntity;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;

public final class LlmClient {
    private static final HttpClient HTTP = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(10))
        .build();

    private static final String API_KEY = System.getenv().getOrDefault("AIMOD_API_KEY", "");
    private static final String ENDPOINT = System.getenv().getOrDefault(
        "AIMOD_ENDPOINT", "https://api.deepseek.com/chat/completions");
    private static final String MODEL = System.getenv().getOrDefault("AIMOD_MODEL", "deepseek-chat");

    private static final String SYSTEM_PROMPT = """
        你是 Minecraft 中的 AI 助手。只能输出一个 JSON 对象，不要输出 markdown 代码块。
        格式：{"reply":"给玩家看的中文回复","actions":[{"type":"give","item":"minecraft:bread","count":5}]}
        可用动作（白名单）：
        - give: item 是物品 ID，count 为 1-64
        - teleport: x, y, z 是坐标
        - time: value 为 0-24000
        - message: text 是文本
        没有动作时 actions 写成空数组。回复简短，不要编造不存在的物品 ID。
        """;

    private LlmClient() {
    }

    public static CompletableFuture<AiReply> chat(ServerPlayerEntity player, String message) {
        if (API_KEY.isBlank()) {
            return CompletableFuture.failedFuture(
                new IllegalStateException("未设置环境变量 AIMOD_API_KEY"));
        }

        JsonArray messages = new JsonArray();
        messages.add(message("system", SYSTEM_PROMPT + "\n当前玩家: " + player.getName().getString()));
        messages.add(message("user", message));

        JsonObject body = new JsonObject();
        body.addProperty("model", MODEL);
        body.addProperty("temperature", 0.2);
        body.add("messages", messages);

        HttpRequest request = HttpRequest.newBuilder(URI.create(ENDPOINT))
            .timeout(Duration.ofSeconds(30))
            .header("Authorization", "Bearer " + API_KEY)
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body.toString()))
            .build();

        return HTTP.sendAsync(request, HttpResponse.BodyHandlers.ofString())
            .thenApply(response -> {
                if (response.statusCode() / 100 != 2) {
                    throw new IllegalStateException(
                        "HTTP " + response.statusCode() + ": " + response.body());
                }
                return AiReply.fromResponse(response.body());
            });
    }

    private static JsonObject message(String role, String content) {
        JsonObject object = new JsonObject();
        object.addProperty("role", role);
        object.addProperty("content", content);
        return object;
    }
}
