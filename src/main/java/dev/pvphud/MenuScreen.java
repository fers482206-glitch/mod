package dev.pvphud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.Arrays;
import java.util.List;

public class MenuScreen extends Screen {
    private static final List<String> TABS = List.of("PvP", "Инфо", "Утилиты", "Визуал");
    private static final int W = 360, H = 196, WHITE = 0xFFFFFFFF, BLACK = 0xFF000000;
    private static String tab = "PvP";
    private Module dragged;
    private int dx, dy;

    public MenuScreen() {
        super(Component.literal("NOIR"));
    }

    private int x0() { return (width - W) / 2; }
    private int y0() { return (height - H) / 2; }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private List<Module> modules() {
        return Arrays.stream(Module.values()).filter(m -> m.category.equals(tab)).toList();
    }

    private int cardX(int i) { return x0() + 96 + (i % 2) * 130; }
    private int cardY(int i) { return y0() + 10 + (i / 2) * 28; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        int x = x0(), y = y0();
        Hud.round(g, x - 1, y - 1, W + 2, H + 2, 0x60FFFFFF);
        Hud.round(g, x, y, W, H, 0xF50A0A0A);
        Hud.round(g, x + 4, y + 4, 82, H - 8, 0xFF141414);
        g.text(font, "N O I R", x + 24, y + 14, WHITE, false);
        g.fill(x + 16, y + 28, x + 74, y + 29, 0xFF404040);
        for (int i = 0; i < TABS.size(); i++) {
            int ty = y + 36 + i * 22;
            boolean active = TABS.get(i).equals(tab);
            if (active) Hud.round(g, x + 10, ty, 70, 18, WHITE);
            else if (in(mx, my, x + 10, ty, 70, 18)) Hud.round(g, x + 10, ty, 70, 18, 0xFF262626);
            g.text(font, TABS.get(i), x + 18, ty + 5, active ? BLACK : 0xFFAAAAAA, false);
        }
        var list = modules();
        for (int i = 0; i < list.size(); i++) {
            Module m = list.get(i);
            int cx = cardX(i), cy = cardY(i);
            Hud.round(g, cx, cy, 124, 24, in(mx, my, cx, cy, 124, 24) ? 0xFF262626 : 0xFF171717);
            g.text(font, m.title, cx + 6, cy + 8, m.enabled ? WHITE : 0xFF777777, false);
            Hud.round(g, cx + 104, cy + 8, 16, 8, m.enabled ? WHITE : 0xFF404040);
            int knob = cx + (m.enabled ? 113 : 105);
            g.fill(knob, cy + 9, knob + 6, cy + 15, m.enabled ? BLACK : 0xFF999999);
        }
        if (tab.equals("Утилиты")) {
            Hud.round(g, x + 96, y + H - 30, 254, 20, in(mx, my, x + 96, y + H - 30, 254, 20) ? 0xFF333333 : 0xFF1F1F1F);
            g.text(font, "+/− предмет из руки в счётчике", x + 104, y + H - 24, WHITE, false);
        }
        g.centeredText(font, "ПКМ: настройки. Элементы HUD перетаскиваются мышью", width / 2, y + H + 6, 0xFFAAAAAA);
    }

    private boolean settings(Module m) {
        minecraft.gui.setScreen(new SettingsScreen(m));
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() > 1) return false;
        double mx = event.x(), my = event.y();
        if (event.button() == 1) {
            var cards = modules();
            for (int i = 0; i < cards.size(); i++)
                if (in(mx, my, cardX(i), cardY(i), 124, 24)) return settings(cards.get(i));
            if (!in(mx, my, x0(), y0(), W, H))
                for (Module m : Module.values())
                    if (m.enabled && in(mx, my, m.x, m.y, m.w, m.h)) return settings(m);
            return false;
        }
        for (int i = 0; i < TABS.size(); i++) {
            if (in(mx, my, x0() + 10, y0() + 36 + i * 22, 70, 18)) {
                tab = TABS.get(i);
                return true;
            }
        }
        var list = modules();
        for (int i = 0; i < list.size(); i++) {
            if (in(mx, my, cardX(i), cardY(i), 124, 24)) {
                list.get(i).enabled = !list.get(i).enabled;
                return true;
            }
        }
        if (tab.equals("Утилиты") && in(mx, my, x0() + 96, y0() + H - 30, 254, 20)) {
            var held = minecraft.player.getMainHandItem();
            if (!held.isEmpty() && !Config.items.remove(held.getItem())) Config.items.add(held.getItem());
            return true;
        }
        if (in(mx, my, x0(), y0(), W, H)) return true;
        for (Module m : Module.values()) {
            if (m.enabled && in(mx, my, m.x, m.y, m.w, m.h)) {
                dragged = m;
                dx = (int) mx - m.x;
                dy = (int) my - m.y;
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
