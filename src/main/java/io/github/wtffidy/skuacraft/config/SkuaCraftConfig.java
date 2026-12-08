package io.github.wtffidy.skuacraft.config;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class SkuaCraftConfig {
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("skuacraft-client.properties");
    private static final Properties VALUES = new Properties();
    public static volatile int MAX_RUNNING_SESSIONS = 6;
    public static volatile String PLAYER_HOST_EXECUTABLE = "config/skuacraft/player-host/SkuaCraft.PlayerHost.exe";

    private SkuaCraftConfig() { }

    public static synchronized void load() {
        try {
            if (Files.exists(CONFIG_FILE)) {
                try (var stream = Files.newInputStream(CONFIG_FILE)) {
                    VALUES.load(stream);
                }
            }
            MAX_RUNNING_SESSIONS = parseInt(VALUES.getProperty("player.maxRunningSessions"), 6, 1, 12);
            PLAYER_HOST_EXECUTABLE = VALUES.getProperty("player.playerHostExecutable", PLAYER_HOST_EXECUTABLE).trim();
            VALUES.setProperty("player.maxRunningSessions", Integer.toString(MAX_RUNNING_SESSIONS));
            VALUES.setProperty("player.playerHostExecutable", PLAYER_HOST_EXECUTABLE);
            try (var stream = Files.newOutputStream(CONFIG_FILE)) {
                VALUES.store(stream, "SkuaCraft client configuration");
            }
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load SkuaCraft configuration: " + CONFIG_FILE, exception);
        }
    }

    private static int parseInt(String value, int fallback, int minimum, int maximum) {
        try {
            return Math.max(minimum, Math.min(maximum, Integer.parseInt(value)));
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    public static Path getPlayerHostExecutable(Path gameDirectory) {
        Path configuredPath = Path.of(PLAYER_HOST_EXECUTABLE);
        return configuredPath.isAbsolute() ? configuredPath.normalize() : gameDirectory.resolve(configuredPath).normalize();
    }
}
