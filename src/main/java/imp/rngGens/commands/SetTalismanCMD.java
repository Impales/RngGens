package imp.rngGens.commands;

import imp.rngGens.util.data.TalismanData;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

public class SetTalismanCMD implements CommandExecutor {

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        if (!player.hasPermission("imp.settalisman")) {
            player.sendRichMessage("<red>You don't have permission to do that.");
            return false;
        }

        if (args.length != 1) {
            player.sendRichMessage("<red>Usage: /settalisman <luckMultiBonus> — e.g. 0.5 for +0.5 luck multi");
            return false;
        }

        double bonus;
        try {
            bonus = Double.parseDouble(args[0]);
        } catch (NumberFormatException e) {
            player.sendRichMessage("<red>Luck bonus must be a number, e.g. 0.5");
            return false;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType().isAir()) {
            player.sendRichMessage("<red>You need to be holding an item to make it a talisman.");
            return false;
        }

        TalismanData.tagTalisman(hand, bonus);
        player.getInventory().setItemInMainHand(hand);

        player.sendRichMessage("<green>That item now grants <white>+" + bonus + " <green>luck multi as a talisman.");
        return true;
    }
}