package com.donutfx;

import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class DonutFxClient implements ClientModInitializer {
    public static final List<Anim> ACTIVE = new ArrayList<>();
    private static Pattern donation, sale, order;

    @Override
    public void onInitializeClient() {
        Config.load();
        compile();

        ClientReceiveMessageEvents.GAME.register((msg, overlay) -> {
            if (!overlay) handle(msg.getString());
        });
        HudRenderCallback.EVENT.register(Hud::render);

        // /donutfx test donation|sale|order  -> preview without needing the server
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, reg) ->
            dispatcher.register(ClientCommandManager.literal("donutfx")
                .then(ClientCommandManager.literal("reload").executes(c -> { Config.load(); compile(); return 1; }))
                .then(ClientCommandManager.literal("test")
                    .then(ClientCommandManager.literal("sale").executes(c -> { trigger(FxType.SALE, "Netherite Sword -> Alex", 3_500_000); return 1; }))
                    .then(ClientCommandManager.literal("order").executes(c -> { trigger(FxType.ORDER, "64x Diamond", -1); return 1; }))
                    .then(ClientCommandManager.argument("amount", StringArgumentType.word()).executes(c -> {
                        trigger(FxType.DONATION, "from Steve", parse(StringArgumentType.getString(c, "amount")));
                        return 1;
                    })))));
    }

    private static void compile() {
        try {
            donation = Pattern.compile(Config.INSTANCE.donationRegex);
            sale = Pattern.compile(Config.INSTANCE.saleRegex);
            order = Pattern.compile(Config.INSTANCE.orderRegex);
        } catch (Exception e) { e.printStackTrace(); }
    }

    private static void handle(String text) {
        if (!Config.INSTANCE.enabled) return;
        Matcher m;
        if (sale != null && (m = sale.matcher(text)).find()) {
            trigger(FxType.SALE, group(m, "item") + " -> " + group(m, "player"), parse(group(m, "amount")));
        } else if (donation != null && (m = donation.matcher(text)).find()) {
            trigger(FxType.DONATION, "from " + group(m, "player"), parse(group(m, "amount")));
        } else if (order != null && (m = order.matcher(text)).find()) {
            String item = group(m, "item");
            trigger(FxType.ORDER, item.isBlank() ? "Check your inventory" : item.trim(), -1);
        }
    }

    public static void trigger(FxType type, String sub, double amount) {
        if (ACTIVE.size() >= 3) ACTIVE.remove(0);
        ACTIVE.add(new Anim(type, sub, amount));
        if (!Config.INSTANCE.sounds) return;
        SoundEvent s = switch (type) {
            case DONATION -> SoundEvents.UI_TOAST_CHALLENGE_COMPLETE;
            case SALE -> SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP;
            case ORDER -> SoundEvents.ENTITY_PLAYER_LEVELUP;
        };
        MinecraftClient.getInstance().getSoundManager()
            .play(PositionedSoundInstance.master(s, 1.0f, Config.INSTANCE.volume));
    }

    private static String group(Matcher m, String name) {
        try { String g = m.group(name); return g == null ? "" : g; } catch (Exception e) { return ""; }
    }

    private static double parse(String raw) {
        try {
            String s = raw.replace(",", "").replace(" ", "").toUpperCase();
            double mult = 1;
            char last = s.charAt(s.length() - 1);
            switch (last) {
                case 'K' -> mult = 1e3; case 'M' -> mult = 1e6; case 'B' -> mult = 1e9; case 'T' -> mult = 1e12;
            }
            if (mult != 1) s = s.substring(0, s.length() - 1);
            return Double.parseDouble(s) * mult;
        } catch (Exception e) { return 0; }
    }
}
