package myclient;

import com.google.gson.Gson;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.client.gui.screens.TitleScreen;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;

public class MyClient implements ClientModInitializer {
    public static class Module {
        public boolean on = true;
        public int x, y;
        Module(int x, int y) { this.x = x; this.y = y; }
    }

    public static class Config {
        Module fps = new Module(5, 5);
        Module coords = new Module(5, 20);
        Module ping = new Module(5, 35);
        Module cps = new Module(5, 50);
        Module keys = new Module(5, 68);
        Module[] all() { return new Module[]{fps, coords, ping, cps, keys}; }
    }

    static final String[] NAMES = {"FPS", "Coordinates", "Ping", "CPS", "Keystrokes"};
    static Config config = new Config();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("myclient.json");
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean wasLeft, wasRight, welcomed;

    @Override
    public void onInitializeClient() {
        load();
        Guardian.init();
        KeyMapping menu = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.myclient.menu", InputConstants.KEY_RSHIFT,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("myclient", "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!welcomed && mc.gui.screen() instanceof TitleScreen title) {
                welcomed = true;
                mc.gui.setScreen(new StartScreen(title));
            }
            while (menu.consumeClick()) mc.gui.setScreen(new MenuScreen());
        });
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("myclient", "hud"), (g, delta) -> {
            draw(g);
            Guardian.draw(g, delta);
        });
    }

    static void draw(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        countClicks(mc);
        if (config.fps.on) label(g, config.fps, "FPS: " + mc.getFps());
        if (config.coords.on) label(g, config.coords, String.format("XYZ: %.0f %.0f %.0f",
                mc.player.getX(), mc.player.getY(), mc.player.getZ()));
        if (config.ping.on && mc.getConnection() != null) {
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            if (info != null) label(g, config.ping, "Ping: " + info.getLatency() + " ms");
        }
        if (config.cps.on) label(g, config.cps, "CPS: " + left.size() + " | " + right.size());
        if (config.keys.on) {
            int x = config.keys.x, y = config.keys.y;
            key(g, "W", x + 22, y, 20, mc.options.keyUp.isDown());
            key(g, "A", x, y + 22, 20, mc.options.keyLeft.isDown());
            key(g, "S", x + 22, y + 22, 20, mc.options.keyDown.isDown());
            key(g, "D", x + 44, y + 22, 20, mc.options.keyRight.isDown());
            key(g, "SPACE", x, y + 44, 64, mc.options.keyJump.isDown());
        }
    }

    private static void label(GuiGraphicsExtractor g, Module m, String s) {
        var font = Minecraft.getInstance().font;
        g.fill(m.x - 2, m.y - 2, m.x + font.width(s) + 2, m.y + 10, 0x90000000);
        g.text(font, s, m.x, m.y, 0xFFFFFFFF, true);
    }

    private static void key(GuiGraphicsExtractor g, String s, int x, int y, int w, boolean down) {
        var font = Minecraft.getInstance().font;
        g.fill(x, y, x + w, y + 20, down ? 0xC0FFFFFF : 0x90000000);
        g.text(font, s, x + (w - font.width(s)) / 2, y + 6, down ? 0xFF000000 : 0xFFFFFFFF, false);
    }

    private static void countClicks(Minecraft mc) {
        long now = System.currentTimeMillis();
        boolean playing = mc.gui.screen() == null;
        boolean l = playing && mc.options.keyAttack.isDown();
        boolean r = playing && mc.options.keyUse.isDown();
        if (l && !wasLeft) left.add(now);
        if (r && !wasRight) right.add(now);
        wasLeft = l;
        wasRight = r;
        while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
        while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
    }

    static void load() {
        try {
            if (Files.exists(FILE)) config = new Gson().fromJson(Files.readString(FILE), Config.class);
        } catch (Exception e) {
            config = new Config();
        }
    }

    static void save() {
        try {
            Files.writeString(FILE, new Gson().toJson(config));
        } catch (Exception e) {
            System.err.println("Could not save config: " + e);
        }
    }
}
