package imp.rngGens.util;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.ItemStack;

public class RollItem {

    private static final String[] ODDS_SUFFIXES = {"", "K", "M", "B", "T", "Qa"};

    private final String id;
    private final ItemStack itemStack; // full item — enchants, lore, custom model data, etc. all preserved
    private final long odds;           // 1-in-odds chance, e.g. 1,000,000 = "1/1,000,000"
    private final String rarity;       // COMMON / RARE / EPIC / LEGENDARY

    public RollItem(String id, ItemStack itemStack, long odds, String rarity) {
        this.id = id;
        this.itemStack = itemStack.clone();
        this.odds = odds;
        this.rarity = rarity;
    }

    public String getId() {
        return id;
    }

    public long getOdds() {
        return odds;
    }

    public String getRarity() {
        return rarity;
    }

    public String getDisplayName() {
        if (itemStack.hasItemMeta() && itemStack.getItemMeta().hasDisplayName()) {
            return MiniMessage.miniMessage().serialize(itemStack.getItemMeta().displayName());
        }
        return prettify(itemStack.getType().name());
    }

    /** Shortened odds, e.g. 1,000,000 -> "1/1M", 2,500 -> "1/2.5K", 1,000,000,000,000,000 -> "1/1Qa". */
    public String getFormattedOdds() {
        return "1/" + formatOdds(odds);
    }

    public ItemStack buildItemStack() {
        return itemStack.clone();
    }

    public static String formatOdds(long n) {
        int magnitude = 0;
        double value = n;
        while (value >= 1000 && magnitude < ODDS_SUFFIXES.length - 1) {
            value /= 1000;
            magnitude++;
        }
        String formatted = (value == Math.floor(value))
                ? String.valueOf((long) value)
                : String.format("%.1f", value);
        return formatted + ODDS_SUFFIXES[magnitude];
    }

    /** Parses a plain number ("1000000") or shorthand ("500K", "2.5M", "1Qa") into a raw odds value. */
    public static long parseOdds(String input) {
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("Empty odds value");
        }

        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {
            // not a plain integer — try a suffixed shorthand below
        }

        for (int i = ODDS_SUFFIXES.length - 1; i >= 1; i--) {
            String suffix = ODDS_SUFFIXES[i];
            if (trimmed.length() <= suffix.length()) continue;
            if (!trimmed.regionMatches(true, trimmed.length() - suffix.length(), suffix, 0, suffix.length())) continue;

            String numberPart = trimmed.substring(0, trimmed.length() - suffix.length());
            double value = Double.parseDouble(numberPart);
            double multiplier = Math.pow(1000, i);
            return Math.round(value * multiplier);
        }

        throw new NumberFormatException("Unrecognized odds format: " + input);
    }

    private static String prettify(String materialName) {
        String[] words = materialName.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (String word : words) {
            sb.append(Character.toUpperCase(word.charAt(0))).append(word.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}