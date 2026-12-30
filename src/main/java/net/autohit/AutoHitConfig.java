package net.autohit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The mod's only file: config/autohit.json.
 * It stores the on/off switch, the settings and the list of allowed server addresses.
 * The mod never reads, writes or sends game logs or chat.
 */
public final class AutoHitConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("autohit.json");

    private static AutoHitConfig instance;

    public boolean enabled = false;
    /** Hits only land when the attack bar is at least this full (0-100 percent). */
    public int cooldownGate = 100;
    /** 100 = never misses; 50 = misses about 2 hits in 10. Also adds small human timing. */
    public int humanize = 100;
    public boolean weaponOnly = false;
    public boolean allowSingleplayer = true;
    public List<String> allowedServers = new ArrayList<>();
    /** Entity type id -> ticked or not. Types that are not in the map count as ticked. */
    public Map<String, Boolean> targets = new LinkedHashMap<>();

    public static AutoHitConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static AutoHitConfig load() {
        if (Files.exists(PATH)) {
            try (Reader reader = Files.newBufferedReader(PATH, StandardCharsets.UTF_8)) {
                AutoHitConfig loaded = GSON.fromJson(reader, AutoHitConfig.class);
                if (loaded != null) {
                    if (loaded.allowedServers == null) {
                        loaded.allowedServers = new ArrayList<>();
                    }
                    if (loaded.targets == null) {
                        loaded.targets = new LinkedHashMap<>();
                    }
                    loaded.cooldownGate = Math.max(0, Math.min(100, loaded.cooldownGate));
                    loaded.humanize = Math.max(0, Math.min(100, loaded.humanize));
                    return loaded;
                }
            } catch (IOException | JsonParseException e) {
                // A broken config file should never stop the game: start fresh.
            }
        }
        AutoHitConfig fresh = new AutoHitConfig();
        fresh.save();
        return fresh;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            try (Writer writer = Files.newBufferedWriter(PATH, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            // Ignore write errors; settings still work for this session.
        }
    }

    public boolean isTargetEnabled(String entityTypeId) {
        Boolean value = targets.get(entityTypeId);
        return value == null || value;
    }

    public void setTargetEnabled(String entityTypeId, boolean on) {
        targets.put(entityTypeId, on);
        save();
    }
}
