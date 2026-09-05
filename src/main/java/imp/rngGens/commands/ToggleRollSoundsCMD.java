package imp.rngGens.commands;

import imp.rngGens.util.data.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class ToggleRollSoundsCMD implements CommandExecutor {
    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if(!(sender instanceof Player player)){
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }
        PlayerData playerData = PlayerData.getPlayerData(player);
        boolean rollSounds = playerData.getRollSounds();
        if(rollSounds){
            playerData.setRollSounds(false);
            player.sendRichMessage("<Yellow>Toggled roll sounds to <red>OFF!");
            return false;
        }else {
            playerData.setRollSounds(true);
            player.sendRichMessage("<Yellow>Toggled roll sounds to <green>ON!");
        }
        return false;
    }
}
