package com.balancehud;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public final class Tracker {
    public record Payment(boolean received, String player, double amount, String game, double payout, long time) {}

    public static final List<Payment> FEED = new CopyOnWriteArrayList<>();

    private Tracker() {}

    /** real=false is used by /bhud test: shows popups but does not touch balance or profit. */
    public static void received(String player, double amt, boolean real) {
        Config c = Config.get();
        StringBuilder names = new StringBuilder();
        double mult = c.defaultMult;
        boolean first = true;
        for (Config.Game g : c.games) {
            if (g.enabled && amt >= g.min && amt <= g.max) {
                if (first) { mult = g.mult; first = false; }
                if (names.length() > 0) names.append(" / ");
                names.append(g.name);
            }
        }
        if (real) {
            c.profit += amt;
            c.balance += amt;
            c.save();
        }
        push(new Payment(true, player, amt, names.toString(), amt * mult, System.currentTimeMillis()));
    }

    public static void sent(String player, double amt, boolean real) {
        Config c = Config.get();
        if (real) {
            c.profit -= amt;
            c.balance -= amt;
            c.save();
        }
        push(new Payment(false, player, amt, "", 0, System.currentTimeMillis()));
    }

    private static void push(Payment p) {
        FEED.add(0, p);
        while (FEED.size() > 8) FEED.remove(FEED.size() - 1);
    }
}
