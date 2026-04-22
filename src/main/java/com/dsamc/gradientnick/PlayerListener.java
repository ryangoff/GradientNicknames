package com.dsamc.gradientnick;

import com.dsamc.gradientnick.service.NicknameService;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

public final class PlayerListener implements Listener {
    private final NicknameService nicknameService;

    public PlayerListener(NicknameService nicknameService) {
        this.nicknameService = nicknameService;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        nicknameService.reapply(event.getPlayer());
    }
}
