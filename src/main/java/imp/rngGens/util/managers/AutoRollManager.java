package imp.rngGens.util.managers;

import imp.rngGens.RngGens;
import imp.rngGens.handlers.RollHandler;
import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.RollItem;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class AutoRollManager {

    private final RngGens plugin;
    private final CooldownManager cooldownManager;

    private final Map<UUID, BukkitTask> autoRolls = new HashMap<>();
    private final Map<UUID, Long> lastMoveTime = new HashMap<>();

    public AutoRollManager(RngGens plugin, CooldownManager cooldownManager) {
        this.plugin = plugin;
        this.cooldownManager = cooldownManager;
    }

    /**
     * Returns whether the player currently has AutoRoll enabled.
     */
    public boolean isAutoRolling(Player player) {
        return autoRolls.containsKey(player.getUniqueId());
    }

    /**
     * Called from the movement listener. Only actually tracks anything for
     * players who are currently autorolling, to avoid needless map writes
     * for everyone else on every move event.
     */
    public void recordMovement(Player player) {
        UUID uuid = player.getUniqueId();
        if (autoRolls.containsKey(uuid)) {
            lastMoveTime.put(uuid, System.currentTimeMillis());
        }
    }

    /**
     * Starts AutoRoll for the player.
     */
    public void start(Player player) {

        UUID uuid = player.getUniqueId();

        // Don't start another AutoRoll if one is already running
        if (autoRolls.containsKey(uuid)) {
            return;
        }

        // Make sure there are items to roll
        if (RollData.getItems().isEmpty()) {
            player.sendRichMessage(
                    "<red>There's nothing to roll yet — ask an admin to add items!"
            );
            return;
        }

        // Make sure they have inventory space
        if (!hasEmptySlot(player)) {
            player.sendRichMessage(
                    "<red>Your inventory is full — make room before autorolling!"
            );
            return;
        }

        player.sendRichMessage("<green>AutoRoll <bold>enabled</bold>!");

        lastMoveTime.put(uuid, System.currentTimeMillis());

        // Skip the immediate roll if they're still on cooldown from a manual /roll —
        // the scheduled loop below will pick up from there.
        if (!cooldownManager.isOnCooldown(player, "roll")) {
            performRoll(player);
        }

        // Schedule the next roll
        scheduleNextRoll(player);
    }

    /**
     * Stops AutoRoll for the player.
     */
    public void stop(Player player) {

        UUID uuid = player.getUniqueId();

        BukkitTask task = autoRolls.remove(uuid);
        lastMoveTime.remove(uuid);

        if (task != null) {
            task.cancel();
        }

        player.sendRichMessage("<red>AutoRoll <bold>disabled</bold>!");
    }

    /**
     * Stops AutoRoll without sending a message.
     * Useful when a player leaves.
     */
    public void stopSilently(Player player) {

        UUID uuid = player.getUniqueId();

        BukkitTask task = autoRolls.remove(uuid);
        lastMoveTime.remove(uuid);

        if (task != null) {
            task.cancel();
        }
    }

    /**
     * Stops every active AutoRoll.
     * Used when the plugin shuts down.
     */
    public void stopAll() {

        for (BukkitTask task : autoRolls.values()) {
            task.cancel();
        }

        autoRolls.clear();
        lastMoveTime.clear();
    }

    private void scheduleNextRoll(Player player) {

        UUID uuid = player.getUniqueId();

        int cooldown = cooldownManager.getConfiguredSeconds(player, "imp.rollcooldown.", plugin.getConfig().getInt("roll.default-cooldown", 5));

        BukkitTask task = plugin.getServer().getScheduler().runTaskLater(
                plugin,
                () -> {

                    // Player may have left
                    if (!player.isOnline()) {
                        autoRolls.remove(uuid);
                        lastMoveTime.remove(uuid);
                        return;
                    }

                    // Make sure AutoRoll wasn't disabled
                    if (!autoRolls.containsKey(uuid)) {
                        return;
                    }

                    // Stop if they've been AFK too long
                    long timeoutMillis = plugin.getConfig().getInt("AutoRollInactivityTimeoutSeconds", 300) * 1000L;
                    Long lastMoved = lastMoveTime.get(uuid);
                    if (lastMoved != null && System.currentTimeMillis() - lastMoved >= timeoutMillis) {

                        autoRolls.remove(uuid);
                        lastMoveTime.remove(uuid);

                        player.sendRichMessage(
                                "<red>AutoRoll stopped — you've been inactive for too long!"
                        );

                        return;
                    }

                    // Check inventory space
                    if (!hasEmptySlot(player)) {

                        autoRolls.remove(uuid);
                        lastMoveTime.remove(uuid);

                        player.sendRichMessage(
                                "<red>AutoRoll stopped — your inventory is full!"
                        );

                        return;
                    }

                    // Perform roll
                    performRoll(player);

                    // Schedule the next roll
                    scheduleNextRoll(player);
                },
                cooldown * 20L
        );

        autoRolls.put(uuid, task);
    }

    private void performRoll(Player player) {

        PlayerData playerData = PlayerData.getPlayerData(player);

        double baseLuck = playerData.getBaseLuck();

        double totalLuck = baseLuck * playerData.getEffectiveLuckMulti();

        RollItem result = RollData.rollItem(totalLuck);

        RollHandler.performRoll(player, result);

        // Occupy the same cooldown /roll uses, so a manual roll can't sneak in between ticks
        int cooldown = cooldownManager.getConfiguredSeconds(player, "imp.rollcooldown.", plugin.getConfig().getInt("roll.default-cooldown", 5));
        cooldownManager.setCooldown(player, "roll", cooldown);
    }

    private boolean hasEmptySlot(Player player) {

        for (ItemStack item : player.getInventory().getStorageContents()) {

            if (item == null || item.getType() == Material.AIR) {
                return true;
            }
        }

        return false;
    }


}