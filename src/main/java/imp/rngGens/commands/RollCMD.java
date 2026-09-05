package imp.rngGens.commands;

import imp.rngGens.handlers.RollHandler;
import imp.rngGens.util.managers.CooldownManager;
import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.RollItem;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import imp.rngGens.RngGens;

public class RollCMD implements CommandExecutor {

    private final RngGens plugin;
    private final CooldownManager cooldownManager;

    public RollCMD(RngGens plugin, CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.cooldownManager = cooldownManager;
    }

    @Override
    public boolean onCommand(
            @NotNull CommandSender sender,
            @NotNull Command command,
            @NotNull String label,
            @NotNull String @NotNull [] args
    ) {

        if (!(sender instanceof Player player)) {
            sender.sendRichMessage("<red>Only players can use this command!");
            return false;
        }

        // Check for an empty inventory slot
        boolean hasEmptySlot = false;

        for (ItemStack item : player.getInventory().getStorageContents()) {
            if (item == null || item.getType() == Material.AIR) {
                hasEmptySlot = true;
                break;
            }
        }

        if (!hasEmptySlot) {
            player.sendRichMessage(
                    "<red>Your inventory is full — make room before rolling!"
            );
            return false;
        }

        // Make sure there are items to roll
        if (RollData.getItems().isEmpty()) {
            player.sendRichMessage(
                    "<red>There's nothing to roll yet — ask an admin to add items!"
            );
            return false;
        }

        // Check cooldown
        if (cooldownManager.isOnCooldown(player, "roll")) {

            double remaining =
                    cooldownManager.getRemainingSeconds(player, "roll");

            player.sendRichMessage(
                    "<red>You must wait <yellow>"
                            + String.format("%.1f", remaining)
                            + "s <red>before rolling again!"
            );

            return false;
        }

        // Get player's luck
        PlayerData playerData = PlayerData.getPlayerData(player);

        double baseLuck = playerData.getBaseLuck();

        double totalLuck = baseLuck * playerData.getEffectiveLuckMulti();

        // Roll the item
        RollItem result = RollData.rollItem(totalLuck);

        // Determine cooldown
        int cooldown = cooldownManager.getConfiguredSeconds(player, "imp.rollcooldown.", plugin.getConfig().getInt("roll.default-cooldown", 5));

        // Start cooldown
        cooldownManager.setCooldown(player, "roll", cooldown);

        // Give/perform the roll
        RollHandler.performRoll(player, result);

        return true;
    }

}