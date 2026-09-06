package imp.rngGens.util;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.inventory.ItemStack;

public class RollItem {

    private static final String[] ODDS_SUFFIXES = {"", "K", "M", "B", "T", "Qa"};

    private final String id;
    private final ItemStack itemStack;
    private final long odds;
    private final String rarity;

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


    public static long parseOdds(String input) {
        String trimmed = input.trim();
        if (trimmed.isEmpty()) {
            throw new NumberFormatException("Empty odds value");
        }

        try {
            return Long.parseLong(trimmed);
        } catch (NumberFormatException ignored) {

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