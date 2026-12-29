package myclient;

import com.example.lyrics.Config;
import com.example.lyrics.SettingsScreen;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class MenuScreen extends Screen {
    private record Card(String name, String tab, BooleanSupplier on, Runnable flip, java.util.function.Function<Screen, Screen> settings) {}
    private static final String[] TABS = {"All", "HUD", "Guardian", "Music"};
    private static String tab = "All";

    public MenuScreen() { super(Component.literal("Daddy Client")); }

    private static List<Card> cards() {
        List<Card> all = new ArrayList<>();
        MyClient.Module[] modules = MyClient.config.all();
        for (int i = 0; i < modules.length; i++) {
            MyClient.Module m = modules[i];
            all.add(new Card(MyClient.NAMES[i], "HUD", () -> m.on, () -> m.on = !m.on, null));
        }
        all.add(new Card("Gear Guardian", "Guardian", () -> Guardian.enabled("guard"), () -> Guardian.flip("guard"), Guardian::settings));
        all.add(new Card("Pocket Pet", "Guardian", () -> Guardian.enabled("pet"), () -> Guardian.flip("pet"), Guardian::settings));
        all.add(new Card("Lyrics", "Music", () -> Config.get().enabled, () -> {
            Config.get().enabled = !Config.get().enabled;
            Config.save();
        }, SettingsScreen::new));
        all.removeIf(c -> !tab.equals("All") && !tab.equals(c.tab()));
        return all;
    }

    private int cardX(int i) { return width / 2 - 158 + (i % 3) * 108; }
    private int cardY(int i) { return 58 + (i / 3) * 54; }

    @Override
    protected void init() {
        for (int i = 0; i < TABS.length; i++) {
            String t = TABS[i];
            button(t.equals(tab) ? "[" + t + "]" : t, width / 2 - 158 + i * 62, 32, 58, () -> {
                tab = t;
                rebuildWidgets();
            });
        }
        button("Edit HUD", width / 2 + 94, 32, 64, () -> minecraft.gui.setScreen(new HudEditScreen()));
        List<Card> list = cards();
        for (int i = 0; i < list.size(); i++) {
            Card c = list.get(i);
            int x = cardX(i) + 4, y = cardY(i) + 24;
            button(c.on().getAsBoolean() ? "Enabled" : "Disabled", x, y, c.settings() != null ? 58 : 92, () -> {
                c.flip().run();
                MyClient.save();
                rebuildWidgets();
            });
            if (c.settings() != null) button("Set", x + 62, y, 30, () -> minecraft.gui.setScreen(c.settings().apply(this)));
        }
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run()).bounds(x, y, w, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(width / 2 - 166, 8, width / 2 + 166, 226, 0xF0101426);
        g.fill(width / 2 - 166, 8, width / 2 + 166, 10, 0xFFFF3D8B);
        g.text(font, "DADDY CLIENT", width / 2 - 158, 17, 0xFFFF3D8B, true);
        String date = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd  hh:mm a"));
        g.text(font, date, width / 2 + 158 - font.width(date), 17, 0xFFFFFFFF, false);
        List<Card> list = cards();
        for (int i = 0; i < list.size(); i++) {
            int x = cardX(i), y = cardY(i);
            g.fill(x, y, x + 100, y + 50, 0xFF1D2442);
            g.fill(x, y, x + 3, y + 50, list.get(i).on().getAsBoolean() ? 0xFF35E0C2 : 0xFF555B75);
            g.text(font, list.get(i).name(), x + 8, y + 8, 0xFFFFFFFF, false);
        }
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
