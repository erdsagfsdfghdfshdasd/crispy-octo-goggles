package com.balancehud;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderTickCounter;

import java.util.List;

public final class HudRenderer implements HudElement {
    private static final int NAVY = 0xFF143A28;
    private static final int SNOW = 0xFFEAF4FF;
    private static final int LABEL = 0xFF8FA6D6;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int GREEN = 0xFF3EE07A;
    private static final int RED = 0xFFFF5A5A;
    private static final int GOLD = 0xFFFFD866;
    private static final int GRAY = 0xFFB8C2DD;

    private int cardW = 128;

    @Override
    public void render(DrawContext ctx, RenderTickCounter tick) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.get();
        if (!c.hudEnabled || mc.options.hudHidden || mc.player == null) return;
        TextRenderer tr = mc.textRenderer;

        int x = c.hudX;
        int y = c.hudY;
        y = balance(ctx, tr, x, y, c) + 6;
        if (c.showProfit) y = profit(ctx, tr, x, y, c) + 6;
        if (c.showGames) y = games(ctx, tr, x, y, c) + 6;
        y = feed(ctx, tr, x, y, c) + 2;
        if (Giveaway.open || !Giveaway.winner.isEmpty()) giveaway(ctx, tr, x, y + 4);
    }

    // ---------- helpers ----------

    private static void roundRect(DrawContext ctx, int x, int y, int w, int h, int color) {
        ctx.fill(x + 3, y, x + w - 3, y + h, color);
        ctx.fill(x + 1, y + 1, x + w - 1, y + h - 1, color);
        ctx.fill(x, y + 3, x + w, y + h - 3, color);
    }

    private static void scaled(DrawContext ctx, TextRenderer tr, String text, float x, float y, float scale, int color, boolean shadow) {
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(tr, text, 0, 0, color, shadow);
        ctx.getMatrices().popMatrix();
    }

    private static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    // ---------- panels ----------

    private int balance(DrawContext ctx, TextRenderer tr, int x, int y, Config c) {
        String amount = Money.shortNum1(c.balance);
        float as = 1.6f;
        int aw = (int) (tr.getWidth(amount) * as);
        int iw = (int) (tr.getWidth("$") * 2.0f);
        int w = 8 + iw + 7 + aw + 10;
        int h = 22;
        cardW = Math.max(w, 90);

        roundRect(ctx, x, y, w, h, 0xFF2A6B4A);
        roundRect(ctx, x + 1, y + 1, w - 2, h - 2, NAVY);

        scaled(ctx, tr, "$", x + 8, y + 4, 2.0f, 0xFF2EE066, true);
        scaled(ctx, tr, amount, x + 8 + iw + 7, y + 7, as, WHITE, true);
        return y + h;
    }

    private int profit(DrawContext ctx, TextRenderer tr, int x, int y, Config c) {
        int h = 26;
        roundRect(ctx, x, y, cardW, h, NAVY);
        boolean up = c.profit >= 0;
        String v = (up ? "+" : "-") + Money.fmt(Math.abs(c.profit));
        scaled(ctx, tr, up ? "PROFIT  (UP)" : "PROFIT  (DOWN)", x + 8, y + 5, 0.7f, LABEL, false);
        scaled(ctx, tr, v, x + 8, y + 13, 1.15f, up ? GREEN : RED, true);
        return y + h;
    }

    private int games(DrawContext ctx, TextRenderer tr, int x, int y, Config c) {
        int rows = 0;
        int w = cardW;
        for (Config.Game g : c.games) {
            if (!g.enabled) continue;
            rows++;
            String left = g.name + (g.tag.isEmpty() ? "" : "  " + g.tag);
            String right = Money.shortNum(g.min) + " - " + Money.shortNum(g.max);
            w = Math.max(w, tr.getWidth(left) + tr.getWidth(right) + 26);
        }
        if (rows == 0) return y;
        int h = 16 + rows * 11;
        roundRect(ctx, x, y, w, h, NAVY);
        scaled(ctx, tr, "GAMES  (MIN - MAX)", x + 8, y + 4, 0.7f, LABEL, false);
        int ry = y + 14;
        for (Config.Game g : c.games) {
            if (!g.enabled) continue;
            ctx.drawText(tr, g.name, x + 8, ry, WHITE, false);
            if (!g.tag.isEmpty()) ctx.drawText(tr, g.tag, x + 8 + tr.getWidth(g.name) + 6, ry, GOLD, false);
            String right = Money.shortNum(g.min) + " - " + Money.shortNum(g.max);
            ctx.drawText(tr, right, x + w - 8 - tr.getWidth(right), ry, GRAY, false);
            ry += 11;
        }
        return y + h;
    }

    private int feed(DrawContext ctx, TextRenderer tr, int x, int y, Config c) {
        long now = System.currentTimeMillis();
        long life = c.feedSeconds * 1000L;
        for (Tracker.Payment p : Tracker.FEED) {
            long age = now - p.time();
            if (age > life) continue;
            float fade = age > life - 1500 ? Math.max(0f, (life - age) / 1500f) : 1f;
            int a = (int) (255 * fade);
            if (a < 8) continue;

            boolean rec = p.received();
            int col = rec ? GREEN : RED;
            String amt = (rec ? "+" : "-") + Money.fmt(p.amount());
            String who = rec ? p.player() : "to " + p.player();
            String game = rec && !p.game().isEmpty() ? "[" + p.game() + "]" : "";
            String pay = rec ? Money.mult(Config.get().defaultMult == 0 ? 2 : multOf(p)) + " " + Money.fmt(p.payout()) : "";

            int w = 10 + tr.getWidth(amt) + 6 + tr.getWidth(who);
            if (!game.isEmpty()) w += 6 + tr.getWidth(game);
            if (!pay.isEmpty()) w += 10 + tr.getWidth(pay);
            int h = 14;

            roundRect(ctx, x, y, w, h, alpha(0xFF101A38, (int) (0xE0 * fade)));
            ctx.fill(x, y + 2, x + 2, y + h - 2, alpha(col, a));

            int tx = x + 7;
            ctx.drawText(tr, amt, tx, y + 3, alpha(col, a), true);
            tx += tr.getWidth(amt) + 6;
            ctx.drawText(tr, who, tx, y + 3, alpha(GRAY, a), false);
            tx += tr.getWidth(who) + 6;
            if (!game.isEmpty()) {
                ctx.drawText(tr, game, tx, y + 3, alpha(GOLD, a), false);
                tx += tr.getWidth(game) + 10;
            }
            if (!pay.isEmpty()) ctx.drawText(tr, pay, tx, y + 3, alpha(col, a), true);
            y += h + 2;
        }
        return y;
    }

    private static double multOf(Tracker.Payment p) {
        return p.amount() == 0 ? 2 : p.payout() / p.amount();
    }

    private void giveaway(DrawContext ctx, TextRenderer tr, int x, int y) {
        List<String> recent = Giveaway.recent(4);
        boolean hasWinner = !Giveaway.winner.isEmpty();
        int h = 16 + (hasWinner ? 11 : 0) + recent.size() * 10;
        int w = Math.max(cardW, 120);
        roundRect(ctx, x, y, w, h, NAVY);
        String head = Giveaway.open ? "GIVEAWAY OPEN - " + Giveaway.count() + " ENTRIES" : "GIVEAWAY CLOSED - " + Giveaway.count() + " ENTRIES";
        scaled(ctx, tr, head, x + 8, y + 4, 0.7f, LABEL, false);
        int ry = y + 14;
        if (hasWinner) {
            ctx.drawText(tr, "Winner: " + Giveaway.winner, x + 8, ry, GOLD, true);
            ry += 11;
        }
        for (String s : recent) {
            ctx.drawText(tr, s, x + 8, ry, GRAY, false);
            ry += 10;
        }
    }
}
