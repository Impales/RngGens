package imp.rngGens.util.data;

import imp.rngGens.RngGens;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.ArrayList;
import java.util.List;

public class TalismanData {

    private static final NamespacedKey LUCK_BONUS_KEY = new NamespacedKey(RngGens.INSTANCE, "talisman_luck_bonus");
    private static final MiniMessage MM = MiniMessage.miniMessage();

    /** Tags a specific item (in place) as a talisman granting the given luck-multi bonus. */
    public static void tagTalisman(ItemStack item, double luckBonus) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        meta.getPersistentDataContainer().set(LUCK_BONUS_KEY, PersistentDataType.DOUBLE, luckBonus);
        item.setItemMeta(meta);

        applyTalismanLore(item, luckBonus);
    }

    /** Returns the luck-multi bonus this item grants, or null if it isn't a tagged talisman. */
    public static Double getTalismanBonus(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;

        ItemMeta meta = item.getItemMeta();
        return meta.getPersistentDataContainer().get(LUCK_BONUS_KEY, PersistentDataType.DOUBLE);
    }

    private static void applyTalismanLore(ItemStack item, double luckBonus) {
        ItemMeta meta = item.getItemMeta();
        if (meta == null) return;

        List<Component> lore = meta.lore();
        lore = (lore == null) ? new ArrayList<>() : new ArrayList<>(lore);
        lore.add(MM.deserialize(""));
        lore.add(MM.deserialize("<!italic><gray>Bonus: <green>+" + luckBonus + " Luck"));
        meta.lore(lore);
        item.setItemMeta(meta);
    }
    public static boolean isTalisman(ItemStack item) {
        return getTalismanBonus(item) != null;
    }
}