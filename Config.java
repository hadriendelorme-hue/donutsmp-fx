package com.donutfx;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** Saved to config/donutfx.json. Regexes use named groups: player, amount, item (all optional). */
public class Config {
    public boolean enabled = true;
    public boolean sounds = true;
    public boolean particles = true;
    public float volume = 0.8f;
    public boolean shake = true;

    // Tier thresholds in $. The crazy tier starts at 20M and ramps up to full intensity at 50M.
    public double tier1 = 1_000_000d;    // card + coin burst
    public double tier2 = 5_000_000d;    // bigger burst + flash + shake + shockwave
    public double tier3 = 20_000_000d;   // CRAZY: rainbow, fireworks, coin rain, beams, fullscreen amount
    public double tierMax = 50_000_000d; // at/above this the crazy tier is at max intensity

    // These are starting guesses - edit them in config/donutfx.json to match the server's real chat lines.
    public String donationRegex = "(?<player>\\w+) (?:paid|sent|gave) you \\$?(?<amount>[\\d,.]+\\s?[KkMmBbTt]?)";
    public String saleRegex = "(?<player>\\w+) (?:bought|purchased) (?<item>.+?) for \\$?(?<amount>[\\d,.]+\\s?[KkMmBbTt]?)";
    public String orderRegex = "(?i)your order.*?(?:delivered|completed|filled|fulfilled)(?:.*?(?<item>\\d*x? ?[A-Za-z_ ]+))?";

    public static Config INSTANCE = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("donutfx.json"); }

    public static void load() {
        try {
            if (Files.exists(path())) {
                INSTANCE = GSON.fromJson(Files.readString(path()), Config.class);
            } else {
                Files.writeString(path(), GSON.toJson(INSTANCE));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
