package com.gmail.nossr50.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.gmail.nossr50.mcMMO;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.logging.Logger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BukkitConfigTest {
    private static final String FILE_NAME = "sample.yml";
    private static final String TEMPLATE = """
            # General settings
            General:
                # Turns it on
                Enabled: true
                Limit: 5
            """;

    @TempDir
    Path dataFolder;

    private mcMMO previousPlugin;

    @BeforeEach
    void setUp() {
        previousPlugin = mcMMO.p;
        mcMMO.p = mock(mcMMO.class);
        when(mcMMO.p.getLogger()).thenReturn(Logger.getLogger(BukkitConfigTest.class.getName()));
        when(mcMMO.p.getDataFolder()).thenReturn(dataFolder.toFile());
        when(mcMMO.p.getResource(FILE_NAME)).thenAnswer(invocation ->
                new ByteArrayInputStream(TEMPLATE.getBytes(StandardCharsets.UTF_8)));
        doAnswer(invocation -> {
            Files.writeString(dataFolder.resolve(FILE_NAME), TEMPLATE);
            return null;
        }).when(mcMMO.p).saveResource(anyString(), anyBoolean());
    }

    @AfterEach
    void tearDown() {
        mcMMO.p = previousPlugin;
    }

    @Test
    void loadingAnUpToDateConfigShouldNotRewriteIt() throws IOException {
        // Given - a config on disk that already has every key, last written long ago
        final Path file = dataFolder.resolve(FILE_NAME);
        Files.writeString(file, TEMPLATE);
        final FileTime written = FileTime.fromMillis(1_000_000L);
        Files.setLastModifiedTime(file, written);

        // When - the config is loaded at startup
        final SampleConfig config = new SampleConfig();

        // Then - the file was read but not saved again
        assertThat(config.getConfig().getInt("General.Limit")).isEqualTo(5);
        assertThat(Files.getLastModifiedTime(file)).isEqualTo(written);
        assertThat(Files.readString(file)).isEqualTo(TEMPLATE);
        // And - no copy of the template is written to defaults/
        assertThat(dataFolder.resolve("defaults")).doesNotExist();
    }

    @Test
    void loadingAConfigWithoutANewKeyShouldAddItAndKeepUserValues() throws IOException {
        // Given - a config from an older version, with a changed value and without Limit
        final Path file = dataFolder.resolve(FILE_NAME);
        Files.writeString(file, "General:\n    Enabled: false\n");

        // When - the config is loaded at startup
        new SampleConfig();

        // Then - the missing key is saved and the user's value is kept
        final String saved = Files.readString(file);
        assertThat(saved).contains("Limit: 5").contains("Enabled: false");
    }

    @Test
    void loadingAConfigWithDuplicatedCommentsShouldRepairIt() throws IOException {
        // Given - a config whose comments were duplicated by many saves
        final Path file = dataFolder.resolve(FILE_NAME);
        Files.writeString(file, TEMPLATE.replace("    # Turns it on\n",
                "    # Turns it on\n".repeat(200)));

        // When - the config is loaded at startup
        final SampleConfig config = new SampleConfig();

        // Then - the comment is left once and the values are intact
        assertThat(Files.readString(file)).isEqualTo(TEMPLATE);
        assertThat(config.getConfig().getBoolean("General.Enabled")).isTrue();
    }

    private static final class SampleConfig extends BukkitConfig {
        SampleConfig() {
            super(FILE_NAME);
        }

        @Override
        protected void loadKeys() {
        }

        org.bukkit.configuration.file.YamlConfiguration getConfig() {
            return config;
        }
    }
}
