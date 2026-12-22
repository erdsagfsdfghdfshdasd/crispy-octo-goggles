package com.balancehud;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.minecraft.text.Text;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

public final class Commands {
    private Commands() {}

    private static int gameIndex(String id) {
        return switch (id.toLowerCase()) {
            case "paper", "pb", "1" -> 0;
            case "blackjack", "bj", "2" -> 1;
            case "noarrow", "arrow", "3" -> 2;
            default -> -1;
        };
    }

    private static int say(com.mojang.brigadier.context.CommandContext<FabricClientCommandSource> ctx, String s) {
        ctx.getSource().sendFeedback(Text.literal("[BalanceHUD] " + s));
        return 1;
    }

    public static void register(CommandDispatcher<FabricClientCommandSource> d) {
        d.register(literal("bhud")
                .executes(ctx -> {
                    BalanceHudClient.openNext = true;
                    return 1;
                })
                .then(literal("balance").then(argument("amount", StringArgumentType.word()).executes(ctx -> {
                    double v = Money.parse(StringArgumentType.getString(ctx, "amount"));
                    if (Double.isNaN(v)) return say(ctx, "Couldn't read that amount. Try 2.86B or 500M.");
                    Config c = Config.get();
                    c.balance = v;
                    c.save();
                    return say(ctx, "Balance set to " + Money.fmt(v));
                })))
                .then(literal("profit").then(literal("reset").executes(ctx -> {
                    Config c = Config.get();
                    c.profit = 0;
                    c.save();
                    return say(ctx, "Profit reset.");
                })))
                .then(literal("twitch")
                        .then(literal("off").executes(ctx -> {
                            TwitchClient.disconnect();
                            return say(ctx, "Twitch disconnected.");
                        }))
                        .then(argument("name", StringArgumentType.word()).executes(ctx -> {
                            Config c = Config.get();
                            c.twitch = StringArgumentType.getString(ctx, "name");
                            c.save();
                            TwitchClient.connect(c.twitch);
                            return say(ctx, "Connecting to Twitch chat of " + c.twitch + "...");
                        })))
                .then(literal("gw")
                        .then(literal("open").executes(ctx -> {
                            Giveaway.open = true;
                            return say(ctx, "Giveaway entries OPEN. Viewers type !their_ign");
                        }))
                        .then(literal("close").executes(ctx -> {
                            Giveaway.open = false;
                            return say(ctx, "Giveaway entries CLOSED (" + Giveaway.count() + " entries).");
                        }))
                        .then(literal("clear").executes(ctx -> {
                            Giveaway.clear();
                            return say(ctx, "Entries cleared.");
                        }))
                        .then(literal("pick").executes(ctx -> {
                            String w = Giveaway.pick();
                            if (w == null) return say(ctx, "No entries to pick from.");
                            return say(ctx, "Winner: " + w + " (copied to clipboard)");
                        })))
                .then(literal("game")
                        .then(argument("id", StringArgumentType.word())
                                .then(argument("min", StringArgumentType.word())
                                        .then(argument("max", StringArgumentType.word())
                                                .executes(ctx -> setGame(ctx, -1))
                                                .then(argument("mult", DoubleArgumentType.doubleArg(0.01))
                                                        .executes(ctx -> setGame(ctx, DoubleArgumentType.getDouble(ctx, "mult"))))))))
                .then(literal("pos")
                        .then(argument("x", IntegerArgumentType.integer(0))
                                .then(argument("y", IntegerArgumentType.integer(0)).executes(ctx -> {
                                    Config c = Config.get();
                                    c.hudX = IntegerArgumentType.getInteger(ctx, "x");
                                    c.hudY = IntegerArgumentType.getInteger(ctx, "y");
                                    c.save();
                                    return say(ctx, "HUD moved.");
                                }))))
                .then(literal("toggle").executes(ctx -> {
                    Config c = Config.get();
                    c.hudEnabled = !c.hudEnabled;
                    c.save();
                    return say(ctx, "HUD " + (c.hudEnabled ? "on" : "off"));
                }))
                .then(literal("test").executes(ctx -> {
                    Tracker.received("TestPlayer", 5_100_000, false);
                    Tracker.sent("OtherPlayer", 2_000_000, false);
                    return say(ctx, "Showing fake popups (balance and profit not changed).");
                })));
    }

    private static int setGame(com.mojang.brigadier.context.CommandContext<FabricClientCommandSource> ctx, double mult) {
        int i = gameIndex(StringArgumentType.getString(ctx, "id"));
        if (i < 0) return say(ctx, "Game must be paper, blackjack or noarrow.");
        double mn = Money.parse(StringArgumentType.getString(ctx, "min"));
        double mx = Money.parse(StringArgumentType.getString(ctx, "max"));
        if (Double.isNaN(mn) || Double.isNaN(mx)) return say(ctx, "Couldn't read min/max. Try 1M and 10M.");
        Config c = Config.get();
        Config.Game g = c.games.get(i);
        g.min = mn;
        g.max = mx;
        if (mult > 0) g.mult = mult;
        c.save();
        return say(ctx, g.name + ": " + Money.shortNum(mn) + " - " + Money.shortNum(mx) + ", payout " + Money.mult(g.mult));
    }
}
