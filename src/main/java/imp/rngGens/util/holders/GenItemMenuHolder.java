package imp.rngGens.util.holders;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.jetbrains.annotations.NotNull;

public class GenItemMenuHolder implements InventoryHolder {

    public static final int TARGET_SLOT = 4;

    private final Material blockMaterial;
    private Inventory inventory;

    public GenItemMenuHolder(Material blockMaterial) {
        this.blockMaterial = blockMaterial;
    }

    public Material getBlockMaterial() {
        return blockMaterial;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}