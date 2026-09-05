package imp.rngGens.util.data;

import imp.impLib.impyml.ImpYML;
import imp.rngGens.RngGens;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class PlayerData {
    public static final Map<UUID, PlayerData> PLAYER_DATA_MAP = new HashMap<>();
    public static final int TALISMAN_SLOT_COUNT = 2;

    private static final File FOLDER = new File(RngGens.INSTANCE.getDataFolder(), "PlayerData");

    static {
        FOLDER.mkdirs();
    }
    @NotNull
    public static PlayerData getPlayerData(UUID uuid){
        if(PLAYER_DATA_MAP.containsKey(uuid)){
            return PLAYER_DATA_MAP.get(uuid);
        }
        return new PlayerData(uuid);
    }

    @NotNull
    public static PlayerData getPlayerData(Player player){
        return getPlayerData(player.getUniqueId());
    }

    private UUID uuid;
    private double baseLuck = 1;
    private double luckMulti = 1;
    private boolean sounds = true;
    private long totalRolls = 0;
    private long bestRollOdds = 0;
    private long cutsceneOddsThreshold = 1_000_000L;
    private final ItemStack[] talismanSlots = new ItemStack[TALISMAN_SLOT_COUNT];

    private File file;
    private ImpYML yml;

    private PlayerData(UUID uuid){
        this.uuid = uuid;
        this.file = new File(FOLDER, uuid + ".yml");
        this.yml = ImpYML.loadFromFile(file,true);

        if(yml.isSet("Player.BaseLuck")){
            this.baseLuck = yml.getDouble("Player.BaseLuck");
        }
        if (yml.isSet("Player.LuckMulti")){
            this.luckMulti = yml.getDouble("Player.LuckMulti");
        }
        if (yml.isSet("Player.RollSounds")){
            this.sounds = yml.getBoolean("Player.RollSounds");
        }
        if (yml.isSet("Player.CutsceneOddsThreshold")){
            this.cutsceneOddsThreshold = yml.getLong("Player.CutsceneOddsThreshold");
        }
        if (yml.isSet("Player.TotalRolls")) {
            this.totalRolls = yml.getLong("Player.TotalRolls");
        }
        if (yml.isSet("Player.BestRollOdds")) {
            this.bestRollOdds = yml.getLong("Player.BestRollOdds");
        }
        for (int i = 0; i < TALISMAN_SLOT_COUNT; i++) {
            String path = "Player.Talismans." + i;
            if (yml.isItemStack(path)) {
                talismanSlots[i] = yml.getItemStack(path);
            }
        }
        PLAYER_DATA_MAP.put(uuid, this);
    }

    public void setRollSounds(boolean sounds){
        this.sounds = sounds;
        yml.set("Player.RollSounds", sounds);
        yml.saveAsync(file);
    }
    public boolean getRollSounds(){
        return sounds;
    }


    public void setBaseLuck(double base){
        this.baseLuck = base;
        yml.set("Player.BaseLuck", base);
        yml.saveAsync(file);
    }
    public double getBaseLuck(){
        return baseLuck;
    }

    public void setLuckMulti(double multi){
        this.luckMulti = multi;
        yml.set("Player.LuckMulti", multi);
        yml.saveAsync(file);
    }
    public double getLuckMulti(){
        return luckMulti;
    }

    public void setCutsceneOddsThreshold(long odds){
        this.cutsceneOddsThreshold = odds;
        yml.set("Player.CutsceneOddsThreshold", odds);
        yml.saveAsync(file);
    }
    public long getCutsceneOddsThreshold(){
        return cutsceneOddsThreshold;
    }

    /** Returns a clone of what's in the given talisman slot, or null if empty. */
    public ItemStack getTalismanSlot(int index) {
        ItemStack item = talismanSlots[index];
        return item == null ? null : item.clone();
    }

    public void setTalismanSlot(int index, ItemStack item) {
        talismanSlots[index] = (item == null || item.getType().isAir()) ? null : item.clone();
        yml.set("Player.Talismans." + index, talismanSlots[index]);
        yml.saveAsync(file);
    }

    /** Sum of every equipped talisman's luck-multi bonus. */
    public double getTalismanLuckBonus() {
        double total = 0;
        for (ItemStack item : talismanSlots) {
            if (item == null) continue;
            Double bonus = TalismanData.getTalismanBonus(item);
            if (bonus != null) total += bonus;
        }
        return total;
    }

    /** The luck multi actually used for rolling — base multi plus every equipped talisman's bonus. */
    public double getEffectiveLuckMulti() {
        return luckMulti + getTalismanLuckBonus();
    }
    /** Called once per successful roll, from RollHandler — covers both /roll and AutoRoll. */
    public void recordRoll(long odds) {
        this.totalRolls++;
        if (odds > this.bestRollOdds) {
            this.bestRollOdds = odds;
        }
        yml.set("Player.TotalRolls", totalRolls);
        yml.set("Player.BestRollOdds", bestRollOdds);
        yml.saveAsync(file);
    }

    public long getTotalRolls() {
        return totalRolls;
    }

    public long getBestRollOdds() {
        return bestRollOdds;
    }

    /** Base luck times effective luck multi (base + every equipped talisman) — the actual value rolls are weighted by. */
    public double getTotalLuck() {
        return getBaseLuck() * getEffectiveLuckMulti();
    }


    public void save(Boolean async){
        yml.set("Player.BaseLuck", baseLuck);
        yml.set("Player.LuckMulti", luckMulti);
        yml.set("Player.RollSounds", sounds);
        yml.set("Player.CutsceneOddsThreshold", cutsceneOddsThreshold);
        yml.set("Player.TotalRolls", totalRolls);
        yml.set("Player.BestRollOdds", bestRollOdds);
        for (int i = 0; i < TALISMAN_SLOT_COUNT; i++) {
            yml.set("Player.Talismans." + i, talismanSlots[i]);
        }
        if (async){
            yml.saveAsync(file);
        }else {
            try{
                yml.save(file);
            } catch (IOException e){
                throw new RuntimeException(e);
            }
        }
    }
    public void unload(){
        PLAYER_DATA_MAP.remove(uuid);
    }
}