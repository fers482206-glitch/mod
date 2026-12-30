package dev.pvphud;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayList;
import java.util.List;

public class SettingsScreen extends Screen {
    private static final int W = 240, ROWS = 6;
    private final Module m;
    private String search = "";
    private int scroll;

    public SettingsScreen(Module m) {
        super(Component.literal(m.title));
        this.m = m;
    }

    private record Row(String text, Runnable left, Runnable right) {}

    private static int step(int v, int delta, int min, int max) {
        return Math.clamp(v + delta, min, max);
    }

    private List<Row> rows() {
        var rows = new ArrayList<Row>();
        rows.add(new Row("Включено: " + yes(m.enabled), () -> m.enabled = !m.enabled, () -> m.enabled = !m.enabled));
        if (m != Module.READY) {
            rows.add(new Row("Размер: " + m.scale + "%  (ЛКМ +, ПКМ −)",
                    () -> m.scale = step(m.scale, 10, 50, 200), () -> m.scale = step(m.scale, -10, 50, 200)));
            rows.add(new Row("Фон: " + yes(m.bg), () -> m.bg = !m.bg, () -> m.bg = !m.bg));
        }
        if (m == Module.DURABILITY || m == Module.LOWHP || m == Module.FOOD) {
            String name = m == Module.DURABILITY ? "Порог, %: " : m == Module.LOWHP ? "Порог, сердец: " : "Порог голода: ";
            rows.add(new Row(name + m.value, () -> m.value = step(m.value, 1, 1, 50), () -> m.value = step(m.value, -1, 1, 50)));
        }
        if (m.hasSound()) {
            rows.add(new Row("Звук: " + yes(m.sound), () -> m.sound = !m.sound, () -> m.sound = !m.sound));
            rows.add(new Row("Громкость: " + m.volume + "%",
                    () -> m.volume = step(m.volume, 10, 10, 100), () -> m.volume = step(m.volume, -10, 10, 100)));
        }
        return rows;
    }

    private static String yes(boolean b) {
        return b ? "да" : "нет";
    }

    private List<String> sounds() {
        return BuiltInRegistries.SOUND_EVENT.keySet().stream().map(Object::toString)
                .filter(s -> s.contains(search)).sorted().toList();
    }

    private int x0() { return width / 2 - W / 2; }
    private int listY() { return 40 + rows().size() * 18 + 14; }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        int x = x0(), y = 24;
        g.centeredText(font, m.title, width / 2, 10, 0xFFFFFFFF);
        for (Row row : rows()) {
            Hud.round(g, x, y, W, 16, 0xF0141414);
            g.text(font, row.text(), x + 6, y + 4, 0xFFFFFFFF, false);
            y += 18;
        }
        if (m.hasSound()) {
            g.text(font, "Поиск звука: " + search + "_", x, listY() - 12, 0xFFFFFFFF, true);
            var list = sounds();
            for (int i = 0; i < ROWS && i + scroll < list.size(); i++) {
                String id = list.get(i + scroll);
                boolean selected = id.equals(m.soundId);
                Hud.round(g, x, listY() + i * 14, W, 13, selected ? 0xFFFFFFFF : 0xF0141414);
                g.text(font, id.replace("minecraft:", ""), x + 6, listY() + i * 14 + 3, selected ? 0xFF000000 : 0xFFAAAAAA, false);
            }
        }
        g.centeredText(font, "Esc: назад", width / 2, height - 12, 0xFFAAAAAA);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (mx < x0() || mx >= x0() + W || event.button() > 1) return false;
        var rows = rows();
        int i = (int) Math.floor((my - 24) / 18);
        if (i >= 0 && i < rows.size()) {
            (event.button() == 0 ? rows.get(i).left() : rows.get(i).right()).run();
            return true;
        }
        int s = (int) Math.floor((my - listY()) / 14);
        var list = sounds();
        if (m.hasSound() && s >= 0 && s < ROWS && s + scroll < list.size()) {
            m.soundId = list.get(s + scroll);
            Hud.play(minecraft, m);
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.clamp(scroll - (int) Math.signum(sy) * 3, 0, Math.max(0, sounds().size() - ROWS));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        search += Character.toString(event.codepoint()).toLowerCase();
        scroll = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_BACKSPACE && !search.isEmpty()) {
            search = search.substring(0, search.length() - 1);
            scroll = 0;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Config.save();
        minecraft.gui.setScreen(new MenuScreen());
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
