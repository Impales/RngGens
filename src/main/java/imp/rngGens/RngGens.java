package imp.rngGens;

import imp.rngGens.commands.*;
import imp.rngGens.events.GenMenuEvent;
import imp.rngGens.events.GeneratorBlockEvent;
import imp.rngGens.events.OnLeaveEvent;
import imp.rngGens.events.TalismanMenuEvent;
import imp.rngGens.listeners.AutoRollListener;
import imp.rngGens.listeners.AutoRollMoveListener;
import imp.rngGens.util.data.PlayerData;
import imp.rngGens.util.data.RollData;
import imp.rngGens.util.managers.AutoRollManager;
import imp.rngGens.util.managers.CooldownManager;
import imp.rngGens.util.managers.GeneratorManager;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;
import imp.rngGens.placeholders.RngGensExpansion;

public final class RngGens extends JavaPlugin {

    public static RngGens INSTANCE;
    CooldownManager cooldownManager;
    AutoRollManager autoRollManager;

    @Override
    public void onEnable() {
        INSTANCE = this;
        saveDefaultConfig();

        PluginManager pm = getServer().getPluginManager();

        cooldownManager = new CooldownManager();
        autoRollManager = new AutoRollManager(this, cooldownManager);

        pm.registerEvents(new AutoRollListener(autoRollManager), this);
        pm.registerEvents(new AutoRollMoveListener(autoRollManager), this);

        RollData.load();
        getCommand("roll").setExecutor(new RollCMD(this, cooldownManager));
        getCommand("addrollitem").setExecutor(new AddRollItemCMD());
        getCommand("removerollitem").setExecutor(new RemoveRollItemCMD());
        getCommand("rolldata").setExecutor(new RollDataCMD());
        getCommand("togglerollsounds").setExecutor(new ToggleRollSoundsCMD());
        getCommand("autoroll").setExecutor(new AutoRollCMD(autoRollManager));
        getCommand("setcutscenelimit").setExecutor(new SetCutsceneLimitCMD());
        getCommand("talismans").setExecutor(new TalismansCMD());
        getCommand("settalisman").setExecutor(new SetTalismanCMD());
        pm.registerEvents(new TalismanMenuEvent(), this);

        getCommand("setgenitem").setExecutor(new SetGenItemCMD());
        pm.registerEvents(new GenMenuEvent(), this);
        pm.registerEvents(new GeneratorBlockEvent(), this);

        GeneratorManager.restoreAll();

        pm.registerEvents(new OnLeaveEvent(), this);
        if (pm.isPluginEnabled("PlaceholderAPI")) {
            new RngGensExpansion(this).register();
        }
    }

    @Override
    public void onDisable() {
        for (PlayerData value : PlayerData.PLAYER_DATA_MAP.values()) {
            value.save(false);
        }
        if (autoRollManager != null) {
            autoRollManager.stopAll();
        }

    }
}