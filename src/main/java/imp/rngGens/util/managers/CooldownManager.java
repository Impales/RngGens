package imp.rngGens.util.managers;

import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class CooldownManager {

    private final Map<String, Map<UUID, Long>> cooldowns = new HashMap<>();

    public boolean isOnCooldown(Player player, String id) {
        UUID uuid = player.getUniqueId();

        Map<UUID, Long> commandCooldowns = cooldowns.get(id);

        if (commandCooldowns == null) {
            return false;
        }

        Long cooldownEnd = commandCooldowns.get(uuid);

        if (cooldownEnd == null) {
            return false;
        }

        if (System.currentTimeMillis() >= cooldownEnd) {
            commandCooldowns.remove(uuid);
            return false;
        }

        return true;
    }

    public long getRemainingMillis(Player player, String id) {
        Map<UUID, Long> commandCooldowns = cooldowns.get(id);

        if (commandCooldowns == null) {
            return 0;
        }

        Long cooldownEnd = commandCooldowns.get(player.getUniqueId());

        if (cooldownEnd == null) {
            return 0;
        }

        long remaining = cooldownEnd - System.currentTimeMillis();

        if (remaining <= 0) {
            commandCooldowns.remove(player.getUniqueId());
            return 0;
        }

        return remaining;
    }

    public double getRemainingSeconds(Player player, String id) {
        return getRemainingMillis(player, id) / 1000.0;
    }

    public void setCooldown(Player player, String id, double seconds) {
        UUID uuid = player.getUniqueId();

        long duration = (long) (seconds * 1000);

        cooldowns
                .computeIfAbsent(id, k -> new HashMap<>())
                .put(uuid, System.currentTimeMillis() + duration);
    }

    public void removeCooldown(Player player, String id) {
        Map<UUID, Long> commandCooldowns = cooldowns.get(id);

        if (commandCooldowns != null) {
            commandCooldowns.remove(player.getUniqueId());
        }
    }

    public void clearAll() {
        cooldowns.clear();
    }

    /**
     * Scans the player's permissions for "<prefix><N>" (e.g. "imp.rollcooldown.10")
     * and returns the smallest matching N — the most generous cooldown they qualify
     * for. Falls back to defaultSeconds if they have none of the permissions.
     */
    public int getConfiguredSeconds(Player player, String permissionPrefix, int defaultSeconds) {
        for (int seconds = 4; seconds <= 60; seconds++) {
            if (player.hasPermission(permissionPrefix + seconds)) {
                return seconds;
            }
        }
        return defaultSeconds;
    }
}