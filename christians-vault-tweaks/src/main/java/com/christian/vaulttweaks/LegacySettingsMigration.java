package com.christian.vaulttweaks;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

/** Carries settings saved under the mod's previous name over to the current name. */
public final class LegacySettingsMigration {
    private static final String LEGACY_SERVER_CONFIG = "vaultpause-server.toml";
    private static final String SERVER_CONFIG = VaultTweaksMod.MOD_ID + "-server.toml";
    private static final String LEGACY_RENAME_OPTION = "vaultpause:rename_vault_terms";
    private static final String RENAME_OPTION = VaultTweaksMod.MOD_ID + ":rename_vault_terms";

    private LegacySettingsMigration() {
    }

    /** Copies the old world server config if the new one does not exist. The spec keys are unchanged. */
    public static void migrateServerConfig(Path serverConfigDir) {
        Path legacy = serverConfigDir.resolve(LEGACY_SERVER_CONFIG);
        Path current = serverConfigDir.resolve(SERVER_CONFIG);
        if (!Files.isRegularFile(legacy) || Files.exists(current)) {
            return;
        }
        try {
            Files.copy(legacy, current);
            VaultTweaksMod.LOGGER.info("Copied server config from {} to {}", legacy, current);
        } catch (IOException e) {
            VaultTweaksMod.LOGGER.error("Failed to copy server config from {} to {}", legacy, current, e);
        }
    }

    public static void migrateClientOptions() {
        migrateClientOptions(Paths.get("vault-settings", "vaultOptions.json"));
    }

    /** Moves the saved rename toggle to the new option key before Vault reads the file. */
    public static void migrateClientOptions(Path file) {
        if (!Files.isRegularFile(file)) {
            return;
        }
        Path tmp = null;
        try {
            JsonElement parsed;
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                parsed = JsonParser.parseReader(reader);
            }
            if (parsed == null || !parsed.isJsonObject()) {
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonObject values = root.has("options") && root.get("options").isJsonObject()
                    ? root.getAsJsonObject("options")
                    : root;
            if (!values.has(LEGACY_RENAME_OPTION)) {
                return;
            }
            JsonElement legacy = values.remove(LEGACY_RENAME_OPTION);
            if (!values.has(RENAME_OPTION)) {
                values.add(RENAME_OPTION, legacy);
            }
            tmp = Files.createTempFile(file.toAbsolutePath().getParent(), ".vaultOptions", ".tmp");
            Files.writeString(tmp, new GsonBuilder().setPrettyPrinting().serializeNulls().create().toJson(root),
                    StandardCharsets.UTF_8);
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (IOException atomicFailed) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
            VaultTweaksMod.LOGGER.info("Migrated the rename toggle in {} to {}", file, RENAME_OPTION);
        } catch (Exception e) {
            VaultTweaksMod.LOGGER.error("Failed to migrate the rename toggle in {}", file, e);
        } finally {
            if (tmp != null) {
                try {
                    Files.deleteIfExists(tmp);
                } catch (IOException ignored) {
                }
            }
        }
    }
}
