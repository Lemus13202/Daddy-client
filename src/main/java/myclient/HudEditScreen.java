package myclient;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HudEditScreen extends Screen {
    private MyClient.Module dragging;
    private int offX, offY;

    public HudEditScreen() { super(Component.literal("Edit HUD")); }

    @Override
    public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
        if (super.mouseClicked(e, doubleClick)) return true;
        for (MyClient.Module m : MyClient.config.all()) {
            int h = m == MyClient.config.keys ? 64 : 12;
            if (e.x() >= m.x - 2 && e.x() <= m.x + 80 && e.y() >= m.y - 2 && e.y() <= m.y + h) {
                dragging = m;
                offX = (int) e.x() - m.x;
                offY = (int) e.y() - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
        if (dragging == null) return super.mouseDragged(e, dx, dy);
        dragging.x = Math.max(2, Math.min(width - 20, (int) e.x() - offX));
        dragging.y = Math.max(2, Math.min(height - 12, (int) e.y() - offY));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent e) {
        dragging = null;
        return super.mouseReleased(e);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        String tip = "Drag the HUD items. Press Esc when done.";
        g.text(font, tip, (width - font.width(tip)) / 2, height / 2, 0xFFFFFFFF, true);
    }

    @Override
    public void onClose() {
        MyClient.save();
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
