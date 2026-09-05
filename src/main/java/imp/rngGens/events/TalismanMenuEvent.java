package imp.rngGens.events;

import imp.rngGens.RngGens;
import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.data.TalismanData;
import imp.rngGens.util.holders.TalismanMenuHolder;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

import java.util.Arrays;
import java.util.Map;

public class TalismanMenuEvent implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TalismanMenuHolder)) return;

        // Double-click "collect to cursor" sweeps matching items from both the
        // top and bottom inventories at once — block it outright, since it can
        // scoop up filler panes regardless of which inventory the click itself
        // registers against.
        if (event.getAction() == InventoryAction.COLLECT_TO_CURSOR) {
            event.setCancelled(true);
            return;
        }

        if (event.getClickedInventory() == event.getView().getTopInventory()
                && !isTalismanSlot(event.getSlot())) {
            event.setCancelled(true);
            return;
        }

        // Whatever just happened (place, swap, shift-click, hotbar-swap), recheck
        // the talisman slots next tick and eject anything that isn't actually a
        // tagged talisman — covers every click type without special-casing each one.
        if (event.getWhoClicked() instanceof Player player) {
            Inventory inventory = event.getInventory();
            Bukkit.getScheduler().runTask(RngGens.INSTANCE, () -> enforceTalismansOnly(player, inventory));
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TalismanMenuHolder)) return;

        int topSize = event.getView().getTopInventory().getSize();
        boolean touchesFiller = event.getRawSlots().stream()
                .anyMatch(slot -> slot < topSize && !isTalismanSlot(slot));
        if (touchesFiller) {
            event.setCancelled(true);
            return;
        }

        boolean touchesTalismanSlot = event.getRawSlots().stream().anyMatch(slot -> slot < topSize);
        if (touchesTalismanSlot && !TalismanData.isTalisman(event.getOldCursor())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof TalismanMenuHolder)) return;
        if (!(event.getPlayer() instanceof Player player)) return;

        PlayerData playerData = PlayerData.getPlayerData(player);
        int[] slots = TalismanMenuHolder.TALISMAN_SLOTS;
        for (int i = 0; i < slots.length; i++) {
            ItemStack item = event.getInventory().getItem(slots[i]);
            playerData.setTalismanSlot(i, item);
        }
    }

    private void enforceTalismansOnly(Player player, Inventory inventory) {
        for (int slot : TalismanMenuHolder.TALISMAN_SLOTS) {
            ItemStack item = inventory.getItem(slot);
            if (item == null || item.getType().isAir()) continue;
            if (TalismanData.isTalisman(item)) continue;

            inventory.setItem(slot, null);
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
            leftover.values().forEach(remaining -> player.getWorld().dropItemNaturally(player.getLocation(), remaining));
            player.sendRichMessage("<red>Only talismans can go in that slot!");
        }
    }

    private boolean isTalismanSlot(int slot) {
        return Arrays.stream(TalismanMenuHolder.TALISMAN_SLOTS).anyMatch(s -> s == slot);
    }
}