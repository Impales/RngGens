package imp.rngGens.commands;

import imp.rngGens.util.managers.AutoRollManager;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class AutoRollCMD implements CommandExecutor {

    private final AutoRollManager autoRollManager;

    public AutoRollCMD(AutoRollManager autoRollManager) {
        this.autoRollManager = autoRollManager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage(
                    "<red>Only players can use this command!"
            );
            return false;
        }

        if (autoRollManager.isAutoRolling(player)) {

            autoRollManager.stop(player);

        } else {

            autoRollManager.start(player);
        }

        return true;
    }
}