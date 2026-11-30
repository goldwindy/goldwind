package com.example.mcai.llm;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.List;

public record AiReply(String reply, List<AiAction> actions) {

    public static AiReply fromResponse(String responseBody) {
        JsonObject root = JsonParser.parseString(responseBody).getAsJsonObject();
        JsonArray choices = root.getAsJsonArray("choices");
        if (choices == null || choices.isEmpty()) {
            return new AiReply("模型没有返回内容", List.of());
        }
        JsonObject message = choices.get(0).getAsJsonObject().getAsJsonObject("message");
        String content = message != null && message.has("content") && !message.get("content").isJsonNull()
            ? message.get("content").getAsString()
            : "";
        return fromContent(content);
    }

    public static AiReply fromContent(String content) {
        String json = extractJson(content);
        if (json == null) {
            return new AiReply(content == null || content.isBlank() ? "（空回复）" : content, List.of());
        }
        try {
            JsonObject object = JsonParser.parseString(json).getAsJsonObject();
            String reply = object.has("reply") ? object.get("reply").getAsString() : "";
            List<AiAction> actions = new ArrayList<>();
            if (object.has("actions") && object.get("actions").isJsonArray()) {
                for (JsonElement element : object.getAsJsonArray("actions")) {
                    if (element.isJsonObject()) {
                        actions.add(AiAction.from(element.getAsJsonObject()));
                    }
                }
            }
            return new AiReply(reply.isBlank() ? "（无回复文本）" : reply, actions);
        } catch (RuntimeException exception) {
            // 模型没按格式输出时，退化成纯文本回复，保证游戏内不崩
            return new AiReply(content, List.of());
        }
    }

    private static String extractJson(String content) {
        if (content == null) {
            return null;
        }
        String text = content.trim();
        int start = text.indexOf('{');
        int end = text.lastIndexOf('}');
        if (start < 0 || end <= start) {
            return null;
        }
        return text.substring(start, end + 1);
    }
}
