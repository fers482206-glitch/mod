package dev.pvphud;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvphud.properties");

    public static final List<Item> items = new ArrayList<>(
            List.of(Items.ARROW, Items.TOTEM_OF_UNDYING, Items.RAIL, Items.TNT_MINECART));

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            String list = p.getProperty("items");
            if (list != null) {
                items.clear();
                for (String id : list.split(",")) {
                    if (id.isBlank()) continue;
                    Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
                    if (item != Items.AIR) items.add(item);
                }
            }
            for (Module m : Module.values()) {
                String[] v = p.getProperty(m.name(), "").split(",");
                if (v.length < 3) continue;
                m.enabled = Boolean.parseBoolean(v[0]);
                m.x = Integer.parseInt(v[1]);
                m.y = Integer.parseInt(v[2]);
                if (v.length < 9) continue;
                m.scale = Integer.parseInt(v[3]);
                m.bg = Boolean.parseBoolean(v[4]);
                m.sound = Boolean.parseBoolean(v[5]);
                m.soundId = v[6];
                m.volume = Integer.parseInt(v[7]);
                m.value = Integer.parseInt(v[8]);
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("pvphud: " + e);
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Module m : Module.values()) p.setProperty(m.name(), String.join(",", "" + m.enabled, "" + m.x, "" + m.y, "" + m.scale,
                "" + m.bg, "" + m.sound, m.soundId, "" + m.volume, "" + m.value));
        p.setProperty("items", items.stream()
                .map(i -> BuiltInRegistries.ITEM.getKey(i).toString())
                .collect(Collectors.joining(",")));
        try (var out = Files.newOutputStream(FILE)) {
            p.store(out, null);
        } catch (IOException e) {
            System.err.println("pvphud: " + e);
        }
    }
}
