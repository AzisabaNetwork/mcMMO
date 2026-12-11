package com.gmail.nossr50.util;

import static java.util.Objects.requireNonNull;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Storage Boxes (StorageBox plugin) are single items that hold any number of one material.
 * <p>
 * Material-only consumption would delete a whole box whose item type is the stored material (a box of wheat seeds
 * is a {@code WHEAT_SEEDS} item), so consumers take from what is stored instead. The box state lives in its
 * persistent data ({@code storagebox:type}, {@code storagebox:amount}), which StorageBox reads before anything
 * else, so plain Bukkit API is enough: neither plugin references the other's classes. StorageBox refreshes the
 * box's name and lore once the amount changed.
 */
public final class StorageBoxItems {
    private static final NamespacedKey TYPE_KEY =
            requireNonNull(NamespacedKey.fromString("storagebox:type"));
    private static final NamespacedKey AMOUNT_KEY =
            requireNonNull(NamespacedKey.fromString("storagebox:amount"));

    private StorageBoxItems() {
    }

    /**
     * Checks if an item is a Storage Box.
     *
     * @param item the item to check
     * @return true if the item is a Storage Box, whatever it holds
     */
    public static boolean isStorageBox(@Nullable ItemStack item) {
        if (item == null || !item.hasItemMeta()) {
            return false;
        }
        final ItemMeta meta = item.getItemMeta();
        return meta != null
                && meta.getPersistentDataContainer().has(TYPE_KEY, PersistentDataType.STRING);
    }

    /**
     * Gets how many items of a material a Storage Box holds.
     *
     * @param item the item to check
     * @param material the stored material to look for
     * @return the stored amount, or 0 if the item is not a Storage Box holding that material
     */
    public static long getStoredAmount(@Nullable ItemStack item, @NotNull Material material) {
        if (item == null || item.getType() != material || !item.hasItemMeta()) {
            return 0;
        }
        final ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }
        final PersistentDataContainer data = meta.getPersistentDataContainer();
        if (!material.name().equals(data.get(TYPE_KEY, PersistentDataType.STRING))) {
            return 0;
        }
        final Long amount = data.get(AMOUNT_KEY, PersistentDataType.LONG);
        return amount == null ? 0 : Math.max(0, amount);
    }

    /**
     * Takes items out of a Storage Box, updating the given stack in place.
     *
     * @param box the Storage Box item
     * @param material the stored material to take
     * @param amount the most items to take
     * @return how many items were taken
     */
    public static long take(@NotNull ItemStack box, @NotNull Material material, long amount) {
        final long stored = getStoredAmount(box, material);
        final long taken = Math.min(stored, amount);
        if (taken <= 0) {
            return 0;
        }
        final ItemMeta meta = requireNonNull(box.getItemMeta());
        meta.getPersistentDataContainer().set(AMOUNT_KEY, PersistentDataType.LONG, stored - taken);
        box.setItemMeta(meta);
        return taken;
    }
}
