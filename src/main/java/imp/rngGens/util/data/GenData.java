package imp.rngGens.util.data;


import de.tr7zw.changeme.nbtapi.NBT;
import imp.rngGens.RngGens;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.permissions.PermissionAttachmentInfo;

public class GenData {

    private static final NamespacedKey GEN_ITEM_KEY = new NamespacedKey(RngGens.INSTANCE, "gen_item");

    /** Tags a specific block item (in place) with the exact item it should generate once placed. */
    public static void tagDropItem(ItemStack blockItem, ItemStack dropItem) {
        ItemMeta meta = blockItem.getItemMeta();
        if (meta == null) return;

        try {
            meta.getPersistentDataContainer().set(GEN_ITEM_KEY, PersistentDataType.BYTE_ARRAY, serialize(dropItem));
            blockItem.setItemMeta(meta);
        } catch (IOException e) {
            RngGens.INSTANCE.getLogger().warning("Failed to tag generator item: " + e.getMessage());
        }
    }

    /** Reads the tagged drop item off a held/placed block item, or null if it isn't a configured generator. */
    public static ItemStack getTaggedDropItem(ItemStack blockItem) {
        if (!blockItem.hasItemMeta()) return null;

        ItemMeta meta = blockItem.getItemMeta();
        byte[] data = meta.getPersistentDataContainer().get(GEN_ITEM_KEY, PersistentDataType.BYTE_ARRAY);
        if (data == null) return null;

        try {
            return deserialize(data);
        } catch (IOException | ClassNotFoundException e) {
            RngGens.INSTANCE.getLogger().warning("Failed to read tagged generator item: " + e.getMessage());
            return null;
        }
    }

    /** Marks an item (in place) as having come from a generator, as a real top-level NBT tag. */
    public static void markAsGenDrop(ItemStack item) {
        NBT.modify(item, nbt -> {
            nbt.setBoolean("GenItem", true);
        });
    }

    /** Returns true if this item carries the GenItem NBT tag. */
    public static boolean isGenDrop(ItemStack item) {
        if (item == null) return false;
        return NBT.get(item, nbt -> nbt.hasTag("GenItem") && nbt.getBoolean("GenItem"));
    }



    /** Sets a "Drops: <name>" lore line on a block item, in place. */
    public static void applyDropLore(ItemStack blockItem, ItemStack dropItem) {
        ItemMeta meta = blockItem.getItemMeta();
        if (meta == null) return;

        String dropName = getDisplayName(dropItem);
        meta.lore(List.of(MiniMessage.miniMessage().deserialize("<!italic><gray>Drops: <white>" + dropName)));
        blockItem.setItemMeta(meta);
    }

    public static String getDisplayName(ItemStack item) {
        if (item.hasItemMeta() && item.getItemMeta().hasDisplayName()) {
            return MiniMessage.miniMessage().serialize(item.getItemMeta().displayName());
        }
        return prettify(item.getType().name());
    }

    private static byte[] serialize(ItemStack item) throws IOException {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream();
             BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(out)) {
            dataOutput.writeObject(item);
            return out.toByteArray();
        }
    }

    private static ItemStack deserialize(byte[] data) throws IOException, ClassNotFoundException {
        try (ByteArrayInputStream in = new ByteArrayInputStream(data);
             BukkitObjectInputStream dataInput = new BukkitObjectInputStream(in)) {
            return (ItemStack) dataInput.readObject();
        }
    }

    private static String prettify(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
    public static int getGenLimit(Player player) {
        int limit = RngGens.INSTANCE.getConfig().getInt("DefaultGenLimit", 1);
        String prefix = "imp.genlimit.";

        for (PermissionAttachmentInfo permInfo : player.getEffectivePermissions()) {
            if (!permInfo.getValue()) continue;

            String perm = permInfo.getPermission().toLowerCase();
            if (!perm.startsWith(prefix)) continue;

            try {
                int value = Integer.parseInt(perm.substring(prefix.length()));
                limit = Math.max(limit, value);
            } catch (NumberFormatException ignored) {
                // not a number after the prefix — skip it
            }
        }

        return limit;
    }
}