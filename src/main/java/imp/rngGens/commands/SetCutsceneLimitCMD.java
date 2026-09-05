package imp.rngGens.commands;

import imp.rngGens.util.RollItem;
import imp.rngGens.util.data.PlayerData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

public class SetCutsceneLimitCMD implements CommandExecutor {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        if (args.length != 1) {
            player.sendRichMessage("<red>Usage: /setcutscenelimit <odds> — e.g. 1000000 or 1M. You'll get the big cutscene for rolls at or rarer than this.");
            return false;
        }

        long odds;
        try {
            odds = RollItem.parseOdds(args[0]);
        } catch (NumberFormatException e) {
            player.sendRichMessage("<red>Couldn't parse '" + args[0] + "' as an odds value — try something like 1000000 or 1M.");
            return false;
        }

        if (odds < 1) {
            player.sendRichMessage("<red>Odds must be at least 1.");
            return false;
        }

        PlayerData.getPlayerData(player).setCutsceneOddsThreshold(odds);

        player.sendRichMessage("<green>You'll now get the cutscene for rolls at or rarer than <white>1/" + RollItem.formatOdds(odds) + "<green>.");
        return true;
    }
}