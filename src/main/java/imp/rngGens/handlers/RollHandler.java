package imp.rngGens.handlers;

import imp.rngGens.RngGens;
import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.RollItem;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.FireworkEffect;
import org.bukkit.Sound;
import org.bukkit.entity.Firework;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.FireworkMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class RollHandler {

    // Ticks to wait before each successive "spin" step. Starts fast (1 tick =
    // 0.05s) and slows down toward the end, like a slot machine settling.
    // Tune this array to change how long/dramatic the roll feels.
    private static final int[] SPIN_DELAYS = {1, 1, 1, 2, 2, 2, 3, 3, 4, 5, 6, 8, 10, 12};

    // Cutscene phase 1: the title spins through random item names.
    private static final int[] CUTSCENE_TITLE_DELAYS = {2, 2, 2, 2, 3, 3, 3, 4, 4, 5, 5, 6, 7, 8, 9, 10};
    // Cutscene phase 2: the subtitle spins through random odds, after the pause below.
    private static final int[] CUTSCENE_SUBTITLE_DELAYS = {2, 2, 2, 3, 3, 4, 4, 5, 6, 7, 8, 9};
    // Gap between the title locking in and the subtitle starting to roll.
    private static final long CUTSCENE_PHASE_PAUSE_TICKS = 20L; // 1 second
    // How long the final title+subtitle stays on screen before the item is given.
    private static final long CUTSCENE_FINAL_HOLD_TICKS = 72L; // matches the Title.Times below (fade-in 2 + stay 60 + fade-out 10)

    private static final Random RANDOM = new Random();
    private static final MiniMessage MM = MiniMessage.miniMessage();

    /**
     * Starts the roll animation for a player and, once it finishes, gives
     * them the pre-determined result. The result is decided up front (by
     * RollData.rollItem) so the animation is purely cosmetic — it can't
     * change the outcome, only build suspense toward it.
     */
    public static void performRoll(Player player, RollItem result) {
        List<RollItem> pool = RollData.getItems();
        if (pool.isEmpty()) {
            player.sendMessage(MM.deserialize("<red>No items are configured to roll — check Items.yml."));
            return;
        }
        PlayerData.getPlayerData(player).recordRoll(result.getOdds());
        spinStep(player, pool, result, 0);
    }

    private static void spinStep(Player player, List<RollItem> pool, RollItem result, int step) {
        if (step >= SPIN_DELAYS.length) {
            reveal(player, pool, result);
            return;
        }

        RollItem shown = pool.get(RANDOM.nextInt(pool.size()));
        player.sendActionBar(MM.deserialize("<gray>Rolling... <white>" + shown.getDisplayName()));

        if (PlayerData.getPlayerData(player).getRollSounds()){
            player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.6f, 1.0f + (step * 0.03f));
        }

        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE,
                () -> spinStep(player, pool, result, step + 1),
                SPIN_DELAYS[step]);
    }

    /** Decides whether this roll qualifies for the cutscene, and routes accordingly. */
    private static void reveal(Player player, List<RollItem> pool, RollItem result) {
        long threshold = PlayerData.getPlayerData(player).getCutsceneOddsThreshold();

        if (result.getOdds() >= threshold) {
            startCutscene(player, pool, result);
        } else {
            finishReveal(player, result);
        }
    }

    // ----- Normal (non-cutscene) reveal -----

    private static void finishReveal(Player player, RollItem result) {
        Component message = MM.deserialize(
                "<gray>You rolled: " + result.getDisplayName() + rarityColor(result.getRarity()) + "<bold> " + result.getFormattedOdds());

        player.sendActionBar(message);
        if (PlayerData.getPlayerData(player).getRollSounds()) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);
        }

        ItemStack stack = result.buildItemStack();

        // stack.lore() returns null when the item has no lore at all — append
        // rather than insert at a fixed index so this works regardless of
        // whether the item already had lore lines or not.
        List<Component> lore = stack.lore();
        lore = (lore == null) ? new ArrayList<>() : new ArrayList<>(lore);
        lore.add(MM.deserialize(""));
        lore.add(MM.deserialize("<!italic><bold><#FFFFC5>" + result.getFormattedOdds()));
        stack.lore(lore);

        Map<Integer, ItemStack> leftover = player.getInventory().addItem(stack);
        leftover.values().forEach(item -> player.getWorld().dropItemNaturally(player.getLocation(), item));

        String fireworkString = RngGens.INSTANCE.getConfig().getString("FireworksTier");
        if (result.getRarity().equalsIgnoreCase(fireworkString) && (PlayerData.getPlayerData(player).getRollSounds())){
            launchFirework(player);
        }
    }

    // ----- Cutscene -----

    private static void startCutscene(Player player, List<RollItem> pool, RollItem result) {
        int totalTicks = sumTicks(CUTSCENE_TITLE_DELAYS) + (int) CUTSCENE_PHASE_PAUSE_TICKS
                + sumTicks(CUTSCENE_SUBTITLE_DELAYS) + (int) CUTSCENE_FINAL_HOLD_TICKS + 10;
        player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 1f, 0.3f);
        // Blindness I and Slowness X for dramatic effect, lasting the whole cutscene.
        // No particles/icon — keeps the screen clean during a full-screen moment.
        player.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, totalTicks, 0, false, false, false));
        player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, totalTicks, 9, false, false, false));

        titleRollStep(player, pool, result, 0);
    }

    private static void titleRollStep(Player player, List<RollItem> pool, RollItem result, int step) {
        if (step >= CUTSCENE_TITLE_DELAYS.length) {
            lockTitle(player, pool, result);
            return;
        }

        RollItem shown = pool.get(RANDOM.nextInt(pool.size()));
        Component title = MM.deserialize(rarityColor(shown.getRarity()) + "<bold>" + shown.getDisplayName());

        long stayMillis = CUTSCENE_TITLE_DELAYS[step] * 50L + 50L;
        Title.Times times = Title.Times.times(Duration.ZERO, Duration.ofMillis(stayMillis), Duration.ZERO);
        player.showTitle(Title.title(title, Component.empty(), times));

        // Cutscene sounds always play, regardless of /togglerollsounds.
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 0.3f + (step * 0.03f));

        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE,
                () -> titleRollStep(player, pool, result, step + 1),
                CUTSCENE_TITLE_DELAYS[step]);
    }

    private static void lockTitle(Player player, List<RollItem> pool, RollItem result) {
        Component title = MM.deserialize(rarityColor(result.getRarity()) + "<bold>" + result.getDisplayName());

        // Hold the locked-in title through the pause, until the subtitle starts rolling.
        Title.Times times = Title.Times.times(Duration.ofMillis(50), Duration.ofMillis(CUTSCENE_PHASE_PAUSE_TICKS * 50L), Duration.ZERO);
        player.showTitle(Title.title(title, Component.empty(), times));

        player.playSound(player.getLocation(), Sound.BLOCK_RESPAWN_ANCHOR_CHARGE, 1f, 2.0f);

        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE,
                () -> subtitleRollStep(player, pool, result, 0),
                CUTSCENE_PHASE_PAUSE_TICKS);
    }

    private static void subtitleRollStep(Player player, List<RollItem> pool, RollItem result, int step) {
        if (step >= CUTSCENE_SUBTITLE_DELAYS.length) {
            finishCutscene(player, result);
            return;
        }

        Component title = MM.deserialize(rarityColor(result.getRarity()) + "<bold>" + result.getDisplayName());
        RollItem shown = pool.get(RANDOM.nextInt(pool.size()));
        Component subtitle = MM.deserialize("<gray>" + shown.getFormattedOdds());

        long stayMillis = CUTSCENE_SUBTITLE_DELAYS[step] * 50L + 50L;
        Title.Times times = Title.Times.times(Duration.ZERO, Duration.ofMillis(stayMillis), Duration.ZERO);
        player.showTitle(Title.title(title, subtitle, times));

        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 1f, 0.3f + (step * 0.04f));

        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE,
                () -> subtitleRollStep(player, pool, result, step + 1),
                CUTSCENE_SUBTITLE_DELAYS[step]);
    }

    private static void finishCutscene(Player player, RollItem result) {
        Component title = MM.deserialize(rarityColor(result.getRarity()) + "<bold>" + result.getDisplayName());
        Component subtitle = MM.deserialize("<!italic><bold><#FFFFC5>" + result.getFormattedOdds());

        Title.Times times = Title.Times.times(Duration.ofMillis(100), Duration.ofSeconds(3), Duration.ofMillis(500));
        player.showTitle(Title.title(title, subtitle, times));

        player.playSound(player.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1f, 1f);

        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE, () -> {
            player.removePotionEffect(PotionEffectType.BLINDNESS);
            player.removePotionEffect(PotionEffectType.SLOWNESS);
            finishReveal(player, result);
        }, CUTSCENE_FINAL_HOLD_TICKS);
    }

    private static int sumTicks(int[] delays) {
        int total = 0;
        for (int d : delays) total += d;
        return total;
    }

    private static String rarityColor(String rarity) {
        return switch (rarity.toUpperCase()) {
            case "RARE" -> "<aqua>";
            case "EPIC" -> "<light_purple>";
            case "LEGENDARY" -> "<gold><bold>";
            default -> "<white>"; // COMMON / unrecognized
        };
    }

    private static void launchFirework(Player player) {
        Firework firework = player.getWorld().spawn(player.getLocation(), Firework.class);
        FireworkMeta meta = firework.getFireworkMeta();
        meta.addEffect(FireworkEffect.builder()
                .withColor(Color.YELLOW)
                .with(FireworkEffect.Type.BALL_LARGE)
                .trail(true)
                .build());
        meta.setPower(1);
        firework.setFireworkMeta(meta);

        // Detonate almost immediately instead of waiting for it to fly up
        Bukkit.getScheduler().runTaskLater(RngGens.INSTANCE, firework::detonate, 5L);
    }
}