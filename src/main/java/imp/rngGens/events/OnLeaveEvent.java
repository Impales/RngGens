package imp.rngGens.events;

import imp.rngGens.util.data.PlayerData;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

public class OnLeaveEvent implements Listener {
    @EventHandler
    public void onLeave(PlayerQuitEvent event){
        Player player = event.getPlayer();
        PlayerData playerData = PlayerData.getPlayerData(player);
        playerData.save(true);
        playerData.unload();
    }
}