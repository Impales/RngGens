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


    public boolean isAutoRolling(Player player) {
        return autoRolls.containsKey(player.getUniqueId());
    }


    public void recordMovement(Player player) {
        UUID uuid = player.getUniqueId();
        if (autoRolls.containsKey(uuid)) {
            lastMoveTime.put(uuid, System.currentTimeMillis());
        }
    }


    public void start(Player player) {

        UUID uuid = player.getUniqueId();

        if (autoRolls.containsKey(uuid)) {
            return;
        }


        if (RollData.getItems().isEmpty()) {
            player.sendRichMessage(
                    "<red>There's nothing to roll yet — ask an admin to add items!"
            );
            return;
        }


        if (!hasEmptySlot(player)) {
            player.sendRichMessage(
                    "<red>Your inventory is full — make room before autorolling!"
            );
            return;
        }

        player.sendRichMessage("<green>AutoRoll <bold>enabled</bold>!");

        lastMoveTime.put(uuid, System.currentTimeMillis());


        if (!cooldownManager.isOnCooldown(player, "roll")) {
            performRoll(player);
        }


        scheduleNextRoll(player);
    }


    public void stop(Player player) {

        UUID uuid = player.getUniqueId();

        BukkitTask task = autoRolls.remove(uuid);
        lastMoveTime.remove(uuid);

        if (task != null) {
            task.cancel();
        }

        player.sendRichMessage("<red>AutoRoll <bold>disabled</bold>!");
    }

    public void stopSilently(Player player) {

        UUID uuid = player.getUniqueId();

        BukkitTask task = autoRolls.remove(uuid);
        lastMoveTime.remove(uuid);

        if (task != null) {
            task.cancel();
        }
    }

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


                    if (!player.isOnline()) {
                        autoRolls.remove(uuid);
                        lastMoveTime.remove(uuid);
                        return;
                    }


                    if (!autoRolls.containsKey(uuid)) {
                        return;
                    }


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


                    if (!hasEmptySlot(player)) {

                        autoRolls.remove(uuid);
                        lastMoveTime.remove(uuid);

                        player.sendRichMessage(
                                "<red>AutoRoll stopped — your inventory is full!"
                        );

                        return;
                    }


                    performRoll(player);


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