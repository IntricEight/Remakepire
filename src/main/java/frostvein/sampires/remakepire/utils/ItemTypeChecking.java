package frostvein.sampires.remakepire.utils;

import org.bukkit.Material;
import org.bukkit.Tag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionType;

public class ItemTypeChecking {
    /**
     * Determine if the item is an empty hand.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is air or nonexistent.
     */
    public static boolean isBareFist(Material type) {
        return type.isAir();
    }

    /**
     * Determine if the item is a sword.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a sword.
     */
    public static boolean isSword(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.WOODEN_SWORD || type == Material.STONE_SWORD || type == Material.COPPER_SWORD || type == Material.IRON_SWORD || type == Material.GOLDEN_SWORD || type == Material.DIAMOND_SWORD || type == Material.NETHERITE_SWORD;
    }

    /**
     * Determine if the item is an axe.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is an axe.
     */
    public static boolean isAxe(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.WOODEN_AXE || type == Material.STONE_AXE || type == Material.COPPER_AXE || type == Material.IRON_AXE || type == Material.GOLDEN_AXE || type == Material.DIAMOND_AXE || type == Material.NETHERITE_AXE;
    }

    /**
     * Determine if the item is classified as a weapon.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a conventional weapon.
     */
    public static boolean isWeapon(Material type) {
        if (type == null) {
            return false;
        }

        return isSword(type) || isAxe(type) || type == Material.MACE || type == Material.TRIDENT;
    }

    /**
     * Determine if the item is a wooden stake.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a wooden sword.
     */
    public static boolean isStake(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.WOODEN_SWORD;
    }

    /**
     * Determine if the item is a bottle of blood.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is an experience bottle.
     */
    public static boolean isBloodBottle(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.EXPERIENCE_BOTTLE;
    }

    /**
     * Retrieve the item type being used for blood bottles in this plugin.
     */
    public static Material getBloodBottleType() {
        return Material.EXPERIENCE_BOTTLE;
    }

    /**
     * Determine if the item is a wooden weapon.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a wooden sword or axe.
     */
    public static boolean isWoodenWeapon(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.WOODEN_SWORD || type == Material.WOODEN_AXE;
    }

    /**
     * Determine if the item is an iron weapon.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a wooden sword or axe.
     */
    public static boolean isIronWeapon(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.IRON_SWORD || type == Material.IRON_AXE;
    }

    /**
     * Determine if an item is a piece of iron armor.
     *
     * @param type the item being checked.
     * @return {@code true} if the item is a piece of iron armor.
     */
    public static boolean isIronArmor(Material type) {
        if (type == null) {
            return false;
        }

        return type == Material.IRON_HELMET || type == Material.IRON_CHESTPLATE || type == Material.IRON_LEGGINGS || type == Material.IRON_BOOTS || type == Material.IRON_HORSE_ARMOR;
    }

    /**
     * Determine if a potion is a splash bottle of water.
     *
     * @param item the item being checked.
     * @return {@code true} if the item does not have potion metadata or is an effectless potion.
     */
    public static boolean isHolyWater(ItemStack item) {
        if (item == null) {
            return false;
        } else if (item.getType() != Material.SPLASH_POTION) {
            return false;
        } else if (!item.hasItemMeta() || !(item.getItemMeta() instanceof PotionMeta potionMeta)) {
            return true;
        } else {
            if (potionMeta.hasCustomEffects()) {
                return false;
            }

            PotionType baseType = potionMeta.getBasePotionType();

            if (baseType != null && baseType != PotionType.WATER) {
                return baseType == PotionType.AWKWARD || baseType == PotionType.MUNDANE || baseType == PotionType.THICK;
            } else {
                return true;
            }
        }
    }

    /**
     * Determine if the item is a water bottle.
     *
     * @param item the item being checked.
     * @return {@code true} if this item is a water bottle.
     */
    public static boolean isWaterBottle(ItemStack item) {
        if (item.getType() != Material.POTION) {
            return false;
        }

        return !item.hasItemMeta() || item.getItemMeta().getPersistentDataContainer().isEmpty();
    }

    /**
     * Determine if an item is raw food.
     *
     * @param item the item being checked.
     * @return {@code true} if the item is raw meat.
     */
    public static boolean isRaw(ItemStack item) {
        final String itemName = item.getType().name();

        if (itemName.contains("RAW")) {
            return true;
        } else {
            return switch (itemName) {
                case "BEEF", "PORKCHOP", "CHICKEN", "RABBIT", "MUTTON" -> true;
                default -> false;
            };
        }
    }

    /**
     * Determine if the item is a proper food item.
     *
     * @param item the item being checked.
     * @return {@code true} if the item is regular food (Check this function for the list of "not-regular" foods)
     */
    public static boolean isActualFood(ItemStack item) {
        final Material type = item.getType();

        if (!type.isEdible()) {
            return false;
        }

        return !type.name().contains("POTION") && type != Material.ENDER_PEARL && type != Material.CHORUS_FRUIT && type != Material.ENCHANTED_GOLDEN_APPLE && type != Material.GOLDEN_APPLE && type != Material.BEETROOT;
    }


    /**
     * Determine if the item is a soul type.
     *
     * @param type the item being checked.
     * @return {@code true} if the item type is a soul.
     */
    public static boolean isSoul(Material type) {
        return isVampireSoul(type) ||  isHumanSoul(type);
    }

    /**
     * Determine if the item is a vampire soul type.
     *
     * @param type the item being checked.
     * @return {@code true} if the item type is a vampire soul.
     */
    public static boolean isVampireSoul(Material type) {
        return type == Material.HEART_OF_THE_SEA;
    }

    /**
     * Determine if the item is a human soul type.
     *
     * @param type the item being checked.
     * @return {@code true} if the item type is a human soul.
     */
    public static boolean isHumanSoul(Material type) {
        return type == Material.NETHER_STAR;
    }
}
