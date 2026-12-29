package dev.pvphud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;

public final class Hud {
    private static final int BG = 0x90101014, WHITE = 0xFFFFFFFF, ACCENT = 0xFF7C5CFF;
    private static final float[] last = new float[9], seconds = new float[9];
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    /** Оценивает оставшееся время КД по скорости его убывания. */
    public static void tick(Minecraft mc) {
        if (mc.player == null) return;
        for (int i = 0; i < 9; i++) {
            float now = mc.player.getCooldowns().getCooldownPercent(mc.player.getInventory().getItem(i), 0f);
            float step = last[i] - now;
            if (now <= 0) seconds[i] = 0;
            else if (step > 0) seconds[i] = now / step / 20f;
            last[i] = now;
        }
    }

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        countClicks(mc);
        for (Module m : Module.values()) if (m.enabled) draw(g, mc, m);
    }

    private static void countClicks(Minecraft mc) {
        long window = mc.getWindow().handle(), time = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, 0) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, 1) == GLFW.GLFW_PRESS;
        if (mc.gui.screen() == null) {
            if (l && !leftDown) left.add(time);
            if (r && !rightDown) right.add(time);
        }
        leftDown = l;
        rightDown = r;
        while (!left.isEmpty() && time - left.peek() > 1000) left.remove();
        while (!right.isEmpty() && time - right.peek() > 1000) right.remove();
    }

    private static void line(GuiGraphicsExtractor g, Minecraft mc, Module m, int row, String s) {
        int w = mc.font.width(s) + 8, y = m.y + row * 12;
        g.fill(m.x, y, m.x + w, y + 12, BG);
        g.text(mc.font, s, m.x + 4, y + 2, WHITE, true);
        m.w = Math.max(m.w, w);
        m.h = Math.max(m.h, (row + 1) * 12);
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Module m) {
        var p = mc.player;
        m.w = 40;
        m.h = 12;
        switch (m) {
            case FPS -> line(g, mc, m, 0, "FPS " + mc.getFps());
            case CPS -> line(g, mc, m, 0, "CPS " + left.size() + " | " + right.size());
            case ATTACK -> {
                float f = p.getAttackStrengthScale(0f);
                m.w = 40;
                m.h = 4;
                g.fill(m.x, m.y, m.x + 40, m.y + 4, BG);
                g.fill(m.x, m.y, m.x + (int) (40 * f), m.y + 4, f >= 1 ? 0xFF55FF88 : ACCENT);
            }
            case ITEMS -> {
                for (int i = 0; i < 9; i++) {
                    ItemStack stack = p.getInventory().getItem(i);
                    int x = m.x + i * 20;
                    g.fill(x, m.y, x + 18, m.y + 18, BG);
                    if (stack.isEmpty()) continue;
                    g.item(stack, x + 1, m.y + 1);
                    g.itemDecorations(mc.font, stack, x + 1, m.y + 1);
                    if (seconds[i] > 0) g.text(mc.font, String.format("%.1f", seconds[i]), x + 1, m.y + 20, ACCENT, true);
                }
                m.w = 180;
                m.h = 30;
            }
            case ARMOR -> {
                EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
                for (int i = 0; i < 4; i++) {
                    ItemStack stack = p.getItemBySlot(slots[i]);
                    int y = m.y + i * 18;
                    if (stack.isEmpty()) continue;
                    g.item(stack, m.x, y);
                    if (stack.getMaxDamage() > 0)
                        g.text(mc.font, String.valueOf(stack.getMaxDamage() - stack.getDamageValue()), m.x + 20, y + 4, WHITE, true);
                }
                m.w = 50;
                m.h = 72;
            }
            case EFFECTS -> {
                int row = 0;
                for (MobEffectInstance e : p.getActiveEffects()) {
                    int s = e.getDuration() / 20;
                    String time = e.isInfiniteDuration() ? "∞" : String.format("%d:%02d", s / 60, s % 60);
                    line(g, mc, m, row++, e.getEffect().value().getDisplayName().getString()
                            + " " + (e.getAmplifier() + 1) + "  " + time);
                }
            }
            case KEYS -> {
                var o = mc.options;
                key(g, mc, m.x + 20, m.y, 18, "W", o.keyUp.isDown());
                key(g, mc, m.x, m.y + 20, 18, "A", o.keyLeft.isDown());
                key(g, mc, m.x + 20, m.y + 20, 18, "S", o.keyDown.isDown());
                key(g, mc, m.x + 40, m.y + 20, 18, "D", o.keyRight.isDown());
                key(g, mc, m.x, m.y + 40, 28, "ЛКМ", o.keyAttack.isDown());
                key(g, mc, m.x + 30, m.y + 40, 28, "ПКМ", o.keyUse.isDown());
                m.w = 58;
                m.h = 58;
            }
        }
    }

    private static void key(GuiGraphicsExtractor g, Minecraft mc, int x, int y, int w, String s, boolean down) {
        g.fill(x, y, x + w, y + 18, down ? ACCENT : BG);
        g.text(mc.font, s, x + (w - mc.font.width(s)) / 2, y + 5, WHITE, false);
    }
}
