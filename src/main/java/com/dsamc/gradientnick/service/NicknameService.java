package com.dsamc.gradientnick.service;

import com.dsamc.gradientnick.GradientNickPlugin;
import com.dsamc.gradientnick.data.NicknameStore;
import com.dsamc.gradientnick.hook.EssentialsHook;
import com.dsamc.gradientnick.model.GradientDefinition;
import com.dsamc.gradientnick.model.StoredNickname;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

public final class NicknameService {
    private static final int MAX_VISIBLE_LENGTH = 64;
    private static final String RAW_GRADIENT_ID = "__raw__";

    private final GradientNickPlugin plugin;
    private final NicknameStore nicknameStore;
    private final EssentialsHook essentialsHook;
    private final GradientFormatter formatter = new GradientFormatter();
    private final LegacyComponentSerializer serializer = LegacyComponentSerializer.legacySection();
    private final Map<String, GradientDefinition> gradients = new LinkedHashMap<>();

    public NicknameService(GradientNickPlugin plugin, NicknameStore nicknameStore, EssentialsHook essentialsHook) {
        this.plugin = plugin;
        this.nicknameStore = nicknameStore;
        this.essentialsHook = essentialsHook;
        loadGradients();
    }

    public void reload() {
        loadGradients();
        applyToOnlinePlayers();
    }

    public void applyToOnlinePlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            reapply(player);
        }
    }

    public void reapply(Player player) {
        StoredNickname stored = nicknameStore.get(player.getUniqueId());
        if (stored == null) {
            return;
        }

        ApplyResult result = stored.rawFormat()
            ? applyRaw(player, stored.nickname(), false)
            : apply(player, stored.gradientId(), stored.nickname(), false);
        if (!result.success()) {
            clear(player);
        }
    }

    public ApplyResult apply(Player player, String gradientId, String rawNickname, boolean persist) {
        GradientDefinition gradient = gradients.get(gradientId.toLowerCase(Locale.ROOT));
        if (gradient == null) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.invalid-gradient", "&cThat gradient does not exist."));
        }

        String permission = gradient.permission();
        if (permission != null && !permission.isBlank() && !player.hasPermission(permission)) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.no-gradient-permission", "&cYou cannot use that gradient."));
        }

        String sanitized = ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', rawNickname));
        if (sanitized == null || sanitized.isBlank()) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.empty-nickname", "&cYour nickname cannot be empty."));
        }

        if (sanitized.length() > MAX_VISIBLE_LENGTH) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.too-long", "&cNicknames may only be %max% visible characters.")
                .replace("%max%", String.valueOf(MAX_VISIBLE_LENGTH)));
        }

        String formatted = formatter.apply(gradient.colors(), sanitized);
        applyFormatted(player, formatted);

        if (persist) {
            nicknameStore.put(player.getUniqueId(), new StoredNickname(gradient.id(), sanitized, false));
        }

        String message = plugin.getConfig().getString("messages.applied", "&aApplied &f%gradient% &ato &f%nickname%&a.")
            .replace("%gradient%", gradient.id())
            .replace("%nickname%", sanitized);
        return new ApplyResult(true, message);
    }

    public ApplyResult applyRaw(Player player, String rawFormattedNickname, boolean persist) {
        String visibleText = formatter.stripFormatting(rawFormattedNickname);
        if (visibleText.isBlank()) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.empty-nickname", "&cYour nickname cannot be empty."));
        }

        if (visibleText.length() > MAX_VISIBLE_LENGTH) {
            return new ApplyResult(false, plugin.getConfig().getString("messages.too-long", "&cNicknames may only be %max% visible characters.")
                .replace("%max%", String.valueOf(MAX_VISIBLE_LENGTH)));
        }

        String formatted = formatter.normalizeFormattedInput(rawFormattedNickname);
        applyFormatted(player, formatted);

        if (persist) {
            nicknameStore.put(player.getUniqueId(), new StoredNickname(RAW_GRADIENT_ID, rawFormattedNickname, true));
        }

        String message = plugin.getConfig().getString("messages.applied-raw", "&aApplied your custom formatted nickname: &f%nickname%&a.")
            .replace("%nickname%", visibleText);
        return new ApplyResult(true, message);
    }

    public void clear(Player player) {
        player.displayName(Component.text(player.getName()));
        player.playerListName(Component.text(player.getName()));
        player.setCustomName(null);
        player.setCustomNameVisible(false);
        essentialsHook.clearNickname(player);
        nicknameStore.remove(player.getUniqueId());
    }

    public String preview(String gradientId, String text) {
        GradientDefinition gradient = gradients.get(gradientId.toLowerCase(Locale.ROOT));
        if (gradient == null) {
            return plugin.getConfig().getString("messages.invalid-gradient", "&cThat gradient does not exist.");
        }
        return formatter.apply(gradient.colors(), ChatColor.stripColor(ChatColor.translateAlternateColorCodes('&', text)));
    }

    public String previewRaw(String text) {
        return formatter.normalizeFormattedInput(text);
    }

    public List<String> getGradientIds() {
        return gradients.values().stream()
            .map(GradientDefinition::id)
            .sorted(Comparator.naturalOrder())
            .toList();
    }

    private void applyFormatted(Player player, String formatted) {
        Component component = serializer.deserialize(formatted);
        player.displayName(component);
        player.playerListName(component);
        player.setCustomName(formatted);
        player.setCustomNameVisible(false);
        essentialsHook.applyNickname(player, formatted);
    }

    private void loadGradients() {
        gradients.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("gradients");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            List<String> colors = new ArrayList<>(section.getStringList(key + ".colors"));
            if (colors.isEmpty()) {
                plugin.getLogger().warning("Gradient '" + key + "' has no colors and was skipped.");
                continue;
            }

            String permission = section.getString(key + ".permission", "gradientnick.gradient." + key.toLowerCase(Locale.ROOT));
            gradients.put(key.toLowerCase(Locale.ROOT), new GradientDefinition(key, permission, colors));
        }
    }

    public record ApplyResult(boolean success, String message) {
    }
}
