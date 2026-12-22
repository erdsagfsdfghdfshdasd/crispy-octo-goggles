package com.balancehud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

public final class BalanceScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget twitchField;
    private TextFieldWidget balanceField;
    private final TextFieldWidget[] minF = new TextFieldWidget[3];
    private final TextFieldWidget[] maxF = new TextFieldWidget[3];
    private final TextFieldWidget[] multF = new TextFieldWidget[3];
    private ButtonWidget connectBtn;
    private ButtonWidget openBtn;
    private int left;
    private int top;

    public BalanceScreen(Screen parent) {
        super(Text.literal("Balance HUD"));
        this.parent = parent;
    }

    private TextFieldWidget field(int x, int y, int w, String value, int max) {
        TextFieldWidget f = new TextFieldWidget(this.textRenderer, x, y, w, 18, Text.empty());
        f.setMaxLength(max);
        f.setText(value);
        addDrawableChild(f);
        return f;
    }

    @Override
    protected void init() {
        Config c = Config.get();
        left = this.width / 2 - 140;
        top = Math.max(8, this.height / 2 - 118);

        twitchField = field(left, top + 24, 180, c.twitch, 25);
        connectBtn = ButtonWidget.builder(Text.literal(TwitchClient.isRunning() ? "Disconnect" : "Connect"), b -> {
            if (TwitchClient.isRunning()) {
                TwitchClient.disconnect();
            } else {
                c.twitch = twitchField.getText().trim();
                c.save();
                TwitchClient.connect(c.twitch);
            }
            connectBtn.setMessage(Text.literal(TwitchClient.isRunning() ? "Disconnect" : "Connect"));
        }).dimensions(left + 185, top + 23, 95, 20).build();
        addDrawableChild(connectBtn);

        balanceField = field(left, top + 62, 120, Money.shortNum(c.balance), 20);
        addDrawableChild(ButtonWidget.builder(Text.literal("Reset profit"), b -> {
            c.profit = 0;
            c.save();
        }).dimensions(left + 125, top + 61, 90, 20).build());

        for (int i = 0; i < 3; i++) {
            Config.Game g = c.games.get(i);
            int y = top + 106 + i * 24;
            minF[i] = field(left + 95, y, 55, Money.shortNum(g.min), 12);
            maxF[i] = field(left + 155, y, 55, Money.shortNum(g.max), 12);
            multF[i] = field(left + 215, y, 40, Money.mult(g.mult).replace("x", ""), 6);
        }

        openBtn = ButtonWidget.builder(Text.literal(Giveaway.open ? "Close entries" : "Open entries"), b -> {
            Giveaway.open = !Giveaway.open;
            openBtn.setMessage(Text.literal(Giveaway.open ? "Close entries" : "Open entries"));
        }).dimensions(left, top + 182, 90, 20).build();
        addDrawableChild(openBtn);
        addDrawableChild(ButtonWidget.builder(Text.literal("Pick winner"), b -> Giveaway.pick())
                .dimensions(left + 95, top + 182, 90, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Clear"), b -> Giveaway.clear())
                .dimensions(left + 190, top + 182, 90, 20).build());

        addDrawableChild(ButtonWidget.builder(Text.literal("Save & close"), b -> {
            save();
            close();
        }).dimensions(left, top + 208, 280, 20).build());
    }

    private void save() {
        Config c = Config.get();
        c.twitch = twitchField.getText().trim();
        double bal = Money.parse(balanceField.getText());
        if (!Double.isNaN(bal)) c.balance = bal;
        for (int i = 0; i < 3; i++) {
            Config.Game g = c.games.get(i);
            double mn = Money.parse(minF[i].getText());
            double mx = Money.parse(maxF[i].getText());
            double ml = Money.parse(multF[i].getText());
            if (!Double.isNaN(mn)) g.min = mn;
            if (!Double.isNaN(mx)) g.max = mx;
            if (!Double.isNaN(ml) && ml > 0) g.mult = ml;
        }
        c.save();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        Config c = Config.get();
        ctx.drawText(this.textRenderer, "Balance HUD", left, top + 2, 0xFFFFFFFF, true);
        ctx.drawText(this.textRenderer, "Twitch username  (" + TwitchClient.status + ")", left, top + 13, 0xFFB8C2DD, false);
        ctx.drawText(this.textRenderer, "Balance (e.g. 2.86B)", left, top + 51, 0xFFB8C2DD, false);
        ctx.drawText(this.textRenderer, "Game", left, top + 94, 0xFFB8C2DD, false);
        ctx.drawText(this.textRenderer, "Min", left + 95, top + 94, 0xFFB8C2DD, false);
        ctx.drawText(this.textRenderer, "Max", left + 155, top + 94, 0xFFB8C2DD, false);
        ctx.drawText(this.textRenderer, "Payout x", left + 215, top + 94, 0xFFB8C2DD, false);
        for (int i = 0; i < 3; i++) {
            ctx.drawText(this.textRenderer, c.games.get(i).name, left, top + 111 + i * 24, 0xFFFFFFFF, false);
        }
        ctx.drawText(this.textRenderer, "Giveaway: " + Giveaway.count() + " entries"
                + (Giveaway.winner.isEmpty() ? "" : "  |  winner " + Giveaway.winner), left, top + 172, 0xFFFFD866, false);
    }

    @Override
    public void close() {
        this.client.setScreen(parent);
    }
}
