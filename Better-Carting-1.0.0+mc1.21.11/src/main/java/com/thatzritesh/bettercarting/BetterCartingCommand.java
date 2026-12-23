package com.thatzritesh.bettercarting;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public class BetterCartingCommand {
    static void register() {
        ClientCommandRegistrationCallback.EVENT.register((d, access) -> {
            d.register(tree("bettercarting"));
            d.register(tree("bc"));
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> tree(String name) {
        return literal(name)
                .executes(c -> status(c.getSource()))
                .then(literal("status").executes(c -> status(c.getSource())))
                .then(toggle("toggle", "Enabled", () -> Config.enabled = !Config.enabled))
                .then(toggle("messages", "Status Messages", () -> Config.messages = !Config.messages))
                .then(toggle("bow", "Bow Carting", () -> Config.bow = !Config.bow))
                .then(toggle("autorelease", "Auto Release", () -> Config.autoRelease = !Config.autoRelease))
                .then(toggle("crossbow", "Crossbow Carting", () -> Config.crossbow = !Config.crossbow))
                .then(toggle("aiminterrupt", "Aim Interruption", () -> Config.aimInterrupt = !Config.aimInterrupt))
                .then(toggle("hotbarinterrupt", "Hotbar Interruption",
                        () -> Config.hotbarInterrupt = !Config.hotbarInterrupt))
                .then(number("bowdelay", "Bow Place Delay (ticks)", 0, 5, v -> Config.bowDelay = v))
                .then(number("crossdelay", "Crossbow Place Delay (ticks)", 0, 5, v -> Config.crossDelay = v))
                .then(number("delay", "Place Delay (ticks)", 0, 5, v -> Config.bowDelay = Config.crossDelay = v))
                .then(number("releaseticks", "Release Ticks", 4, 20, v -> Config.releaseTicks = v))
                .then(number("aimspeed", "Aim Speed", 10, 100, v -> Config.aimSpeed = v))
                .then(literal("smoothing").then(argument("v", FloatArgumentType.floatArg(0.05f, 1f)).executes(c -> {
                    Config.smoothing = FloatArgumentType.getFloat(c, "v") * Config.MAX_SMOOTHING;
                    Config.save();
                    return feedback(c.getSource(), "Smoothing", Math.round(Config.smoothing / Config.MAX_SMOOTHING * 100) + "%");
                })))
                .then(literal("menu").executes(c -> {
                    BetterCarting.openMenu = true; // opens next tick, after chat closes
                    return 1;
                }));
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> toggle(String name, String label,
                                                                           BooleanSupplier flip) {
        return literal(name).executes(c -> {
            boolean on = flip.getAsBoolean();
            Config.save();
            MutableComponent line = Component.literal("[Better Carting] " + label + ": ")
                    .append(Component.literal(on ? "ON" : "OFF")
                            .withStyle(on ? ChatFormatting.GREEN : ChatFormatting.RED));
            c.getSource().sendFeedback(line.withStyle(st -> st
                    .withClickEvent(new ClickEvent.RunCommand("/bettercarting " + name))
                    .withHoverEvent(hover("Click to turn " + (on ? "OFF" : "ON")))));
            return 1;
        });
    }

    private static LiteralArgumentBuilder<FabricClientCommandSource> number(String name, String label,
                                                                           int min, int max, IntConsumer set) {
        return literal(name).then(argument("v", IntegerArgumentType.integer(min, max)).executes(c -> {
            int v = IntegerArgumentType.getInteger(c, "v");
            set.accept(v);
            Config.save();
            return feedback(c.getSource(), label, "" + v);
        }));
    }

    private static int feedback(FabricClientCommandSource source, String label, String value) {
        source.sendFeedback(Component.literal("[Better Carting] " + label + ": ")
                .append(Component.literal(value).withStyle(ChatFormatting.AQUA)));
        return 1;
    }

    private static int status(FabricClientCommandSource source) {
        source.sendFeedback(Component.literal("\u00a76\u00a7l\u2501\u2501\u2501 Better Carting Status \u2501\u2501\u2501"));
        source.sendFeedback(Component.literal("\u00a77Click any toggle to flip it  \u2022  ")
                .append(Component.literal("\u00a7e[Open Menu]").withStyle(st -> st
                        .withClickEvent(new ClickEvent.RunCommand("/bettercarting menu"))
                        .withHoverEvent(hover("Open mod config screen")))));
        header(source, "General");
        source.sendFeedback(button("Enabled", Config.enabled, "toggle"));
        source.sendFeedback(button("Status Messages", Config.messages, "messages"));
        header(source, "Bow");
        source.sendFeedback(button("Bow Carting", Config.bow, "bow"));
        source.sendFeedback(value("Place Delay (ticks)", "" + Config.bowDelay, "bowdelay"));
        source.sendFeedback(button("Auto Release", Config.autoRelease, "autorelease"));
        source.sendFeedback(value("Release Ticks", "" + Config.releaseTicks, "releaseticks"));
        header(source, "Crossbow");
        source.sendFeedback(button("Crossbow Carting", Config.crossbow, "crossbow"));
        source.sendFeedback(value("Place Delay (ticks)", "" + Config.crossDelay, "crossdelay"));
        header(source, "Aiming");
        source.sendFeedback(value("Aim Speed", "" + Config.aimSpeed, "aimspeed"));
        source.sendFeedback(value("Smoothing", Math.round(Config.smoothing / Config.MAX_SMOOTHING * 100) + "%", "smoothing"));
        header(source, "Interruption");
        source.sendFeedback(button("Aim Interruption", Config.aimInterrupt, "aiminterrupt"));
        source.sendFeedback(button("Hotbar Interruption", Config.hotbarInterrupt, "hotbarinterrupt"));
        source.sendFeedback(Component.literal("\u00a76\u00a7l" + "\u2501".repeat(28)));
        return 1;
    }

    private static void header(FabricClientCommandSource source, String name) {
        source.sendFeedback(Component.literal(name).withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
    }

    private static HoverEvent hover(String text) {
        return new HoverEvent.ShowText(Component.literal(text));
    }

    /** A status line with a clickable ON/OFF. */
    private static Component button(String label, boolean on, String sub) {
        MutableComponent state = Component.literal(on ? " [ON]" : " [OFF]").withStyle(style -> style
                .withColor(on ? ChatFormatting.GREEN : ChatFormatting.RED)
                .withClickEvent(new ClickEvent.RunCommand("/bettercarting " + sub))
                .withHoverEvent(hover("Click to turn " + (on ? "OFF" : "ON"))));
        return Component.literal("  " + label + ":").withStyle(ChatFormatting.WHITE).append(state);
    }

    /** A number line: click to put the command in chat, then type the new value. */
    private static Component value(String label, String current, String sub) {
        MutableComponent number = Component.literal(current).withStyle(style -> style
                .withColor(ChatFormatting.AQUA)
                .withClickEvent(new ClickEvent.SuggestCommand("/bettercarting " + sub + " "))
                .withHoverEvent(hover(sub.equals("smoothing") ? "Click to change (0.05 to 1)" : "Click to change")));
        return Component.literal("  " + label + ": ").withStyle(ChatFormatting.WHITE).append(number);
    }
}
