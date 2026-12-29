package dev.pvphud;

import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class Config {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("pvphud.properties");

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            for (Module m : Module.values()) {
                String[] v = p.getProperty(m.name(), "").split(",");
                if (v.length != 3) continue;
                m.enabled = Boolean.parseBoolean(v[0]);
                m.x = Integer.parseInt(v[1]);
                m.y = Integer.parseInt(v[2]);
            }
        } catch (IOException | NumberFormatException e) {
            System.err.println("pvphud: " + e);
        }
    }

    public static void save() {
        Properties p = new Properties();
        for (Module m : Module.values()) p.setProperty(m.name(), m.enabled + "," + m.x + "," + m.y);
        try (var out = Files.newOutputStream(FILE)) {
            p.store(out, null);
        } catch (IOException e) {
            System.err.println("pvphud: " + e);
        }
    }
}
