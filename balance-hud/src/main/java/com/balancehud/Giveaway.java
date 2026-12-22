package com.balancehud;

import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Giveaway {
    public static volatile boolean open = false;
    public static volatile String winner = "";

    private static final Map<String, String> ENTRIES = new LinkedHashMap<>(); // twitch user -> ign
    private static final Pattern IGN = Pattern.compile("^!([A-Za-z0-9_.]{3,16})(?:\\s.*)?$");
    private static final Set<String> IGNORED = Set.of(
            "gw", "enter", "join", "giveaway", "discord", "lurk", "unlurk", "socials", "commands", "ip", "uptime", "hug");
    private static final Random RNG = new Random();

    private Giveaway() {}

    /** Called from the Twitch thread. */
    public static void onTwitch(String user, String text) {
        if (!open) return;
        Matcher m = IGN.matcher(text.trim());
        if (!m.matches()) return;
        String ign = m.group(1);
        if (IGNORED.contains(ign.toLowerCase(Locale.ROOT))) return;
        synchronized (ENTRIES) {
            String existing = ENTRIES.get(user);
            if (ign.equals(existing)) return;
            if (ENTRIES.containsValue(ign)) return; // same IGN from a different viewer
            ENTRIES.put(user, ign);
        }
    }

    public static int count() {
        synchronized (ENTRIES) {
            return ENTRIES.size();
        }
    }

    /** Most recent entries first. */
    public static List<String> recent(int n) {
        List<String> all;
        synchronized (ENTRIES) {
            all = new ArrayList<>(ENTRIES.values());
        }
        List<String> out = new ArrayList<>();
        for (int i = all.size() - 1; i >= 0 && out.size() < n; i--) out.add(all.get(i));
        return out;
    }

    public static void clear() {
        synchronized (ENTRIES) {
            ENTRIES.clear();
        }
        winner = "";
    }

    /** Picks a random winner, removes them from the pool, copies the IGN to the clipboard. Main thread only. */
    public static String pick() {
        String ign;
        synchronized (ENTRIES) {
            if (ENTRIES.isEmpty()) return null;
            List<Map.Entry<String, String>> list = new ArrayList<>(ENTRIES.entrySet());
            Map.Entry<String, String> e = list.get(RNG.nextInt(list.size()));
            ign = e.getValue();
            ENTRIES.remove(e.getKey());
        }
        winner = ign;
        MinecraftClient.getInstance().keyboard.setClipboard(ign);
        return ign;
    }
}
