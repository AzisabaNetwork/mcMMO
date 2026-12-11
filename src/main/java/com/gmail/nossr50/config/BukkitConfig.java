package com.gmail.nossr50.config;

import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.util.LogUtils;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;

public abstract class BukkitConfig {
    boolean copyDefaults;
    protected final String fileName;
    protected final File configFile;
    protected YamlConfiguration defaultYamlConfig;
    protected YamlConfiguration config;
    protected @NotNull
    final File dataFolder;

    public BukkitConfig(@NotNull String fileName, @NotNull File dataFolder, boolean copyDefaults) {
        LogUtils.debug(mcMMO.p.getLogger(), "Initializing config: " + fileName);
        this.copyDefaults = copyDefaults;
        this.fileName = fileName;
        this.dataFolder = dataFolder;
        configFile = new File(dataFolder, fileName);
        this.defaultYamlConfig = loadDefaultConfig();
        this.config = initConfig();
        if (copyDefaults) {
            copyMissingDefaults();
        }
        LogUtils.debug(mcMMO.p.getLogger(), "Config initialized: " + fileName);
    }

    public BukkitConfig(@NotNull String fileName, @NotNull File dataFolder) {
        this(fileName, dataFolder, true);
    }

    public BukkitConfig(@NotNull String fileName) {
        this(fileName, mcMMO.p.getDataFolder());
    }

    public BukkitConfig(@NotNull String fileName, boolean copyDefaults) {
        this(fileName, mcMMO.p.getDataFolder(), copyDefaults);
    }

    /**
     * Saves the config to disk, with any defaults it is missing.
     */
    public void updateFile() {
        if (copyDefaults) {
            addMissingDefaults();
        }
        save();
    }

    private void save() {
        try {
            config.save(configFile);
        } catch (IOException e) {
            mcMMO.p.getLogger().log(Level.SEVERE, "Unable to save config file: " + fileName, e);
        }
    }

    /**
     * Adds the keys of the jar's template that the file on disk lacks, and saves only then.
     * <p>
     * The file used to be saved on every startup. Re-saving a commented YAML file is what
     * duplicated its comments over time (see {@link YamlCommentRepair}), and the write itself
     * slowed startup down, so an unchanged config is left as it is.
     */
    private void copyMissingDefaults() {
        if (addMissingDefaults()) {
            save();
        }
    }

    private boolean addMissingDefaults() {
        if (defaultYamlConfig == null) {
            return false;
        }
        boolean updated = false;
        for (String key : defaultYamlConfig.getKeys(true)) {
            if (!config.contains(key)) {
                config.set(key, defaultYamlConfig.get(key));
                updated = true;
            }
        }
        return updated;
    }

    /**
     * Reads the template config from the jar. It stays in memory: writing a copy to
     * {@code defaults/} on every startup served no one.
     */
    YamlConfiguration loadDefaultConfig() {
        try (InputStream inputStream = mcMMO.p.getResource(fileName)) {
            if (inputStream == null) {
                mcMMO.p.getLogger().severe("Unable to load default config: " + fileName);
                return null;
            }
            final YamlConfiguration defaults = new YamlConfiguration();
            defaults.load(new InputStreamReader(inputStream, StandardCharsets.UTF_8));
            return defaults;
        } catch (IOException | InvalidConfigurationException e) {
            mcMMO.p.getLogger().log(Level.SEVERE, "Unable to load default config: " + fileName, e);
        }
        return null;
    }

    YamlConfiguration initConfig() {
        if (!configFile.exists()) {
            LogUtils.debug(
                    mcMMO.p.getLogger(),
                    "User config file not found, copying a default config to disk: " + fileName);
            mcMMO.p.saveResource(fileName, false);
        }

        LogUtils.debug(mcMMO.p.getLogger(), "Loading config from disk: " + fileName);
        YamlConfiguration config = new YamlConfiguration();
        config.options().indent(4);
        config.options().parseComments(true);

        try {
            config.loadFromString(readRepairingComments());
        } catch (IOException | InvalidConfigurationException e) {
            mcMMO.p.getLogger().log(Level.SEVERE, "Unable to load config file: " + fileName, e);
        }

        return config;
    }

    /**
     * Reads the config file, collapsing comments that old versions duplicated, and writes the
     * repaired text back once.
     */
    private @NotNull String readRepairingComments() throws IOException {
        final Path path = configFile.toPath();
        // decoded like Bukkit does: malformed bytes are replaced instead of failing the load
        final String text = new String(Files.readAllBytes(path), StandardCharsets.UTF_8);
        final String repaired = YamlCommentRepair.collapseRepeatedComments(text);
        if (repaired != text) {
            Files.writeString(path, repaired, StandardCharsets.UTF_8);
            mcMMO.p.getLogger().info("Removed duplicated comments from " + fileName + " ("
                    + text.length() / 1024 + " KiB -> " + repaired.length() / 1024 + " KiB)");
        }
        return repaired;
    }

    protected abstract void loadKeys();

    protected boolean validateKeys() {
        return true;
    }

    protected boolean noErrorsInConfig(List<String> issues) {
        for (String issue : issues) {
            mcMMO.p.getLogger().warning(issue);
        }

        return issues.isEmpty();
    }

    protected void validate() {
        if (validateKeys()) {
            LogUtils.debug(mcMMO.p.getLogger(), "No errors found in " + fileName + "!");
        } else {
            mcMMO.p.getLogger()
                    .warning("Errors were found in " + fileName + "! mcMMO was disabled!");
            mcMMO.p.getServer().getPluginManager().disablePlugin(mcMMO.p);
            mcMMO.p.noErrorsInConfigFiles = false;
        }
    }

    public void backup() {
        LogUtils.debug(mcMMO.p.getLogger(),
                "You are using an old version of the " + fileName + " file.");
        LogUtils.debug(
                mcMMO.p.getLogger(),
                "Your old file has been renamed to " + fileName
                        + ".old and has been replaced by an updated version.");

        configFile.renameTo(new File(configFile.getPath() + ".old"));

        if (mcMMO.p.getResource(fileName) != null) {
            mcMMO.p.saveResource(fileName, true);
        }

        mcMMO.p.getLogger().warning("Reloading " + fileName + " with new values...");
        config = initConfig();
        loadKeys();
    }

    public File getFile() {
        return configFile;
    }
}