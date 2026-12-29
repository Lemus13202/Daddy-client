package myclient;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class StartScreen extends Screen {
    private final Screen parent;

    public StartScreen(Screen parent) {
        super(Component.literal("Daddy Client"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Continue"), b -> onClose())
                .bounds(width / 2 - 75, height / 2 + 16, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Mods"), b -> minecraft.gui.setScreen(new MenuScreen()))
                .bounds(width / 2 - 75, height / 2 + 40, 150, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        g.fill(0, 0, width, height, 0xFF101426);
        g.pose().pushMatrix();
        g.pose().translate(width / 2f, height / 2f - 50);
        g.pose().scale(3f, 3f);
        g.text(font, "DADDY CLIENT", -font.width("DADDY CLIENT") / 2, 0, 0xFFFF3D8B, true);
        g.pose().popMatrix();
        String date = LocalDate.now().format(DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.US));
        g.text(font, date, (width - font.width(date)) / 2, height / 2 - 12, 0xFFFFFFFF, true);
        super.extractRenderState(g, mouseX, mouseY, delta);
    }

    @Override
    public void onClose() { minecraft.gui.setScreen(parent); }
}
