package frostvein.sampires.remakepire.commands;

import java.util.HashSet;
import java.util.List;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.scheduler.BukkitRunnable;
import frostvein.sampires.remakepire.RemakepirePlugin;
import frostvein.sampires.remakepire.beacons.BeaconSite;
import frostvein.sampires.remakepire.managers.BeaconManager;
import frostvein.sampires.remakepire.utils.ItemTypeChecking;

public class SoulCureCommand implements CommandExecutor {
    private final RemakepirePlugin plugin;
    private BeaconManager beaconManager;
    private HashSet<BeaconSite> beaconDestroyAnimations = new HashSet<>();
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

        } else if ((this.plugin.getConfigManager().doCuresHaveLastingEffects() && this.plugin.getForcedCureChoiceManager().isBeaconBeingUsed(nearestBeacon)) || this.beaconDestroyAnimations.contains(nearestBeacon)) {
            player.sendMessage(Component.text("This beacon is actively being channeled toward a cursed creature.", NamedTextColor.RED));
            return true;
        }

        // Get the soul item from the player
        ItemStack soul = getHeldSoul(player);

        if (soul == null) {
            player.sendMessage(Component.text("An invalid soul has escaped detection, but cannot be cleansed.", NamedTextColor.RED));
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

        // Prevent this beacon from being used for other souls while the animation is destroying the beacon
        this.beaconDestroyAnimations.add(nearestBeacon);

        // Cleanse the soul
        if (ItemTypeChecking.isVampireSoul(soul.getType())) {
            cleanseVampireSoul(nearestBeacon, player, soul);

        } else if (ItemTypeChecking.isHumanSoul(soul.getType())) {
            cleanseHumanSoul(nearestBeacon, player, soul);
        }

        this.playSoulDestructionEffect(nearestBeacon, 40L);
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> destroyBeacon(player, nearestBeacon), 60L);

        return true;
    }

    /**
     * Display particles around the beacon before it is destroyed.
     *
     * @param beacon the beacon being destroyed.
     * @param duration the animation's tick duration.
     */
    private void playSoulDestructionEffect(BeaconSite beacon, long duration) {
        final Location center = beacon.getLocation().clone().add(0.0, 0.5, 0.0);
        final World world = center.getWorld();

        final int interval = 4;

        // Play a sound once on starting the animation
        world.playSound(center, Sound.ENTITY_WARDEN_SONIC_CHARGE, 1F, 0.7F);

        new BukkitRunnable() {
            private int tick = 0;

            @Override
            public void run() {
                // Beacon energy spirals toward the beacon
                if (tick < duration) {
                    final double progress = (double) tick / duration;

                    // Purple vortex rotating around the beacon
                    final double vortexRadius = 1.5 * (0.25 + 0.85 * (1.0 - progress));
                    final Particle.DustOptions vortexDust = new Particle.DustOptions(beacon.getState() == BeaconSite.BeaconState.HOLY ? Color.fromRGB(255, 170, 0) : Color.RED, 1.2F);

                    for (int i = 0; i < 3; ++i) {
                        for (int j = 0; j < 5; ++j) {
                            final double angle = i * 2 * Math.PI / 3 - tick * 0.16 + j * 0.2;
                            final Location point = center.clone().add(Math.cos(angle) * vortexRadius, -0.3 + j * 0.08, Math.sin(angle) * vortexRadius);

                            world.spawnParticle(Particle.DUST, point, 1, 0, 0, 0, 0, vortexDust);
                        }
                    }

                    // The beacon increasingly radiates corruption
                    world.spawnParticle(Particle.ASH, center, 2 + (int) (progress * 10), 0.35, 0.5, 0.35, 0.02);

                    tick += interval;
                    return;
                }

                // End the particles when the beacon is destroyed
                this.cancel();
            }
        }.runTaskTimer(this.plugin, 0L, interval);
    }


    private void destroyBeacon(Player caster, BeaconSite nearestBeacon) {
        // Check for and apply the effects of beacon control
        if (this.plugin.getSessionManager().isHumansFinalStandActive()) {
            // Restore the human's health when humans control all beacons
            this.plugin.getEffectManager().removeHumansFinalStandHealthReduction(caster);

        } else if (this.plugin.getSessionManager().isVampiresEternalNightActive()) {
            // Apply blindness to the human if vampires control all beacons
            this.plugin.getEffectManager().applyEternalNightDarkness(caster);
        }

        // Check if beacons should be damaged by the cure process
        if (plugin.getConfigManager().doCuresHaveLastingEffects()) {
            final Location beaconLocation = nearestBeacon.getLocation().clone().add(0.0, 0.5, 0.0);
            final World world = beaconLocation.getWorld();

            world.spawnParticle(Particle.FLASH, beaconLocation, 1, 0, 0, 0, Color.fromRGB(220, 200, 255));
            world.spawnParticle(Particle.SOUL, beaconLocation, 25, 0.4, 0.8, 0.4, 0.08);
            world.spawnParticle(Particle.SCULK_SOUL, beaconLocation, 30, 0.5, 0.8, 0.5, 0.05);
            world.spawnParticle(Particle.REVERSE_PORTAL, beaconLocation, 80, 0.4, 0.6, 0.4, 0.15);
            world.spawnParticle(Particle.DUST, beaconLocation, 60, 0.6, 1.0, 0.6, 0.0,
                    new Particle.DustOptions(Color.fromRGB(15, 0, 20), 1.8F)
            );

            this.plugin.getForcedCureChoiceManager().createBeaconCorruptionEffects(caster, nearestBeacon);
            nearestBeacon.setState(BeaconSite.BeaconState.PERMANENTLY_DESECRATED);
        }

        // Remove this from the list of active beacon destruction animations
        this.beaconDestroyAnimations.remove(nearestBeacon);

        this.beaconManager.updateBeaconDisplay(nearestBeacon);
        this.beaconManager.saveBeacons();
        this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
        this.beaconManager.checkAndBroadcastCompleteControl();
        this.plugin.getBeaconConversionListener().triggerIfAllBeaconsEvil();
    }

    /**
     * Display the custom effects of cleansing a vampire soul.
     *
     * @param beacon the beacon used for the soul cleanse.
     * @param caster the player cleansing the soul.
     * @param soul the item of the soul.
     */
    private void cleanseVampireSoul(BeaconSite beacon, Player caster, ItemStack soul) {
        caster.sendMessage(Component.text("You place the twisted soul atop the beacon...", NamedTextColor.GOLD));
        caster.sendMessage(Component.text("Divine light tears through the creature's last remains, and sends it scattering to the winds.", NamedTextColor.GOLD));
        caster.sendMessage(Component.text("The last of the beacon's light fades with it.", NamedTextColor.GOLD));

        // Alert all players that a vampire soul has been cleansed
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (!onlinePlayer.equals(caster)) {
                onlinePlayer.sendMessage("A vampire's essence has been released, at a great cost to a beacon.");
            }
        }

        // Remove the soul from the player's inventory
        PlayerInventory inventory = caster.getInventory();
        ItemStack mainHand = inventory.getItemInMainHand(), offHand = inventory.getItemInOffHand();

        if (mainHand.isSimilar(soul)) {
            inventory.setItemInMainHand(soul);

        } else if (offHand.isSimilar(soul)) {
            inventory.setItemInOffHand(null);

        } else {
            inventory.removeItem(soul);
        }

        this.plugin.logInfo("SOUL CLEANSE: " + caster.getName() + " cleansed a vampire soul at: " + beacon.getName());
    }

    /**
     * Display the custom effects of cleansing a human soul.
     *
     * @param beacon the beacon used for the soul cleanse.
     * @param caster the player cleansing the soul.
     * @param soul the item of the soul.
     */
    private void cleanseHumanSoul(BeaconSite beacon, Player caster, ItemStack soul) {
        caster.sendMessage(Component.text("You place the pure soul atop the beacon...", NamedTextColor.DARK_RED));
        caster.sendMessage(Component.text("Divine light reflects back into the beacon, and overwhelms its light.", NamedTextColor.RED));
        caster.sendMessage(Component.text("The soul fades away, but the beacon has been left ruined.", NamedTextColor.RED));

        // Alert all players that a human soul has been cleansed
        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            if (!onlinePlayer.equals(caster)) {
                onlinePlayer.sendMessage("A human's essence has been released, but in doing so has overwhelmed and destroyed a beacon.");
            }
        }

        // Remove the soul from the player's inventory
        PlayerInventory inventory = caster.getInventory();
        ItemStack mainHand = inventory.getItemInMainHand(), offHand = inventory.getItemInOffHand();

        if (mainHand.isSimilar(soul)) {
            inventory.setItemInMainHand(soul);

        } else if (offHand.isSimilar(soul)) {
            inventory.setItemInOffHand(null);

        } else {
            inventory.removeItem(soul);
        }

        this.plugin.logInfo("SOUL CLEANSE: " + caster.getName() + " cleansed a human soul at: " + beacon.getName());
    }

    /**
     * Retrieve the player's held soul item.
     *
     * @param player the player being checked.
     * @return The {@code ItemStack} of the player's held soul.
     */
    private ItemStack getHeldSoul(Player player) {
        if (ItemTypeChecking.isSoul(player.getInventory().getItemInMainHand().getType())) {
            return player.getInventory().getItemInMainHand();

        } else if (ItemTypeChecking.isSoul(player.getInventory().getItemInOffHand().getType())) {
            return player.getInventory().getItemInOffHand();

        } else {
            return null;
        }
    }

    /**
     * Determine if a player is currently holding a soul.
     *
     * @param player the player being checked.
     * @return {@code true} if the player is holding a soul in their hands.
     */
    private boolean isHoldingSoul(Player player) {
        final Material mainHand = player.getInventory().getItemInMainHand().getType();
        final Material offHand = player.getInventory().getItemInOffHand().getType();

        return ItemTypeChecking.isSoul(mainHand) || ItemTypeChecking.isSoul(offHand);
    }
}
