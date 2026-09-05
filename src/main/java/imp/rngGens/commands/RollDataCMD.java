package imp.rngGens.commands;

import imp.impLib.tabcomplete.ImpTabComplete;
import imp.rngGens.util.data.PlayerData;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.stream.Collectors;

public class RollDataCMD implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = List.of("setbaseluck", "setluckmulti");

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 0) {
            sender.sendRichMessage("<red>Invalid Usage! /rolldata <player> <setbaseluck/setluckmulti> <multi/double>");
            return false;
        } else if (args.length == 1) {
            String target = args[0];
            Player player = Bukkit.getPlayer(target);
            if (player == null) {
                sender.sendRichMessage("<red>No player data found!");
                return false;
            }
            PlayerData playerData = PlayerData.getPlayerData(player);
            double baseLuck = playerData.getBaseLuck();
            double luckMulti = playerData.getLuckMulti();
            sender.sendRichMessage("<yellow>" + target + "'s Data:");
            sender.sendRichMessage("<green>Base Luck: <yellow>" + baseLuck + "x");
            sender.sendRichMessage("<green>Luck Multiplier: <yellow>" + luckMulti + "x");

        } else if (args.length == 2) {
            sender.sendRichMessage("<red>Invalid Usage! /rolldata <player> <setbaseluck/setluckmulti> <multi/double>");
            return false;
        } else if (args.length == 3) {
            switch (args[1].toLowerCase()) {
                case "setbaseluck" -> {
                    double luck;
                    try {
                        luck = Double.parseDouble(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendRichMessage("<red>Luck Must be a double, e.g. 1.0 or 1");
                        return false;
                    }
                    Player player = Bukkit.getPlayer(args[0]);
                    if (player == null) {
                        sender.sendRichMessage("<red>No player data found!");
                        return false;
                    }
                    PlayerData playerData = PlayerData.getPlayerData(player.getUniqueId());

                    playerData.setBaseLuck(luck);
                    sender.sendRichMessage("<Yellow>" + player.getName() + "'s <green>Base luck has been set to <yellow>" + luck + "<green>!");
                    playerData.save(true);
                    if (!(player.isOnline())) {
                        playerData.unload();
                    }

                }
                case "setluckmulti" -> {
                    double multi;
                    try {
                        multi = Double.parseDouble(args[2]);
                    } catch (NumberFormatException e) {
                        sender.sendRichMessage("<red>Luck multiplier Must be a double, e.g. 1.0 or 1");
                        return false;
                    }
                    Player player = Bukkit.getPlayer(args[0]);
                    if (player == null) {
                        sender.sendRichMessage("<red>No player data found!");
                        return false;
                    }
                    PlayerData playerData = PlayerData.getPlayerData(player.getUniqueId());

                    playerData.setLuckMulti(multi);
                    sender.sendRichMessage("<Yellow>" + player.getName() + "'s <green>Luck multiplier has been set to <yellow>" + multi + "<green>!");
                    playerData.save(true);
                    if (!(player.isOnline())) {
                        playerData.unload();
                    }
                }
            }
        }

        return false;

    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 1) {
            List<String> playerNames = Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .collect(Collectors.toList());
            return ImpTabComplete.correctTabComplete(args[0], playerNames);
        }

        if (args.length == 2) {
            return ImpTabComplete.correctTabComplete(args[1], SUBCOMMANDS);
        }

        return List.of();
    }
}