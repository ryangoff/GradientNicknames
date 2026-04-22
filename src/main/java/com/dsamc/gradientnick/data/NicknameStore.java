package com.dsamc.gradientnick.data;

import com.dsamc.gradientnick.model.StoredNickname;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class NicknameStore {
    private final JavaPlugin plugin;
    private final File file;
    private final Map<UUID, StoredNickname> nicknames = new HashMap<>();

    public NicknameStore(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        nicknames.clear();
        if (!file.exists()) {
            return;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection section = config.getConfigurationSection("players");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                String gradientId = section.getString(key + ".gradient");
                String nickname = section.getString(key + ".nickname");
                boolean rawFormat = section.getBoolean(key + ".raw-format", false);
                if (gradientId != null && nickname != null) {
                    nicknames.put(uuid, new StoredNickname(gradientId, nickname, rawFormat));
                }
            } catch (IllegalArgumentException ignored) {
                plugin.getLogger().warning("Skipping invalid UUID in data.yml: " + key);
            }
        }
    }

    public void save() {
        YamlConfiguration config = new YamlConfiguration();
        for (Map.Entry<UUID, StoredNickname> entry : nicknames.entrySet()) {
            String path = "players." + entry.getKey();
            config.set(path + ".gradient", entry.getValue().gradientId());
            config.set(path + ".nickname", entry.getValue().nickname());
            config.set(path + ".raw-format", entry.getValue().rawFormat());
        }

        try {
            config.save(file);
        } catch (IOException exception) {
            plugin.getLogger().severe("Could not save data.yml: " + exception.getMessage());
        }
    }

    public StoredNickname get(UUID uuid) {
        return nicknames.get(uuid);
    }

    public void put(UUID uuid, StoredNickname nickname) {
        nicknames.put(uuid, nickname);
        save();
    }

    public void remove(UUID uuid) {
        nicknames.remove(uuid);
        save();
    }
}
