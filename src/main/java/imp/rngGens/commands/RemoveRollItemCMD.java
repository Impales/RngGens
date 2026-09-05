package imp.rngGens.commands;

import imp.impLib.tabcomplete.ImpTabComplete;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.RollItem;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

public class RemoveRollItemCMD implements CommandExecutor, TabCompleter {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        if (!player.hasPermission("imp.removerollitem")) {
            player.sendRichMessage("<red>You don't have permission to do that.");
            return false;
        }

        if (args.length < 1) {
            player.sendRichMessage("<red>Usage: /rollremove <id>");
            return false;
        }

        String id = args[0].toLowerCase();

        if (!RollData.hasItem(id)) {
            player.sendRichMessage("<red>No roll item found with id '" + id + "'.");
            return false;
        }

        RollData.removeItem(id);
        player.sendRichMessage("<green>Removed '" + id + "' from the roll pool.");
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 1) {
            List<String> ids = RollData.getItems().stream().map(RollItem::getId).collect(Collectors.toList());
            return ImpTabComplete.correctTabComplete(args[0], ids);
        }
        return List.of();
    }
}