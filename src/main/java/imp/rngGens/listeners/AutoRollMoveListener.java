package imp.rngGens.listeners;

import imp.rngGens.util.managers.AutoRollManager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;

public class AutoRollMoveListener implements Listener {

    private final AutoRollManager autoRollManager;

    public AutoRollMoveListener(AutoRollManager autoRollManager) {
        this.autoRollManager = autoRollManager;
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (event.getFrom().getBlockX() == event.getTo().getBlockX()
                && event.getFrom().getBlockY() == event.getTo().getBlockY()
                && event.getFrom().getBlockZ() == event.getTo().getBlockZ()) {
            return; // just looked around, didn't actually move
        }

        autoRollManager.recordMovement(event.getPlayer());
    }
}