package dev.pvphud;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;
import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Hud {
    private static int BG = 0xA0000000;
    private static final int WHITE = 0xFFFFFFFF, ACCENT = 0xFFFFFFFF;
    private record Cd(ItemStack stack, float percent, float seconds) {}
    private static final Map<Identifier, Cd> cooldowns = new LinkedHashMap<>();
    private static final ArrayDeque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
    private static boolean leftDown, rightDown;

    private static BlockPos death;
    private static String deathWorld;
    private static long start;
    private static int deaths;
    private static boolean wasDead, sprinting;

    private static int count(Minecraft mc, Item item) {
        var inv = mc.player.getInventory();
        int n = 0;
        for (int i = 0; i < inv.getContainerSize(); i++)
            if (inv.getItem(i).is(item)) n += inv.getItem(i).getCount();
        return n;
    }

    private static boolean wasHurt, wasHungry;

    public static void play(Minecraft mc, Module m) {
        if (!m.sound) return;
        var sound = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(m.soundId));
        if (sound != null) mc.getSoundManager().play(SimpleSoundInstance.forUI(sound, 1f, m.volume / 100f));
    }

    /** Оценивает оставшееся время КД по скорости его убывания. */
    public static void tick(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            death = null;
            start = 0;
            deaths = 0;
            wasDead = false;
            cooldowns.clear();
            return;
        }
        if (start == 0) start = System.currentTimeMillis();
        if (Module.SPRINT.enabled && mc.gui.screen() == null && mc.options.keyUp.isDown()) {
            mc.options.keySprint.setDown(true);
            sprinting = true;
        } else if (sprinting) {
            mc.options.keySprint.setDown(false);
            sprinting = false;
        }
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead) {
            death = mc.player.blockPosition();
            deathWorld = mc.level.dimension().identifier().toString();
            deaths++;
        }
        wasDead = dead;
        var inv = mc.player.getInventory();
        var cds = mc.player.getCooldowns();
        Map<Identifier, ItemStack> active = new LinkedHashMap<>();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack stack = inv.getItem(i);
            if (!stack.isEmpty() && cds.getCooldownPercent(stack, 0f) > 0)
                active.putIfAbsent(cds.getCooldownGroup(stack), stack);
        }
        boolean finished = cooldowns.keySet().removeIf(group -> !active.containsKey(group));
        if (finished && Module.READY.enabled) play(mc, Module.READY);
        boolean hurt = mc.player.getHealth() <= Module.LOWHP.value * 2;
        if (hurt && !wasHurt && Module.LOWHP.enabled) play(mc, Module.LOWHP);
        wasHurt = hurt;
        boolean hungry = mc.player.getFoodData().getFoodLevel() <= Module.FOOD.value;
        if (hungry && !wasHungry && Module.FOOD.enabled) play(mc, Module.FOOD);
        wasHungry = hungry;
        active.forEach((group, stack) -> {
            float now = cds.getCooldownPercent(stack, 0f);
            Cd old = cooldowns.get(group);
            float left = old == null ? 0 : old.seconds();
            if (old != null && old.percent() > now) left = now / (old.percent() - now) / 20f;
            cooldowns.put(group, new Cd(stack, now, left));
        });
    }

    public static void render(GuiGraphicsExtractor g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gui.hud.isHidden()) return;
        countClicks(mc);
        for (Module m : Module.values()) {
            if (!m.enabled) continue;
            m.x = Math.max(0, Math.min(m.x, g.guiWidth() - m.w));
            BG = m.bg ? 0xA0000000 : 0;
            float k = m.scale / 100f;
            g.pose().pushMatrix();
            g.pose().translate(m.x, m.y);
            g.pose().scale(k, k);
            g.pose().translate(-m.x, -m.y);
            draw(g, mc, m);
            g.pose().popMatrix();
            m.w = (int) (m.w * k);
            m.h = (int) (m.h * k);
        }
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

    /** Прямоугольник со скруглёнными углами. */
    public static void round(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 2, y, x + w - 2, y + 1, color);
        g.fill(x + 1, y + 1, x + w - 1, y + 2, color);
        g.fill(x, y + 2, x + w, y + h - 2, color);
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, color);
        g.fill(x + 2, y + h - 1, x + w - 2, y + h, color);
    }

    private static void line(GuiGraphicsExtractor g, Minecraft mc, Module m, int row, String s) {
        int w = mc.font.width(s) + 12, y = m.y + row * 15;
        round(g, m.x, y, w, 14, BG);
        g.fill(m.x + 3, y + 3, m.x + 4, y + 11, WHITE);
        g.text(mc.font, s, m.x + 8, y + 3, WHITE, true);
        m.w = Math.max(m.w, w);
        m.h = Math.max(m.h, row * 15 + 14);
    }

    private static void draw(GuiGraphicsExtractor g, Minecraft mc, Module m) {
        var p = mc.player;
        m.w = 40;
        m.h = 12;
        switch (m) {
            case WATERMARK -> line(g, mc, m, 0, "NOIR  |  " + p.getName().getString() + "  |  " + mc.getFps() + " fps");
            case LIST -> {
                var on = java.util.Arrays.stream(Module.values())
                        .filter(x -> x.enabled && x != Module.LIST && x != Module.WATERMARK)
                        .sorted((a, b) -> mc.font.width(b.title) - mc.font.width(a.title)).toList();
                int widest = on.isEmpty() ? 40 : mc.font.width(on.get(0).title) + 9;
                int row = 0;
                for (Module x : on) {
                    int w = mc.font.width(x.title) + 9, lx = m.x + widest - w, y = m.y + row++ * 11;
                    g.fill(lx, y, lx + w, y + 11, BG);
                    g.fill(lx + w - 2, y, lx + w, y + 11, WHITE);
                    g.text(mc.font, x.title, lx + 3, y + 2, WHITE, true);
                }
                m.w = widest;
                m.h = Math.max(11, row * 11);
            }
            case SPRINT -> line(g, mc, m, 0, "Авто-бег");
            case PING -> {
                var info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(p.getUUID());
                line(g, mc, m, 0, "Пинг " + (info == null ? 0 : info.getLatency()) + " мс");
            }
            case CLOCK -> line(g, mc, m, 0, java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm")));
            case SPEED -> line(g, mc, m, 0, String.format("%.1f блок/с", Math.hypot(p.getX() - p.xo, p.getZ() - p.zo) * 20));
            case DIRECTION -> line(g, mc, m, 0, "Курс: " + p.getDirection().getName());
            case MEMORY -> {
                Runtime r = Runtime.getRuntime();
                line(g, mc, m, 0, "ОЗУ " + (r.totalMemory() - r.freeMemory()) / 1048576 + " МБ");
            }
            case SERVER -> {
                var server = mc.getCurrentServer();
                line(g, mc, m, 0, server == null ? "Одиночная игра" : server.ip);
            }
            case COORDS -> line(g, mc, m, 0, "XYZ " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ());
            case DEATH -> {
                if (death == null) line(g, mc, m, 0, "Смерть: нет");
                else {
                    line(g, mc, m, 0, "Смерть: " + death.getX() + " " + death.getY() + " " + death.getZ());
                    boolean same = mc.level.dimension().identifier().toString().equals(deathWorld);
                    line(g, mc, m, 1, same ? (int) Math.sqrt(p.blockPosition().distSqr(death)) + " блоков" : "другое измерение");
                }
            }
            case READY -> { }
            case LOWHP -> {
                if (p.getHealth() <= m.value * 2) line(g, mc, m, 0, "Мало здоровья!");
            }
            case FOOD -> {
                if (p.getFoodData().getFoodLevel() <= m.value) line(g, mc, m, 0, "Пора поесть");
            }
            case DURABILITY -> {
                int row = 0;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    ItemStack s = p.getItemBySlot(slot);
                    if (s.getMaxDamage() > 0 && s.getMaxDamage() - s.getDamageValue() < s.getMaxDamage() * m.value / 100)
                        line(g, mc, m, row++, "Почти сломано: " + s.getHoverName().getString());
                }
            }
            case COUNTER -> {
                int row = 0;
                for (Item item : Config.items) {
                    int y = m.y + row++ * 18;
                    String n = String.valueOf(count(mc, item));
                    g.fill(m.x, y, m.x + 22 + mc.font.width(n) + 4, y + 18, BG);
                    g.item(new ItemStack(item), m.x + 1, y + 1);
                    g.text(mc.font, n, m.x + 22, y + 5, WHITE, true);
                }
                m.w = 52;
                m.h = Math.max(18, row * 18);
            }
            case SESSION -> {
                long s = (System.currentTimeMillis() - start) / 1000;
                line(g, mc, m, 0, String.format("Время %d:%02d", s / 60, s % 60));
                line(g, mc, m, 1, "Смертей " + deaths);
            }
            case FPS -> line(g, mc, m, 0, "FPS " + mc.getFps());
            case CPS -> line(g, mc, m, 0, "CPS " + left.size() + " | " + right.size());
            case ATTACK -> {
                float f = p.getAttackStrengthScale(0f);
                m.w = 40;
                m.h = 4;
                g.fill(m.x, m.y, m.x + 40, m.y + 4, BG);
                g.fill(m.x, m.y, m.x + (int) (40 * f), m.y + 4, f >= 1 ? WHITE : 0xFF808080);
            }
            case ITEMS -> {
                int i = 0;
                for (Cd cd : cooldowns.values()) {
                    int x = m.x + i++ * 24;
                    g.fill(x, m.y, x + 22, m.y + 30, BG);
                    g.item(cd.stack(), x + 3, m.y + 2);
                    g.itemDecorations(mc.font, cd.stack(), x + 3, m.y + 2);
                    String time = cd.seconds() > 0 ? String.format("%.1f", cd.seconds()) : "...";
                    g.text(mc.font, time, x + (22 - mc.font.width(time)) / 2, m.y + 20, WHITE, true);
                }
                m.w = Math.max(22, i * 24);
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
        g.text(mc.font, s, x + (w - mc.font.width(s)) / 2, y + 5, down ? 0xFF000000 : WHITE, false);
    }
}
