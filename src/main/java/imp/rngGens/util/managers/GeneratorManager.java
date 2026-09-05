package imp.rngGens.util.managers;

import imp.rngGens.RngGens;
import imp.rngGens.util.data.GenData;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class GeneratorManager {

    private static final long PERIOD_TICKS = 20L; // 1 second

    private static final Map<String, BukkitTask> ACTIVE_TASKS = new HashMap<>();
    private static final Map<String, UUID> ACTIVE_OWNERS = new HashMap<>();
    private static final Map<String, ItemStack> ACTIVE_DROP_ITEMS = new HashMap<>();
    private static final Map<String, ItemStack> ACTIVE_BLOCK_ITEMS = new HashMap<>();

    private static String keyOf(Location loc) {
        return loc.getWorld().getName() + "," + loc.getBlockX() + "," + loc.getBlockY() + "," + loc.getBlockZ();
    }

    /**
     * Starts generating at a freshly-placed block, using the item tagged onto
     * the placed item itself. Only one unit of blockItem is ever tracked/
     * stored, regardless of how large the stack in hand was — otherwise
     * placing one block out of a stack of several duplicates the rest on break.
     */
    public static void startGenerator(Block block, Player owner, ItemStack blockItem) {
        ItemStack dropItem = GenData.getTaggedDropItem(blockItem);
        if (dropItem == null) return;

        ItemStack singleBlockItem = blockItem.clone();
        singleBlockItem.setAmount(1);

        beginTask(block.getLocation(), singleBlockItem, dropItem, owner.getUniqueId());
        persistEntry(block.getLocation(), owner.getUniqueId(), singleBlockItem);
    }

    public static UUID getOwner(Location location) {
        return ACTIVE_OWNERS.get(keyOf(location));
    }

    public static int countActiveGenerators(UUID owner) {
        return (int) ACTIVE_OWNERS.values().stream().filter(owner::equals).count();
    }

    /** The exact item this specific placed block generates, or null if it isn't tracked. */
    public static ItemStack getDropItem(Location location) {
        ItemStack item = ACTIVE_DROP_ITEMS.get(keyOf(location));
        return item == null ? null : item.clone();
    }

    /**
     * The exact item that was placed to create this generator — same custom
     * name, lore, and tag it had originally, always amount 1. Give this back
     * when broken.
     */
    public static ItemStack getBlockItem(Location location) {
        ItemStack item = ACTIVE_BLOCK_ITEMS.get(keyOf(location));
        return item == null ? null : item.clone().asOne();
    }

    /** Stops generating (block broken) and removes it from disk. No-op if it wasn't a generator. */
    public static void stopGenerator(Location location) {
        String key = keyOf(location);
        BukkitTask task = ACTIVE_TASKS.remove(key);
        ACTIVE_OWNERS.remove(key);
        ACTIVE_DROP_ITEMS.remove(key);
        ACTIVE_BLOCK_ITEMS.remove(key);
        if (task == null) return;

        task.cancel();
        removeEntry(location);
    }

    /** Called once on plugin enable — restores every previously-placed generator. */
    public static void restoreAll() {
        YamlConfiguration yml = loadPlacedFile();
        ConfigurationSection root = yml.getConfigurationSection("Placed");
        if (root == null) return;

        int restored = 0;
        for (String key : new ArrayList<>(root.getKeys(false))) {
            String[] parts = key.split(",");
            if (parts.length != 4) {
                root.set(key, null);
                continue;
            }

            World world = Bukkit.getWorld(parts[0]);
            int x, y, z;
            try {
                x = Integer.parseInt(parts[1]);
                y = Integer.parseInt(parts[2]);
                z = Integer.parseInt(parts[3]);
            } catch (NumberFormatException e) {
                root.set(key, null);
                continue;
            }

            ConfigurationSection entry = root.getConfigurationSection(key);
            if (world == null || entry == null || !entry.isItemStack("blockItem") || !entry.isString("owner")) {
                root.set(key, null);
                continue;
            }

            UUID owner;
            try {
                owner = UUID.fromString(entry.getString("owner"));
            } catch (IllegalArgumentException e) {
                root.set(key, null);
                continue;
            }

            Location location = new Location(world, x, y, z);
            if (location.getBlock().getType() == Material.AIR) {
                root.set(key, null); // block was removed while offline
                continue;
            }

            ItemStack blockItem = entry.getItemStack("blockItem");
            ItemStack dropItem = GenData.getTaggedDropItem(blockItem);
            if (dropItem == null) {
                root.set(key, null); // tag data is gone/corrupt, can't regenerate
                continue;
            }

            beginTask(location, blockItem, dropItem, owner);
            restored++;
        }

        save(yml);
        RngGens.INSTANCE.getLogger().info("Restored " + restored + " placed generator(s).");
    }

    private static void beginTask(Location location, ItemStack blockItem, ItemStack dropItem, UUID ownerId) {
        BukkitTask task = Bukkit.getScheduler().runTaskTimer(RngGens.INSTANCE, () -> {
            World world = location.getWorld();
            if (world == null) return;
            ItemStack drop = dropItem.clone();
            GenData.markAsGenDrop(drop);
            Item entity = world.dropItem(location.clone().add(0.5, 1, 0.5), drop);
            entity.setVelocity(new Vector(0, 0, 0));
        }, PERIOD_TICKS, PERIOD_TICKS);

        String key = keyOf(location);
        ACTIVE_TASKS.put(key, task);
        ACTIVE_OWNERS.put(key, ownerId);
        ACTIVE_DROP_ITEMS.put(key, dropItem.clone());
        ACTIVE_BLOCK_ITEMS.put(key, blockItem.clone());
    }

    private static void persistEntry(Location location, UUID owner, ItemStack blockItem) {
        YamlConfiguration yml = loadPlacedFile();
        String path = "Placed." + keyOf(location);
        yml.set(path + ".owner", owner.toString());
        yml.set(path + ".blockItem", blockItem);
        save(yml);
    }

    private static void removeEntry(Location location) {
        YamlConfiguration yml = loadPlacedFile();
        yml.set("Placed." + keyOf(location), null);
        save(yml);
    }

    private static YamlConfiguration loadPlacedFile() {
        return YamlConfiguration.loadConfiguration(placedFile());
    }

    private static File placedFile() {
        return new File(RngGens.INSTANCE.getDataFolder(), "PlacedGenerators.yml");
    }

    private static void save(YamlConfiguration yml) {
        try {
            yml.save(placedFile());
        } catch (IOException e) {
            RngGens.INSTANCE.getLogger().warning("Failed to save PlacedGenerators.yml: " + e.getMessage());
        }
    }
}