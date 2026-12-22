package com.balancehud;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ChatHandler {
    private static final String NAME = "([A-Za-z0-9_.]{3,16})";
    private static final Pattern GOT = Pattern.compile("(?i)" + NAME + " (?:has )?(?:paid|sent) you " + Money.AMT);
    private static final Pattern PAID = Pattern.compile("(?i)\\byou (?:have )?(?:paid|sent) " + NAME + " " + Money.AMT);
    private static final Pattern BAL = Pattern.compile("(?i)\\b(?:balance|money)\\b[^$\\d]{0,12}" + Money.AMT);

    private ChatHandler() {}

    public static void handle(String raw) {
        String s = raw.replaceAll("§.", "");

        Matcher m = GOT.matcher(s);
        if (m.find()) {
            double amt = Money.parse(m.group(2));
            if (!Double.isNaN(amt) && amt > 0) Tracker.received(m.group(1), amt, true);
            return;
        }
        m = PAID.matcher(s);
        if (m.find()) {
            double amt = Money.parse(m.group(2));
            if (!Double.isNaN(amt) && amt > 0) Tracker.sent(m.group(1), amt, true);
            return;
        }
        if (s.toLowerCase().contains("balance")) {
            m = BAL.matcher(s);
            if (m.find()) {
                double amt = Money.parse(m.group(1));
                if (!Double.isNaN(amt)) {
                    Config c = Config.get();
                    c.balance = amt;
                    c.save();
                }
            }
        }
    }
}
