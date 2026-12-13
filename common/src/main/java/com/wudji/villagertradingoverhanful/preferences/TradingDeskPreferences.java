package com.wudji.villagertradingoverhanful.preferences;

import com.wudji.villagertradingoverhanful.Constants;
import com.wudji.villagertradingoverhanful.platform.Services;
import com.wudji.villagertradingoverhanful.settings.TradingDeskSettings;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Properties;
import java.util.Set;

public final class TradingDeskPreferences {

    private static final String LEGACY_FILE_NAME = "villager-trading-desk.properties";
    private static final String FAVORITES_FILE_NAME = "villager-trading-desk-favorites.properties";
    private static final Set<String> FAVORITES = new HashSet<>();
    private static final int DEFAULT_AMOUNT = 1;
    private static int amount = DEFAULT_AMOUNT;

    private TradingDeskPreferences() {
    }

    public static void load() {
        FAVORITES.clear();
        Services.PLATFORM.loadConfig();
        Path favoritesFile = favoritesFile();
        if (!Files.exists(favoritesFile)) {
            migrateLegacyFavorites(favoritesFile);
        }
        readFavorites(favoritesFile);
    }

    public static int getBatchLimit() {
        return TradingDeskSettings.getBatchLimit();
    }

    public static boolean shouldHideUnavailable() {
        return TradingDeskSettings.shouldHideUnavailable();
    }

    public static int getAmount() {
        return amount;
    }

    public static void setAmount(int value) {
        int clamped = Math.max(1, Math.min(999, value));
        if (clamped == amount) {
            return;
        }
        amount = clamped;
        saveFavorites();
    }

    public static boolean isFavorite(String key) {
        return FAVORITES.contains(key);
    }

    public static void toggleFavorite(String key) {
        if (!FAVORITES.add(key)) {
            FAVORITES.remove(key);
        }
        saveFavorites();
    }

    public static void save() {
        saveFavorites();
        Services.PLATFORM.saveConfig();
    }

    private static void readFavorites(Path file) {
        if (!Files.exists(file)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            properties.load(input);
            addFavorites(properties.getProperty("favorites", ""));
            readAmount(properties.getProperty("amount"));
        } catch (IOException exception) {
            Constants.LOG.warn("Could not read villager trading desk favorites", exception);
        }
    }

    private static void readAmount(String storedAmount) {
        if (storedAmount == null || storedAmount.isBlank()) {
            return;
        }
        try {
            amount = Math.max(1, Math.min(999, Integer.parseInt(storedAmount.trim())));
        } catch (NumberFormatException exception) {
            amount = DEFAULT_AMOUNT;
        }
    }

    private static void migrateLegacyFavorites(Path favoritesFile) {
        Path legacyFile = configDir().resolve(LEGACY_FILE_NAME);
        if (!Files.exists(legacyFile)) {
            return;
        }
        Properties properties = new Properties();
        try (InputStream input = Files.newInputStream(legacyFile)) {
            properties.load(input);
            addFavorites(properties.getProperty("favorites", ""));
            saveFavorites(favoritesFile);
        } catch (IOException exception) {
            Constants.LOG.warn("Could not migrate villager trading desk favorites", exception);
        }
    }

    private static void addFavorites(String storedFavorites) {
        for (String key : storedFavorites.split(",")) {
            if (!key.isBlank()) {
                FAVORITES.add(key);
            }
        }
    }

    private static void saveFavorites() {
        saveFavorites(favoritesFile());
    }

    private static void saveFavorites(Path file) {
        Properties properties = new Properties();
        properties.setProperty("favorites", String.join(",", FAVORITES));
        properties.setProperty("amount", Integer.toString(amount));
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                properties.store(output, "Villager Trading Desk favorites");
            }
        } catch (IOException exception) {
            Constants.LOG.warn("Could not save villager trading desk favorites", exception);
        }
    }

    private static Path favoritesFile() {
        return configDir().resolve(FAVORITES_FILE_NAME);
    }

    private static Path configDir() {
        return Services.PLATFORM.getConfigDir();
    }
}
