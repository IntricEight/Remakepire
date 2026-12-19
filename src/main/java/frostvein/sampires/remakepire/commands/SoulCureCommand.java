package frostvein.sampires.remakepire.commands;

import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import frostvein.sampires.remakepire.RemakepirePlugin;
import frostvein.sampires.remakepire.beacons.BeaconSite;
import frostvein.sampires.remakepire.managers.BeaconManager;

public class SoulCureCommand implements CommandExecutor {
    private final RemakepirePlugin plugin;
    private BeaconManager beaconManager;
    private final NamespacedKey SOUL_KEY;

    /**
     * Create an instance of the plugin's permadeath setting command handler.
     *
     * @param plugin the host plugin object.
     */
    public SoulCureCommand(RemakepirePlugin plugin) {
        this.plugin = plugin;
        beaconManager = plugin.getBeaconManager();
        SOUL_KEY = new NamespacedKey(plugin, "player_soul");
    }

    /**
     * Handle the command execution of triggering one of the soul cleanses.
     *
     * @return {@code true} if the command didn't trigger a fatal error.
     */
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
            return true;

        } else if (player.getGameMode() == GameMode.SPECTATOR) {
            player.sendMessage(Component.text("Spectators cannot cleanse a soul.", NamedTextColor.RED));
            return true;
        }

        // Ensure the caster is holding a valid soul
        if (!isHoldingSoul(player)) {
            player.sendMessage(Component.text("You must be holding a soul to cleanse it.", NamedTextColor.RED));
            return true;
        }

        // Ensure the caster is within cure range of a holy beacon
        final double cureDistance = this.plugin.getConfigManager().getCureBeaconDistance();
        BeaconSite nearestBeacon = this.plugin.getBeaconManager().getNearestBeacon(player.getLocation(), cureDistance, List.of(BeaconSite.BeaconState.HOLY, BeaconSite.BeaconState.DESECRATED));

        if (nearestBeacon == null) {
            player.sendMessage(Component.text("You must be close to a holy or desecrated beacon to perform this ritual.", NamedTextColor.RED));
            return true;

        } else if (this.plugin.getConfigManager().doCuresHaveLastingEffects() && this.plugin.getForcedCureChoiceManager().isBeaconBeingUsed(nearestBeacon)) {
            player.sendMessage(Component.text("This beacon is actively being channeled toward a cursed creature.", NamedTextColor.RED));
            return true;
        }

        // Get the soul item from the player
        ItemStack soul = getHeldSoul(player);

        if (soul == null) {
            player.sendMessage(Component.text("An invalid soul has escaped detection, but cannot be cured.", NamedTextColor.RED));
            plugin.logInfo("BUG - An invalid item has been considered a soul by " + player.getName() + ", but has been stopped.");
            return true;
        }

        // Check if the soul's owner remains alive
        final Component displayName = soul.getItemMeta().displayName();

        if (displayName == null) {
            player.sendMessage(Component.text("A disconnect between you and the beacon prevents it from determining the soul's validity.", NamedTextColor.RED));
            plugin.logInfo("BUG - Could not find the item name of the soul " + player.getName() + " is attempting to cleanse.");
            return true;
        }

        final String soulName = PlainTextComponentSerializer.plainText().serialize(displayName), suffix = "'s soul";

        if (!soulName.endsWith(suffix)) {
            player.sendMessage(Component.text("A disconnect between you and the beacon prevents it from determining the soul's validity.", NamedTextColor.RED));
            plugin.logInfo("BUG - The format of the soul " + player.getName() + " is attempting to cleanse does not match the expected name format.");
            return true;
        }

        // TODO: Add protection to stop null player detections after development is done
//        final String playerName = soulName.substring(0, soulName.length() - suffix.length());
//        Player soulOwner = Bukkit.getPlayerExact(playerName);

//        if (soulOwner != null && soulOwner.isOnline() && soulOwner.getGameMode() != GameMode.SPECTATOR) {
//            player.sendMessage(Component.text("This soul's host still clings to life...", NamedTextColor.RED));
//            player.sendMessage(Component.text("They must be removed from this plane before their soul can find release.", NamedTextColor.RED));
//            plugin.logInfo("BUG - Player " + player.getName() + " just attempted to cure a living player's soul.");
//            return true;
//        }

        // Cleanse the soul
        if (isVampireSoul(soul.getType())) {
            cureVampireSoul(nearestBeacon, player, soul);

        } else if (isHumanSoul(soul.getType())) {
            releaseHumanSoul(nearestBeacon, player, soul);
        }

        // Check if beacons should be damaged by the cure process
        if (plugin.getConfigManager().doCuresHaveLastingEffects()) {
            this.plugin.getForcedCureChoiceManager().createBeaconCorruptionEffects(player, nearestBeacon);
            nearestBeacon.setState(BeaconSite.BeaconState.PERMANENTLY_DESECRATED);
        }

        this.beaconManager.updateBeaconDisplay(nearestBeacon);
        this.beaconManager.saveBeacons();
        this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
        this.beaconManager.checkAndBroadcastCompleteControl();
        this.plugin.getBeaconConversionListener().triggerIfAllBeaconsEvil();

        return true;
    }


    private void cureVampireSoul(BeaconSite beacon, Player caster, ItemStack soul) {
        caster.sendMessage(Component.text("You place the twisted soul atop the beacon...", NamedTextColor.GOLD));
        caster.sendMessage(Component.text("Divine light tears through the creature's last remains, and sends it scattering to the winds.", NamedTextColor.GOLD));
        caster.sendMessage(Component.text("The last of the beacon's light fades with it.", NamedTextColor.GOLD));

        // Alert all players that a vampire has been cured
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (!onlinePlayer.equals(caster)) {
                onlinePlayer.sendMessage("A vampire's essence has been released at a great cost to a beacon.");
            }
        }

        // Remove the soul from the player's inventory
        PlayerInventory inventory = caster.getInventory();
        ItemStack offhand = inventory.getItemInOffHand();

        if (offhand.isSimilar(soul)) {
            inventory.setItemInOffHand(null);
        } else {
            inventory.removeItem(soul);
        }

        this.plugin.logInfo("SOUL CLEANSE: " + caster.getName() + " cleansed a vampiree soul at: " + beacon.getName());
    }


    private void releaseHumanSoul(BeaconSite beacon, Player caster, ItemStack soul) {
        caster.sendMessage(Component.text("You place the pure soul atop the beacon...", NamedTextColor.DARK_RED));
        caster.sendMessage(Component.text("Divine light reflects back into the beacon, and overwhelms its light.", NamedTextColor.RED));
        caster.sendMessage(Component.text("The soul fades away, but the beacon has been left ruined.", NamedTextColor.RED));

        // Alert all players that a vampire has been cured
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (!onlinePlayer.equals(caster)) {
                onlinePlayer.sendMessage("A human's essence has been released, but in doing so has overwhelmed and destroyed a beacon.");
            }
        }

        // Remove the soul from the player's inventory
        PlayerInventory inventory = caster.getInventory();
        ItemStack offhand = inventory.getItemInOffHand();

        if (offhand.isSimilar(soul)) {
            inventory.setItemInOffHand(null);
        } else {
            inventory.removeItem(soul);
        }

        this.plugin.logInfo("SOUL CLEANSE: " + caster.getName() + " cleansed a human soul at: " + beacon.getName());
    }

    private ItemStack getHeldSoul(Player player) {
        if (isSoul(player.getInventory().getItemInMainHand().getType())) {
            return player.getInventory().getItemInMainHand();

        } else if (isSoul(player.getInventory().getItemInOffHand().getType())) {
            return player.getInventory().getItemInOffHand();

        } else {
            return null;
        }
    }

    private boolean isHoldingSoul(Player player) {
        final Material mainHand = player.getInventory().getItemInMainHand().getType();
        final Material offHand = player.getInventory().getItemInOffHand().getType();

        return isSoul(mainHand) || isSoul(offHand);
    }

    private boolean isSoul(Material type) {
        return isVampireSoul(type) ||  isHumanSoul(type);
    }

    private boolean isVampireSoul(Material type) {
        return type == Material.HEART_OF_THE_SEA;
    }

    private boolean isHumanSoul(Material type) {
        return type == Material.NETHER_STAR;
    }
}
