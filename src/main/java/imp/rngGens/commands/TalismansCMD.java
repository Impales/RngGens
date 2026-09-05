package imp.rngGens.commands;

import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.holders.TalismanMenuHolder;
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

public class TalismansCMD implements CommandExecutor {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String @NotNull [] args) {
        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        TalismanMenuHolder holder = new TalismanMenuHolder();
        Inventory menu = Bukkit.createInventory(holder, 9, MM.deserialize("<dark_purple>Talismans"));
        holder.setInventory(menu);

        ItemStack filler = filler();
        for (int slot = 0; slot < menu.getSize(); slot++) {
            menu.setItem(slot, filler);
        }

        PlayerData playerData = PlayerData.getPlayerData(player);
        for (int i = 0; i < TalismanMenuHolder.TALISMAN_SLOTS.length; i++) {
            menu.setItem(TalismanMenuHolder.TALISMAN_SLOTS[i], playerData.getTalismanSlot(i)); // null clears the filler back to empty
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
}