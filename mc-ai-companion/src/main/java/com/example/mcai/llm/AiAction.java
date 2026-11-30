package com.example.mcai.llm;

import com.google.gson.JsonObject;

public record AiAction(String type, JsonObject args) {

    public static AiAction from(JsonObject object) {
        String type = object.has("type") ? object.get("type").getAsString() : "unknown";
        JsonObject args = object.deepCopy();
        args.remove("type");
        return new AiAction(type, args);
    }

    public String string(String key, String fallback) {
        return args.has(key) && !args.get(key).isJsonNull()
            ? args.get(key).getAsString()
            : fallback;
    }

    public int integer(String key, int fallback) {
        try {
            return args.has(key) ? args.get(key).getAsInt() : fallback;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    public double number(String key, double fallback) {
        try {
            return args.has(key) ? args.get(key).getAsDouble() : fallback;
        } catch (RuntimeException exception) {
            return fallback;
        }
    }
}
