package imp.rngGens.events;

import imp.rngGens.util.data.GenData;
import imp.rngGens.util.holders.GenItemMenuHolder;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.ItemStack;

public class GenMenuEvent implements Listener {

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof GenItemMenuHolder)) return;

        if (event.getClickedInventory() == event.getView().getTopInventory()
                && event.getSlot() != GenItemMenuHolder.TARGET_SLOT) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof GenItemMenuHolder)) return;

        int topSize = event.getView().getTopInventory().getSize();
        boolean touchesFiller = event.getRawSlots().stream()
                .anyMatch(slot -> slot < topSize && slot != GenItemMenuHolder.TARGET_SLOT);
        if (touchesFiller) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder(false) instanceof GenItemMenuHolder holder)) return;
        if (!(event.getPlayer() instanceof Player player)) return;

        ItemStack result = event.getInventory().getItem(GenItemMenuHolder.TARGET_SLOT);
        if (result == null || result.getType().isAir()) return; // nothing chosen — leave the held block untagged

        ItemStack hand = player.getInventory().getItemInMainHand();
        if (hand.getType() != holder.getBlockMaterial()) return; // they swapped hands while the GUI was open

        GenData.tagDropItem(hand, result);
        GenData.applyDropLore(hand, result);
        player.getInventory().setItemInMainHand(hand);
    }

}