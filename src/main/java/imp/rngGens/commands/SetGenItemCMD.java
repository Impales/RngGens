package imp.rngGens.commands;

import imp.rngGens.util.data.GenData;
import imp.rngGens.util.holders.GenItemMenuHolder;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

public class SetGenItemCMD implements CommandExecutor {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        if (!player.hasPermission("imp.setgenitem")) {
            player.sendRichMessage("<red>You don't have permission to do that.");
            return false;
        }

        ItemStack hand = player.getInventory().getItemInMainHand();
        Material material = hand.getType();
        if (!material.isBlock()) {
            player.sendRichMessage("<red>You need to be holding a block to set its generator item.");
            return false;
        }

        GenItemMenuHolder holder = new GenItemMenuHolder(material);
        Inventory menu = Bukkit.createInventory(holder, 9, MM.deserialize("<dark_gray>Generator Item: <white>" + prettify(material.name())));
        holder.setInventory(menu);

        ItemStack filler = filler();
        for (int slot = 0; slot < menu.getSize(); slot++) {
            if (slot != GenItemMenuHolder.TARGET_SLOT) {
                menu.setItem(slot, filler);
            }
        }

        ItemStack existing = GenData.getTaggedDropItem(hand);
        if (existing != null) {
            menu.setItem(GenItemMenuHolder.TARGET_SLOT, existing);
        }

        player.openInventory(menu);
        return true;
    }

    private ItemStack filler() {
        ItemStack pane = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta meta = pane.getItemMeta();
        if (meta != null) {
            meta.displayName(MM.deserialize(" "));
            pane.setItemMeta(meta);
        }
        return pane;
    }

    private String prettify(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}