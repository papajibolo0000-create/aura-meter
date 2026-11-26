package com.aurameter.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/aurameter.properties — corner: top_right | top_left | bottom_right | bottom_left */
public final class AuraConfig {
    public static String corner = "top_right";
    public static boolean particles = true;
    public static boolean popups = true;

    public static void load() {
        Path p = FabricLoader.getInstance().getConfigDir().resolve("aurameter.properties");
        Properties props = new Properties();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p)) { props.load(r); }
            }
            corner = props.getProperty("corner", corner);
            particles = Boolean.parseBoolean(props.getProperty("particles", "true"));
            popups = Boolean.parseBoolean(props.getProperty("popups", "true"));
            props.setProperty("corner", corner);
            props.setProperty("particles", String.valueOf(particles));
            props.setProperty("popups", String.valueOf(popups));
            try (Writer w = Files.newBufferedWriter(p)) { props.store(w, "Aura Meter"); }
        } catch (Exception e) {
            System.err.println("[AuraMeter] config error: " + e);
        }
    }
}
