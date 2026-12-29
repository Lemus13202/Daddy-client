package myclient;

import com.mojang.blaze3d.platform.InputConstants;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.function.Supplier;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class Guardian {
    private static final EquipmentSlot[] GEAR = {
        EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND, EquipmentSlot.HEAD,
        EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final String[] PETS = {"Cat", "Dog", "Frog", "Slime"};
    private static final String[] CORNERS = {"Bottom left", "Bottom right", "Top left", "Top right"};
    private static final String[] SIZES = {"Small", "Normal", "Big", "Huge"};
    private static final float[] SCALES = {0.75f, 1f, 1.5f, 2f};
    private static final int[] DURABILITY = {5, 10, 20, 30};
    private static final int[] ROCKETS = {5, 10, 20, 32};
    private static final int[] HEIGHTS = {10, 30, 60, 90};

    private static final Properties CFG = new Properties();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("guardian_pet.properties");
    private static boolean hadTotem = false;

    private static int get(String key, int def, int count) {
        try {
            return Math.floorMod(Integer.parseInt(CFG.getProperty(key, "" + def)), count);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static boolean on(String key) { return get(key, 1, 2) == 1; }

    private static void cycle(String key, int def, int count) {
        CFG.setProperty(key, "" + (get(key, def, count) + 1) % count);
        try (Writer w = Files.newBufferedWriter(FILE)) { CFG.store(w, "Guardian Pet"); }
        catch (Exception e) { e.printStackTrace(); }
    }

    static boolean enabled(String key) { return on(key); }
    static void flip(String key) { cycle(key, 1, 2); }
    static Screen settings(Screen parent) { return new Menu(parent); }

    static void init() {
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) { CFG.load(r); }
            catch (Exception e) { e.printStackTrace(); }
        }
    }

    static void draw(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) { hadTotem = false; return; }

        List<String> warnings = new ArrayList<>();
        if (on("gear")) {
            int percent = DURABILITY[get("durability", 1, 4)];
            for (EquipmentSlot slot : GEAR) {
                ItemStack s = p.getItemBySlot(slot);
                if (s.isEmpty() || !s.isDamageableItem()) continue;
                int left = s.getMaxDamage() - s.getDamageValue();
                if (left * 100 <= s.getMaxDamage() * percent) {
                    warnings.add(s.getHoverName().getString() + " is about to break! (" + left + ")");
                }
            }
        }
        if (on("food") && p.getFoodData().getFoodLevel() <= 8) warnings.add("Low food, eat something!");

        int totems = 0, rockets = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.TOTEM_OF_UNDYING)) totems += s.getCount();
            if (s.is(Items.FIREWORK_ROCKET)) rockets += s.getCount();
        }
        if (totems > 0) hadTotem = true;
        if (on("totem") && hadTotem && totems == 0) warnings.add("No totems left!");
        if (on("rocket") && p.getItemBySlot(EquipmentSlot.CHEST).is(Items.ELYTRA)
                && rockets < ROCKETS[get("rocketMin", 1, 4)]) {
            warnings.add("Low rockets: " + rockets);
        }

        if (!on("guard")) warnings.clear();
        boolean flash = !on("flash") || (System.currentTimeMillis() / 400) % 2 == 0;
        int y = HEIGHTS[get("height", 1, 4)];
        for (String w : warnings) {
            g.text(mc.font, w, (g.guiWidth() - mc.font.width(w)) / 2, y, flash ? 0xFFFF5555 : 0xFFFFDD55, true);
            y += 12;
        }

        if (!on("pet")) return;
        float scale = SCALES[get("size", 1, 4)];
        int corner = get("corner", 0, 4);
        boolean right = corner % 2 == 1;
        int x = right ? g.guiWidth() - (int) (20 * scale) - 8 : 8;
        int py = corner >= 2 ? 8 : g.guiHeight() - (int) (20 * scale) - 20;
        boolean panic = p.getHealth() <= p.getMaxHealth() * 0.3f;
        boolean sleeping = p.isSleeping();
        drawPet(g, x, py, scale, sleeping, panic);

        String mood = sleeping ? "Zzz..." : panic ? "HEAL!!" : warnings.isEmpty() ? "" : "uh oh...";
        int tx = right ? x - mc.font.width(mood) - 4 : x + (int) (20 * scale) + 4;
        g.text(mc.font, mood, tx, py + (int) (6 * scale), 0xFFFFFFFF, true);
    }

    private static void drawPet(GuiGraphicsExtractor g, int x, int y, float scale, boolean sleeping, boolean panic) {
        long now = System.currentTimeMillis();
        int pet = get("type", 0, PETS.length);
        if (panic) x += (int) ((now / 60) % 3) - 1;
        else if (!sleeping && (now / 500) % 2 == 0) y -= 1;

        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        int dark = 0xFF222222;
        int body = new int[] {0xFFE8A04A, 0xFFB07A4A, 0xFF5CB848, 0xCC7BD36A}[pet];
        if (pet == 0) {            // cat: pointed ears
            g.fill(0, 0, 5, 5, body);
            g.fill(15, 0, 20, 5, body);
        } else if (pet == 1) {     // dog: floppy ears
            g.fill(-3, 4, 1, 14, 0xFF6B4226);
            g.fill(19, 4, 23, 14, 0xFF6B4226);
        } else if (pet == 2) {     // frog: eye bumps
            g.fill(1, 1, 8, 5, body);
            g.fill(12, 1, 19, 5, body);
        }
        g.fill(0, 4, 20, 20, body);

        boolean blink = sleeping || now % 4000 < 150;
        int top = blink ? 11 : panic ? 8 : 9;
        g.fill(4, top, 7, 12, dark);
        g.fill(13, top, 16, 12, dark);
        if (pet == 1) g.fill(8, 13, 12, 15, dark);   // dog nose
        int mouth = pet == 2 ? 4 : 8;                // frog has a wide mouth
        g.fill(mouth, 16, 20 - mouth, panic ? 19 : 17, dark);
        g.pose().popMatrix();
    }

    private static class Menu extends Screen {
        private final Screen parent;
        Menu(Screen parent) { super(Component.literal("Guardian Pet Settings")); this.parent = parent; }

        @Override
        public void onClose() { minecraft.gui.setScreen(parent); }

        @Override
        protected void init() {
            option(0, 0, "type", 0, 4, () -> "Pet: " + PETS[get("type", 0, 4)]);
            toggle(0, 1, "pet", "Show pet");
            option(0, 2, "size", 1, 4, () -> "Size: " + SIZES[get("size", 1, 4)]);
            option(0, 3, "corner", 0, 4, () -> CORNERS[get("corner", 0, 4)]);
            option(0, 4, "height", 1, 4, () -> "Warning height: " + HEIGHTS[get("height", 1, 4)]);
            toggle(0, 5, "flash", "Flashing text");
            toggle(1, 0, "gear", "Gear warnings");
            option(1, 1, "durability", 1, 4, () -> "Warn at: " + DURABILITY[get("durability", 1, 4)] + "%");
            toggle(1, 2, "food", "Food warning");
            toggle(1, 3, "totem", "Totem warning");
            toggle(1, 4, "rocket", "Rocket warning");
            option(1, 5, "rocketMin", 1, 4, () -> "Rockets below: " + ROCKETS[get("rocketMin", 1, 4)]);
            addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(width / 2 - 50, 196, 100, 20).build());
        }

        private void toggle(int col, int row, String key, String name) {
            option(col, row, key, 1, 2, () -> name + ": " + (on(key) ? "ON" : "OFF"));
        }

        private void option(int col, int row, String key, int def, int count, Supplier<String> label) {
            addRenderableWidget(Button.builder(Component.literal(label.get()), b -> {
                cycle(key, def, count);
                b.setMessage(Component.literal(label.get()));
            }).bounds(width / 2 - 154 + col * 158, 48 + row * 24, 150, 20).build());
        }

        @Override
        public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
            super.extractRenderState(g, mouseX, mouseY, a);
            g.text(font, title, (width - font.width(title)) / 2, 10, 0xFFFFFFFF, true);
            drawPet(g, width / 2 - 10, 22, 1f, false, false);
        }
    }
}
