package imp.rngGens.listeners;

import imp.rngGens.util.managers.AutoRollManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class AutoRollListener implements Listener {

    private final AutoRollManager autoRollManager;

    public AutoRollListener(AutoRollManager autoRollManager) {
        this.autoRollManager = autoRollManager;
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {

        autoRollManager.stopSilently(event.getPlayer());
    }
}