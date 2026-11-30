package com.example.mcai.action;

import com.example.mcai.llm.AiAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public final class ActionExecutor {
    private ActionExecutor() {
    }

    public static void run(MinecraftServer server, ServerPlayerEntity player,
                           AiAction action, ServerCommandSource source) {
        try {
            switch (action.type()) {
                case "give" -> give(player, action, source);
                case "teleport" -> teleport(player, action, source);
                case "time" -> time(server, action, source);
                case "message" -> player.sendMessage(
                    Text.literal(action.string("text", "")), false);
                default -> player.sendMessage(
                    Text.literal("[AI] 已忽略未知动作: " + action.type()), false);
            }
        } catch (RuntimeException exception) {
            player.sendMessage(
                Text.literal("[AI] 动作执行失败: " + exception.getMessage()), false);
        }
    }

    private static void give(ServerPlayerEntity player, AiAction action, ServerCommandSource source) {
        if (!source.hasPermissionLevel(2)) {
            player.sendMessage(Text.literal("[AI] 没有权限执行 give"), false);
            return;
        }
        Identifier id = Identifier.tryParse(action.string("item", ""));
        Item item = id == null ? Items.AIR : Registries.ITEM.get(id);
        if (item == Items.AIR) {
            player.sendMessage(Text.literal("[AI] 未知物品: " + action.string("item", "")), false);
            return;
        }
        int count = MathHelper.clamp(action.integer("count", 1), 1, 64);
        ItemStack stack = new ItemStack(item, count);
        if (!player.getInventory().insertStack(stack)) {
            player.dropItem(stack, false);
        }
        player.sendMessage(
            Text.literal("[AI] 已给予 " + count + " 个 " + item.getName().getString()), false);
    }

    private static void teleport(ServerPlayerEntity player, AiAction action, ServerCommandSource source) {
        if (!source.hasPermissionLevel(2)) {
            player.sendMessage(Text.literal("[AI] 没有权限执行 teleport"), false);
            return;
        }
        double x = action.number("x", player.getX());
        double y = MathHelper.clamp(action.number("y", player.getY()), -64.0, 320.0);
        double z = action.number("z", player.getZ());
        if (Math.abs(x) > 3.0E7 || Math.abs(z) > 3.0E7) {
            player.sendMessage(Text.literal("[AI] 坐标超出范围"), false);
            return;
        }
        ServerWorld world = (ServerWorld) player.getWorld();
        player.teleport(world, x, y, z, player.getYaw(), player.getPitch());
        player.sendMessage(Text.literal(
            String.format("[AI] 已传送到 %.1f, %.1f, %.1f", x, y, z)), false);
    }

    private static void time(MinecraftServer server, AiAction action, ServerCommandSource source) {
        if (!source.hasPermissionLevel(2)) {
            source.sendError(Text.literal("[AI] 没有权限执行 time"));
            return;
        }
        long value = MathHelper.clamp(action.integer("value", 6000), 0, 24000);
        server.getOverworld().setTimeOfDay(value);
        source.sendFeedback(() -> Text.literal("[AI] 时间已设为 " + value), false);
    }
}
