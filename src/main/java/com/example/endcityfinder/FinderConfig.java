package com.example.endcityfinder;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

public class FinderConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("endcityfinder.json");
    private static FinderConfig instance;

    public boolean enabled = true;
    public int minChests = 1;   // minimo de cofres en un chunk para avisar (1-20)
    public int volume = 30;     // volumen de la campana en % (0-100)
    public boolean trail = true; // rastro de particulas hacia el cofre

    public static FinderConfig get() {
        if (instance == null) load();
        return instance;
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                instance = GSON.fromJson(Files.readString(FILE), FinderConfig.class);
            }
        } catch (Exception e) {
            System.err.println("[EndCityFinder] No se pudo leer la config: " + e);
        }
        if (instance == null) instance = new FinderConfig();
        instance.minChests = Math.max(1, Math.min(20, instance.minChests));
        instance.volume = Math.max(0, Math.min(100, instance.volume));
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(get()));
        } catch (Exception e) {
            System.err.println("[EndCityFinder] No se pudo guardar la config: " + e);
        }
    }
}
