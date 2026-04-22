package com.dsamc.gradientnick;

import com.dsamc.gradientnick.command.GradientNickCommand;
import com.dsamc.gradientnick.data.NicknameStore;
import com.dsamc.gradientnick.hook.EssentialsHook;
import com.dsamc.gradientnick.service.NicknameService;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

public final class GradientNickPlugin extends JavaPlugin {
    private NicknameStore nicknameStore;
    private NicknameService nicknameService;
    private EssentialsHook essentialsHook;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        saveResource("deluxemenus-example.yml", false);

        this.nicknameStore = new NicknameStore(this);
        this.nicknameStore.load();

        this.essentialsHook = new EssentialsHook(this);
        this.nicknameService = new NicknameService(this, nicknameStore, essentialsHook);

        GradientNickCommand commandHandler = new GradientNickCommand(this, nicknameService);
        PluginCommand command = getCommand("gradientnick");
        if (command != null) {
            command.setExecutor(commandHandler);
            command.setTabCompleter(commandHandler);
        }

        getServer().getPluginManager().registerEvents(new PlayerListener(nicknameService), this);
        nicknameService.applyToOnlinePlayers();
        getLogger().info("GradientNick enabled.");
    }

    @Override
    public void onDisable() {
        if (nicknameStore != null) {
            nicknameStore.save();
        }
    }

    public NicknameService getNicknameService() {
        return nicknameService;
    }
}
