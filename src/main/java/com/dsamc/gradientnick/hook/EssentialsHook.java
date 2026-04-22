package com.dsamc.gradientnick.hook;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class EssentialsHook {
    private final JavaPlugin plugin;

    public EssentialsHook(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void applyNickname(Player player, String nickname) {
        Plugin essentials = plugin.getServer().getPluginManager().getPlugin("Essentials");
        if (essentials == null || !essentials.isEnabled()) {
            return;
        }

        try {
            Method getUserMethod = essentials.getClass().getMethod("getUser", Player.class);
            Object user = getUserMethod.invoke(essentials, player);
            if (user == null) {
                return;
            }

            Method setNicknameMethod = user.getClass().getMethod("setNickname", String.class);
            setNicknameMethod.invoke(user, nickname);
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
            plugin.getLogger().warning("Could not push nickname into Essentials: " + exception.getMessage());
        }
    }

    public void clearNickname(Player player) {
        applyNickname(player, null);
    }
}
