package com.balancehud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class Config {
    public static class Game {
        public String name = "Game";
        public String tag = "";
        public double min = 1_000_000;
        public double max = 10_000_000;
        public double mult = 2.0;
        public boolean enabled = true;

        public Game() {}

        public Game(String name, String tag, double min, double max, double mult) {
            this.name = name;
            this.tag = tag;
            this.min = min;
            this.max = max;
            this.mult = mult;
        }
    }

    public String twitch = "";
    public boolean autoConnect = true;
    public double balance = 0;
    public double profit = 0;
    public int hudX = 6;
    public int hudY = 14;
    public boolean hudEnabled = true;
    public boolean showProfit = true;
    public boolean showGames = true;
    public double defaultMult = 2.0;
    public int feedSeconds = 10;
    public List<Game> games = defaults();

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Config instance;

    private static List<Game> defaults() {
        List<Game> l = new ArrayList<>();
        l.add(new Game("Paper Game", ".1 PB", 1_000_000, 10_000_000, 2.0));
        l.add(new Game("Blackjack", ".2", 1_000_000, 10_000_000, 2.0));
        l.add(new Game("No Arrow Game", "", 1_000_000, 10_000_000, 2.0));
        return l;
    }

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("balancehud.json");
    }

    public static synchronized Config get() {
        if (instance == null) {
            try {
                Path p = path();
                if (Files.exists(p)) {
                    instance = GSON.fromJson(Files.readString(p), Config.class);
                }
            } catch (Exception ignored) {
            }
            if (instance == null) instance = new Config();
            if (instance.games == null || instance.games.size() < 3) instance.games = defaults();
        }
        return instance;
    }

    public synchronized void save() {
        try {
            Files.writeString(path(), GSON.toJson(this));
        } catch (Exception ignored) {
        }
    }
}
