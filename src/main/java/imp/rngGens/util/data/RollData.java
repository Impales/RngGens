package imp.rngGens.util.data;

import imp.rngGens.RngGens;
import imp.rngGens.util.RollItem;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.io.IOException;

public class RollData {

    public static final File ROLL_DATA_FILE = new File(RngGens.INSTANCE.getDataFolder(), "Items.yml");

    private static final List<RollItem> ITEMS = new ArrayList<>();
    private static final Random RANDOM = new Random();

    public static void load() {
        ITEMS.clear();

        if (!ROLL_DATA_FILE.exists()) {
            RngGens.INSTANCE.saveResource("Items.yml", false);
        }

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(ROLL_DATA_FILE);
        ConfigurationSection itemsSection = yml.getConfigurationSection("Items");
        if (itemsSection == null) {
            RngGens.INSTANCE.getLogger().warning("No 'Items' section found in Items.yml — nothing to roll!");
            return;
        }

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection section = itemsSection.getConfigurationSection(key);
            if (section == null) continue;

            long odds = section.getLong("odds", 1);
            String rarity = section.getString("rarity", "COMMON");

            ItemStack itemStack;
            if (section.isItemStack("item")) {
                // New format — full ItemStack with NBT (enchants, lore, custom model data, etc.)
                itemStack = section.getItemStack("item");
            } else {
                // Legacy format (from before /rolladd preserved NBT) — material/amount/display only
                Material material = Material.matchMaterial(section.getString("material", "STONE"));
                if (material == null) {
                    RngGens.INSTANCE.getLogger().warning("Unknown material for roll item '" + key + "', skipping.");
                    continue;
                }
                itemStack = new ItemStack(material, section.getInt("amount", 1));
                ItemMeta meta = itemStack.getItemMeta();
                if (meta != null) {
                    meta.displayName(MiniMessage.miniMessage().deserialize(section.getString("display", key)));
                    itemStack.setItemMeta(meta);
                }
            }

            if (itemStack == null) {
                RngGens.INSTANCE.getLogger().warning("Could not load item data for roll item '" + key + "', skipping.");
                continue;
            }

            ITEMS.add(new RollItem(key, itemStack, odds, rarity));
        }

        RngGens.INSTANCE.getLogger().info("Loaded " + ITEMS.size() + " rollable item(s).");
    }

    public static List<RollItem> getItems() {
        return Collections.unmodifiableList(ITEMS);
    }

    public static boolean hasItem(String id) {
        return ITEMS.stream().anyMatch(item -> item.getId().equalsIgnoreCase(id));
    }

    /**
     * Adds a new item to the pool and persists it to Items.yml immediately,
     * so it survives a server restart without needing a manual /save or reload.
     */
    public static void addItem(RollItem item) {
        ITEMS.add(item);

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(ROLL_DATA_FILE);
        String path = "Items." + item.getId();
        yml.set(path + ".item", item.buildItemStack());
        yml.set(path + ".odds", item.getOdds());
        yml.set(path + ".rarity", item.getRarity());

        try {
            yml.save(ROLL_DATA_FILE);
        } catch (IOException e) {
            RngGens.INSTANCE.getLogger().warning("Failed to save Items.yml: " + e.getMessage());
        }
    }

    public static boolean removeItem(String id) {
        boolean removed = ITEMS.removeIf(item -> item.getId().equalsIgnoreCase(id));
        if (!removed) return false;

        YamlConfiguration yml = YamlConfiguration.loadConfiguration(ROLL_DATA_FILE);
        yml.set("Items." + id, null);

        try {
            yml.save(ROLL_DATA_FILE);
        } catch (IOException e) {
            RngGens.INSTANCE.getLogger().warning("Failed to save Items.yml: " + e.getMessage());
        }
        return true;
    }

    /**
     * Picks a weighted-random item, biased by the player's luck value.
     * <p>
     * Each item's configured "weight" is treated as its base likelihood
     * (higher weight = more common). Luck is applied as an exponent on every
     * weight: {@code adjusted = weight ^ (1 / luck)}.
     * <p>
     * luck == 1 → weights are used as-is (no bias).<br>
     * luck &gt; 1 → compresses the gap between common and rare weights,
     * boosting rare/low-weight items disproportionately.<br>
     * luck &lt; 1 → stretches the gap further, favoring common items even more.
     */
    /**
     * Rolls independently against every item's own "1 in odds" chance and
     * returns the rarest one that hit. If nothing hits, falls back to the
     * most common item so a roll never comes back empty-handed.
     * <p>
     * Luck divides the effective odds (floored at 1), so luck &gt; 1 makes
     * every check easier — a luck of 2 turns a "1 in 1,000,000" item into
     * effectively "1 in 500,000" for that roll.
     */
    public static RollItem rollItem(double luck) {
        if (ITEMS.isEmpty()) {
            throw new IllegalStateException("No roll items loaded — check Items.yml");
        }
        if (luck <= 0) luck = 0.01; // guard against a zero/negative divisor

        List<RollItem> byRarityDesc = new ArrayList<>(ITEMS);
        byRarityDesc.sort(Comparator.comparingLong(RollItem::getOdds).reversed()); // rarest (highest odds) first

        for (RollItem item : byRarityDesc) {
            long effectiveOdds = Math.max(1, Math.round(item.getOdds() / luck));
            if (RANDOM.nextLong(effectiveOdds) == 0) {
                return item;
            }
        }

        return byRarityDesc.get(byRarityDesc.size() - 1); // nothing hit — fall back to most common
    }
}
