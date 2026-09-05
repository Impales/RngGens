package imp.rngGens.commands;

import imp.impLib.tabcomplete.ImpTabComplete;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.RollItem;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class AddRollItemCMD implements CommandExecutor, TabCompleter {

    private static final List<String> RARITIES = List.of("COMMON", "RARE", "EPIC", "LEGENDARY");

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        if (!player.hasPermission("imp.addrollitem")) {
            player.sendRichMessage("<red>You don't have permission to do that.");
            return false;
        }

        if (args.length < 2) {
            player.sendRichMessage("<red>Usage: /addrollitem <id> <odds> [rarity] — odds is the N in a 1-in-N chance, e.g. 1000000");
            return false;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            player.sendRichMessage("<red>You need to be holding an item to add it.");
            return false;
        }

        String id = args[0].toLowerCase();
        if (RollData.hasItem(id)) {
            player.sendRichMessage("<red>An item with id '" + id + "' already exists — pick a different id.");
            return false;
        }

        long odds;
        try {
            odds = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            player.sendRichMessage("<red>Odds must be a whole number, e.g. 1000000 for a 1 in 1,000,000 chance.");
            return false;
        }
        if (odds < 1) {
            player.sendRichMessage("<red>Odds must be at least 1 (a guaranteed 1 in 1 chance).");
            return false;
        }

        String rarity = args.length >= 3 ? args[2].toUpperCase() : "COMMON";

        RollItem item = new RollItem(id, hand, odds, rarity);
        RollData.addItem(item);

        player.sendRichMessage("<green>Added <white>" + item.getDisplayName() +
                " <!bold><!italic><!strikethrough><!underlined><green>to the roll pool (id: " + id + ", odds: " + item.getFormattedOdds() + ", rarity: " + rarity + ").");
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (args.length == 3) {
            return ImpTabComplete.correctTabComplete(args[2], RARITIES);
        }
        return List.of();
    }
}