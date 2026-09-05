package imp.rngGens.events;

import imp.rngGens.util.data.GenData;
import imp.rngGens.util.managers.GeneratorManager;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.SoundGroup;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import java.util.Map;
import java.util.UUID;

public class GeneratorBlockEvent implements Listener {

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        ItemStack placedItem = event.getItemInHand();
        if (GenData.getTaggedDropItem(placedItem) == null) return; // not a configured generator — just a normal block

        Player player = event.getPlayer();
        int limit = GenData.getGenLimit(player);
        int current = GeneratorManager.countActiveGenerators(player.getUniqueId());

        if (current >= limit) {
            event.setCancelled(true);
            player.sendRichMessage("<red>You've reached your generator limit (" + current + "/" + limit + ").");
            return;
        }

        GeneratorManager.startGenerator(event.getBlock(), player, placedItem);
    }

    @EventHandler
    public void onPunch(PlayerInteractEvent event) {
        if (event.getAction() != Action.LEFT_CLICK_BLOCK) return;
        if (event.getHand() != EquipmentSlot.HAND) return;

        Block block = event.getClickedBlock();
        if (block == null) return;

        Location location = block.getLocation();
        UUID owner = GeneratorManager.getOwner(location);
        if (owner == null) return; // not a tracked generator — let vanilla mining happen

        event.setCancelled(true); // always stop the normal dig process for generator blocks

        Player player = event.getPlayer();
        if (!player.getUniqueId().equals(owner)) {
            player.sendRichMessage("<red>Only the player who placed this generator can break it.");
            return;
        }

        ItemStack blockItem = GeneratorManager.getBlockItem(location);
        if (blockItem == null) {
            blockItem = new ItemStack(block.getType(), 1); // shouldn't normally happen — safety net
        }

        Map<Integer, ItemStack> leftover = player.getInventory().addItem(blockItem);
        if (!leftover.isEmpty()) {
            player.sendRichMessage("<red>Your inventory is full — make room before breaking this generator.");
            return;
        }

        SoundGroup soundGroup = block.getBlockData().getSoundGroup();
        player.getWorld().playSound(location, soundGroup.getBreakSound(), soundGroup.getVolume(), soundGroup.getPitch());

        GeneratorManager.stopGenerator(location);
        block.setType(Material.AIR);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        UUID owner = GeneratorManager.getOwner(event.getBlock().getLocation());
        if (owner == null) return; // not a tracked generator — let it break normally

        Player breaker = event.getPlayer();
        if (!breaker.getUniqueId().equals(owner)) {
            event.setCancelled(true);
            breaker.sendRichMessage("<red>Only the player who placed this generator can break it.");
            return;
        }

        GeneratorManager.stopGenerator(event.getBlock().getLocation());
    }
}