package imp.rngGens.util.holders;

import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class TalismanMenuHolder implements InventoryHolder {

    // The 5 usable slots in the 9-slot menu — the rest are filler.
    public static final int[] TALISMAN_SLOTS = {3, 5}; //

    private Inventory inventory;

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}