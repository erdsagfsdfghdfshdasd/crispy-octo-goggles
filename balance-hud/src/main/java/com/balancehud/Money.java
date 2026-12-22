package com.balancehud;

import java.util.Locale;

public final class Money {
    /** One capturing group: the number plus optional K/M/B/T suffix. */
    public static final String AMT = "\\$?\\s?(\\d[\\d,]*(?:\\.\\d+)?\\s?[KkMmBbTt]?)(?![A-Za-z])";

    private Money() {}

    public static double parse(String s) {
        if (s == null) return Double.NaN;
        s = s.trim().replace("$", "").replace(",", "").replace(" ", "");
        if (s.isEmpty()) return Double.NaN;
        double mult = 1;
        switch (Character.toLowerCase(s.charAt(s.length() - 1))) {
            case 'k': mult = 1e3; break;
            case 'm': mult = 1e6; break;
            case 'b': mult = 1e9; break;
            case 't': mult = 1e12; break;
            default: break;
        }
        if (mult != 1) s = s.substring(0, s.length() - 1);
        try {
            return Double.parseDouble(s) * mult;
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    /** No dollar sign, no sign: 5.1M, 2.86B, 950 */
    public static String shortNum(double v) {
        double a = Math.abs(v);
        String suf = "";
        double d = a;
        if (a >= 1e12) { d = a / 1e12; suf = "T"; }
        else if (a >= 1e9) { d = a / 1e9; suf = "B"; }
        else if (a >= 1e6) { d = a / 1e6; suf = "M"; }
        else if (a >= 1e3) { d = a / 1e3; suf = "K"; }
        String n;
        if (suf.isEmpty()) {
            n = String.format(Locale.US, "%,.0f", d);
        } else {
            n = String.format(Locale.US, "%.2f", d);
            if (n.contains(".")) n = n.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return n + suf;
    }

    /** One decimal, for the balance card: 3.7B, 950M */
    public static String shortNum1(double v) {
        double a = Math.abs(v);
        String suf = "";
        double d = a;
        if (a >= 1e12) { d = a / 1e12; suf = "T"; }
        else if (a >= 1e9) { d = a / 1e9; suf = "B"; }
        else if (a >= 1e6) { d = a / 1e6; suf = "M"; }
        else if (a >= 1e3) { d = a / 1e3; suf = "K"; }
        String n;
        if (suf.isEmpty()) {
            n = String.format(Locale.US, "%,.0f", d);
        } else {
            n = String.format(Locale.US, "%.1f", d).replaceAll("\\.0$", "");
        }
        return (v < 0 ? "-" : "") + n + suf;
    }

    /** $2.86B or -$4M */
    public static String fmt(double v) {
        return (v < 0 ? "-" : "") + "$" + shortNum(v);
    }

    public static String mult(double m) {
        String n = String.format(Locale.US, "%.2f", m).replaceAll("0+$", "").replaceAll("\\.$", "");
        return n + "x";
    }
}
