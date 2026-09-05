package imp.rngGens.placeholders;

import imp.rngGens.RngGens;
import imp.rngGens.util.RollItem;
import imp.rngGens.util.data.PlayerData;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;

public class RngGensExpansion extends PlaceholderExpansion {

    private final RngGens plugin;

    public RngGensExpansion(RngGens plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rnggens";
    }

    @Override
    public @NotNull String getAuthor() {
        return "imp";
    }

    @Override
    public @NotNull String getVersion() {
        return "1.0";
    }

    @Override
    public boolean persist() {
        return true; // keeps the expansion registered across /papi reload
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, @NotNull String params) {
        if (offlinePlayer == null) return "";

        PlayerData data = PlayerData.getPlayerData(offlinePlayer.getUniqueId());

        return switch (params.toLowerCase()) {
            case "luck" -> String.format("%.2f", data.getTotalLuck());
            case "rolls" -> RollItem.formatOdds(data.getTotalRolls());
            case "best_roll" -> data.getBestRollOdds() <= 0 ? "0" : RollItem.formatOdds(data.getBestRollOdds());
            default -> null;
        };
    }
}