package dev.pvphud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.List;

public class MenuScreen extends Screen {
    private static final List<String> CATEGORIES = List.of("PvP", "Инфо", "Утилиты");
    private static final int COL = 110, ROW = 18;
    private Module dragged;
    private int dx, dy;

    public MenuScreen() {
        super(Component.literal("PvP HUD"));
    }

    private int left(int column) {
        return width / 2 - CATEGORIES.size() * (COL + 6) / 2 + column * (COL + 6);
    }

    private Module buttonAt(double mx, double my) {
        for (int c = 0; c < CATEGORIES.size(); c++) {
            int y = height / 3 + ROW;
            for (Module m : Module.values()) {
                if (!m.category.equals(CATEGORIES.get(c))) continue;
                if (mx >= left(c) && mx < left(c) + COL && my >= y && my < y + ROW) return m;
                y += ROW;
            }
        }
        return null;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        for (int c = 0; c < CATEGORIES.size(); c++) {
            int x = left(c), y = height / 3;
            g.fill(x, y, x + COL, y + ROW, 0xFFFFFFFF);
            g.text(font, CATEGORIES.get(c), x + 6, y + 5, 0xFF000000, false);
            for (Module m : Module.values()) {
                if (!m.category.equals(CATEGORIES.get(c))) continue;
                y += ROW;
                g.fill(x, y, x + COL, y + ROW, buttonAt(mouseX, mouseY) == m ? 0xF0333333 : 0xE0000000);
                g.text(font, m.title, x + 6, y + 5, m.enabled ? 0xFFFFFFFF : 0xFF777777, false);
                if (m.enabled) g.fill(x, y, x + 2, y + ROW, 0xFFFFFFFF);
            }
        }
        int bx = width / 2 - 100, by = height - 36;
        boolean over = onItemButton(mouseX, mouseY);
        g.fill(bx, by, bx + 200, by + ROW, over ? 0xFF333333 : 0xFF000000);
        String label = "+/− предмет из руки в счётчике";
        g.text(font, label, width / 2 - font.width(label) / 2, by + 5, 0xFFFFFFFF, false);
        g.text(font, "ЛКМ: вкл/выкл. Элементы HUD можно перетаскивать мышью.", 6, height - 12, 0xFFAAAAAA, true);
    }

    private boolean onItemButton(double mx, double my) {
        return mx >= width / 2 - 100 && mx < width / 2 + 100 && my >= height - 36 && my < height - 36 + ROW;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() != 0) return false;
        if (onItemButton(event.x(), event.y())) {
            var held = minecraft.player.getMainHandItem();
            if (!held.isEmpty() && !Config.items.remove(held.getItem())) Config.items.add(held.getItem());
            return true;
        }
        Module button = buttonAt(event.x(), event.y());
        if (button != null) {
            button.enabled = !button.enabled;
            return true;
        }
        for (Module m : Module.values()) {
            if (m.enabled && event.x() >= m.x && event.x() < m.x + m.w && event.y() >= m.y && event.y() < m.y + m.h) {
                dragged = m;
                dx = (int) event.x() - m.x;
                dy = (int) event.y() - m.y;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double moveX, double moveY) {
        if (dragged == null) return false;
        dragged.x = Math.clamp((int) event.x() - dx, 0, Math.max(0, width - dragged.w));
        dragged.y = Math.clamp((int) event.y() - dy, 0, Math.max(0, height - dragged.h));
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        dragged = null;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_RIGHT_SHIFT) {
            onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void removed() {
        Config.save();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
