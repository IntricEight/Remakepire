package frostvein.sampires.remakepire.listeners;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.util.Vector;
import frostvein.sampires.remakepire.RemakepirePlugin;
import frostvein.sampires.remakepire.beacons.BeaconSite.BeaconState;
import frostvein.sampires.remakepire.managers.VampireManager;
import frostvein.sampires.remakepire.utils.ItemTypeChecking;

public class DeathHandler implements Listener {
    private final RemakepirePlugin plugin;
    private final VampireManager vampireManager;
    private final Map<UUID, Material> lastWeaponUsed = new HashMap<>();
    private final Map<UUID, UUID> woodenStakeKills = new HashMap<>();
    public static final String PERMAKILLED_TAG = "perma_dead", PERMAKILL_PROCESSING_TAG = "PermaKilled", PERMADEATH_CHOSEN_TAG = "PermadeathChosen", PROMOTION_BAN_PENDING_TAG = "PromotionBanPending";
    private final FileConfiguration textConfig;
    private final boolean CUSTOM_DEATH_MESSAGES;
    private final NamespacedKey SOUL_KEY;

    /**
     * Create an instance of the Death Handler listener.
     *
     * @param plugin the host plugin object.
     */
    public DeathHandler(RemakepirePlugin plugin) {
        this.plugin = plugin;
        this.vampireManager = plugin.getVampireManager();
        this.textConfig = this.plugin.getTextConfig();

        this.CUSTOM_DEATH_MESSAGES = this.textConfig.getBoolean("custom-global-announcements", false);
        SOUL_KEY = new NamespacedKey(plugin, "player_soul");
    }

    /**
     * Log the victim within the register of staked individuals.
     *
     * @param victim the player who has been killed.
     * @param killer the player who staked the victim.
     */
    public void registerWoodenStakeKill(Player victim, Player killer) {
        this.woodenStakeKills.put(victim.getUniqueId(), killer.getUniqueId());
        this.plugin.logInfo("DEBUG: Registered wooden stake kill - Victim: " + victim.getName() + ", Killer: " + killer.getName());
    }

    /**
     * Update the player tags and update the death counters when players respawn.
     *
     * @param event a player has respawned.
     */
    @EventHandler
    public void onPlayerPostRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        final boolean wasVampire = this.vampireManager.isVampire(player);
        final boolean wasHuman = this.vampireManager.isHuman(player);

        if (wasVampire && player.getScoreboardTags().contains(PERMAKILL_PROCESSING_TAG)) {
            this.vampireManager.killPlayerPermanently(player);
            player.removeScoreboardTag(PERMAKILL_PROCESSING_TAG);

        } else if (wasHuman && player.getScoreboardTags().contains(PERMADEATH_CHOSEN_TAG)) {
            this.vampireManager.killPlayerPermanently(player);
            player.removeScoreboardTag(PERMADEATH_CHOSEN_TAG);

        } else if (wasVampire && player.getScoreboardTags().contains(PROMOTION_BAN_PENDING_TAG)) {
            this.vampireManager.applyPromotionBan(player);
            player.removeScoreboardTag(PROMOTION_BAN_PENDING_TAG);
        }

        if (wasHuman) {
            this.plugin.getServer().getScheduler().runTask(this.plugin, () -> {
                try {
                    Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
                    Objective deathObjective = mainScoreboard.getObjective("vsmp_death");

                    // Make sure the player doesn't respawn with an illegal number of lives
                    if (deathObjective != null) {
                        final int currentDeaths = deathObjective.getScore(player.getName()).getScore();
                        final int maxDeaths = this.plugin.getConfigManager().getHumanLifeCount();

                        if (currentDeaths > maxDeaths) {
                            deathObjective.getScore(player.getName()).setScore(maxDeaths);
                            this.plugin.logInfo("Capped death count for " + player.getName() + " at " + maxDeaths + " (was " + currentDeaths + ")");
                        }
                    }
                } catch (Exception e) {
                    this.plugin.getLogger().warning("Failed to cap death count for " + player.getName() + ": " + e.getMessage());
                    e.printStackTrace();
                }
            });
        }

        if (wasVampire) {
            // Clear the claw hit counter from a vampire when they die
            this.plugin.getCombatListener().clearClawCounter(player.getUniqueId());
        }

        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
            if (this.plugin.getBeaconMajorityManager() != null) {
                this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
            }

            final double maxHealth = player.getAttribute(Attribute.MAX_HEALTH).getValue();
            player.setHealth(maxHealth);
            this.plugin.getLogger().fine(player.getName() + " respawned with " + maxHealth + " HP (full health)");
        }, 5L);

        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
            if (!event.isBedSpawn() && wasVampire) {
                player.setRespawnLocation(this.plugin.getVampireRespawnLocation());
                player.teleport(this.plugin.getVampireRespawnLocation());
            }
        }, 7L);

        this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> checkAndAnnounceTeamElimination(this.plugin, wasHuman, wasVampire), 10L);
    }

    /**
     * Determine if a team has been eliminated from the game.
     *
     * @param plugin the host plugin object.
     * @param affectedWasHuman {@code true} if the killed player was a human.
     * @param affectedWasVampire {@code true} if the killed player was a vampire.
     */
    public static void checkAndAnnounceTeamElimination(RemakepirePlugin plugin, boolean affectedWasHuman, boolean affectedWasVampire) {
        if (plugin.getSessionManager().isSessionActive()) {
            int aliveHumans = 0, aliveVampires = 0;

            for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                if (onlinePlayer.getGameMode() == GameMode.SURVIVAL || onlinePlayer.getGameMode() == GameMode.ADVENTURE) {
                    if (plugin.getVampireManager().isHuman(onlinePlayer)) {
                        ++aliveHumans;
                    } else if (plugin.getVampireManager().isVampire(onlinePlayer)) {
                        ++aliveVampires;
                    }
                }
            }

            if (aliveHumans == 0 && affectedWasHuman) {
                announceAllHumansDeadStatic(plugin);
            } else if (aliveVampires == 0 && affectedWasVampire) {
                announceHumansWinStatic(plugin);
            }
        }
    }

    /**
     * Announce the elimination of the human team.
     *
     * @param plugin the host plugin object.
     */
    private static void announceAllHumansDeadStatic(RemakepirePlugin plugin) {
        plugin.logInfo("ALL HUMANS ELIMINATED");

        // Retrieve the current state of the beacon network
        final int totalBeacons = plugin.getBeaconManager().getAllBeacons().size();
        final int evilBeacons = plugin.getBeaconManager().getAllEvilBeacons().size();
        final boolean allBeaconsDesecrated = totalBeacons > 0 && evilBeacons == totalBeacons;
        final String townName = plugin.getConfigManager().getTownName();

        final Title title = Title.title(
                Component.text("The last human has fallen.", NamedTextColor.RED),
                Component.empty(),
                Title.Times.times(
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(2)
                ));

        // Inform all players that the last human has been killed/turned
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
            player.sendMessage("");
            player.sendMessage(Component.text("The last defender of humanity has fallen...", NamedTextColor.RED));

            if (allBeaconsDesecrated) {
                player.sendMessage(Component.text("Darkness reigns supreme over " + townName + ". You are free.", NamedTextColor.RED));
            } else {
                player.sendMessage(Component.text("Now only the beacons lie between you and freedom.", NamedTextColor.RED));
            }

            player.sendMessage("");
            player.playSound(player.getLocation(), Sound.ENTITY_WITHER_SPAWN, SoundCategory.MASTER, 1.0F, 0.5F);
        }
    }

    /**
     * Announce the elimination of the vampire team.
     *
     * @param plugin the host plugin object.
     */
    private static void announceHumansWinStatic(RemakepirePlugin plugin) {
        plugin.logInfo("ALL VAMPIRES ELIMINATED");

        final int totalBeacons = plugin.getBeaconManager().getAllBeacons().size();
        final int holyBeacons = plugin.getBeaconManager().getHolyBeacons().size();
        final boolean allBeaconsHoly = totalBeacons > 0 && holyBeacons == totalBeacons;
        final boolean anyPermanentlyCorrupted = plugin.getBeaconManager().getAllBeacons().stream().anyMatch((beacon) -> beacon.getState() == BeaconState.PERMANENTLY_DESECRATED);
        final boolean trappedWhenPermanentlyCorrupted = plugin.getConfigManager().doCorruptedBeaconsTrapHumans();
        final String townName = plugin.getConfigManager().getTownName();

        final Title title = Title.title(
                Component.text("The last vampire has fallen.", NamedTextColor.GREEN),
                Component.empty(),
                Title.Times.times(
                        Duration.ofSeconds(1),
                        Duration.ofSeconds(5),
                        Duration.ofSeconds(2)
                ));

        // Inform all players that the last vampire has been killed/cured
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showTitle(title);
            player.sendMessage("");
            player.sendMessage(Component.text("The last creature of darkness has fallen...", NamedTextColor.GREEN));

            if (anyPermanentlyCorrupted) {
                player.sendMessage(Component.text("But a beacon of light has been permanently corrupted.", NamedTextColor.GRAY));

                if (trappedWhenPermanentlyCorrupted) {
                    player.sendMessage(Component.text("The creatures of the night have been vanquished, but you are stuck in " + townName + ", forever.", NamedTextColor.GRAY));
                } else {
                    player.sendMessage(Component.text("The creatures of the night have been vanquished, but does freedom await you?", NamedTextColor.GRAY));
                }
            } else if (allBeaconsHoly) {
                player.sendMessage(Component.text("Light reigns supreme over " + townName + ". You are free.", NamedTextColor.GREEN));
            } else {
                player.sendMessage(Component.text("Now only the beacons lie between you and freedom.", NamedTextColor.GRAY));
            }

            player.sendMessage("");
            player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.MASTER, 1.0F, 1.0F);
        }
    }

    /**
     * Record the last weapon used on a player by another player.
     *
     * @param event an entity being damaged by another entity.
     */
    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (event.getEntity() instanceof Player victim && event.getDamager() instanceof Player attacker) {
            ItemStack weapon = attacker.getInventory().getItemInMainHand();

            this.lastWeaponUsed.put(victim.getUniqueId(), weapon.getType());
        }
    }

    /**
     * Handle the death counter and apply the promotion ban on a player's death.
     *
     * @param event a player dies.
     */
    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity(), killer = victim.getKiller();
        final UUID trackedKillerUUID = this.woodenStakeKills.remove(victim.getUniqueId());

        if (trackedKillerUUID != null && killer == null) {
            Player trackedKiller = this.plugin.getServer().getPlayer(trackedKillerUUID);

            if (trackedKiller != null) {
                killer = trackedKiller;
                this.plugin.logInfo("DEBUG: Retrieved tracked wooden stake killer: " + killer.getName() + " for victim: " + victim.getName());
            }
        }

        // Increase the death counter for humans
        if (this.vampireManager.isHuman(victim)) {
            try {
                Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
                Objective deathObjective = mainScoreboard.getObjective("vsmp_death");

                if (deathObjective != null) {
                    final int currentDeaths = deathObjective.getScore(victim.getName()).getScore();
                    deathObjective.getScore(victim.getName()).setScore(currentDeaths + 1);
                    this.plugin.logInfo("Incremented death count for " + victim.getName() + " to " + (currentDeaths + 1));
                }
            } catch (Exception e) {
                this.plugin.getLogger().warning("Failed to increment death count for " + victim.getName() + ": " + e.getMessage());
                e.printStackTrace();
            }
        }

        if (killer != null) {
            this.handleVampirePvPDeath(victim, killer, event);

        } else if (this.vampireManager.isVampire(victim)) {
            victim.addScoreboardTag(PROMOTION_BAN_PENDING_TAG);
        }

        // Only drop the books and soul if the player is permadying
        if (victim.getScoreboardTags().contains(PERMADEATH_CHOSEN_TAG) || victim.getScoreboardTags().contains(PERMAKILL_PROCESSING_TAG)) {
            this.dropCureBooks(victim);
            this.dropPlayerSoul(victim);
            this.dropHeldSouls(victim);
        }
    }

    /**
     * Determine if the human has exhausted their life count and should be permakilled.
     *
     * @param player the human whose lives are being checked.
     * @return {@code true} if the player has run out of lives.
     */
    public boolean shouldHumanPermadie(Player player) {
        // Vampires should not be permakilled by this function
        if (player == null || this.plugin.getVampireManager().isVampire(player)) {
            return false;
        }

        try {
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            Objective deathObjective = mainScoreboard.getObjective("vsmp_death");

            if (deathObjective != null) {
                final int deaths = deathObjective.getScore(player.getName()).getScore();

                // Only force the perma death if the human has run out of lives OR permadeath is set to ABSOLUTE
                if (deaths >= this.plugin.getConfigManager().getHumanLifeCount() || this.plugin.getPermadeathManager().hasAbsolutePermadeathEnabled(player)) {
                    return true;
                }
            }
        } catch (Exception e) {
            this.plugin.getLogger().warning("Failed to check death count for " + player.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }

        return false;
    }

    /**
     * Check if the weapon used a stake, and whether it would have a permanent effect on the victim.
     *
     * @param victim the player who was killed.
     * @param killer the player who killed the victim.
     * @param event a player dies.
     */
    private void handleVampirePvPDeath(Player victim, Player killer, PlayerDeathEvent event) {
        Material weaponType = killer.getInventory().getItemInMainHand().getType();
        boolean killedWithStake = ItemTypeChecking.isStake(weaponType);
        Material lastWeapon = this.lastWeaponUsed.get(victim.getUniqueId());

        if (!killedWithStake && lastWeapon != null) {
            killedWithStake = ItemTypeChecking.isStake(lastWeapon);

            if (killedWithStake) {
                this.plugin.logInfo("DEBUG: Using tracked last weapon: " + lastWeapon + " (current weapon broke/dropped)");
            }
        }

        this.plugin.logInfo("DEBUG: PvP Death - Victim: " + victim.getName() + ", CurrentWeapon: " + weaponType + ", LastTrackedWeapon: " + lastWeapon + ", IsWoodenWeapon: " + killedWithStake + ", IsVampire: " + this.vampireManager.isVampire(victim) + ", IsStage1: " + this.vampireManager.isVampireStage1(victim) + ", VictimTags: " + victim.getScoreboardTags());
        this.lastWeaponUsed.remove(victim.getUniqueId());
        this.woodenStakeKills.remove(victim.getUniqueId());

        if (this.vampireManager.isVampire(victim)) {
            final int woodenStakeThreshold = this.plugin.getConfigManager().getPermadeathMinimumStage();
            final int victimStage = this.vampireManager.getVampireStage(victim);

            if (victimStage <= woodenStakeThreshold && killedWithStake) {
                victim.addScoreboardTag(PERMAKILL_PROCESSING_TAG);
                killer.sendMessage(Component.text("You have permanently killed the vampire " + victim.getName() + "!", NamedTextColor.DARK_RED));

                this.createVampireDeathEffects(victim.getLocation());
                this.plugin.logInfo("PERMA-KILL: Applied " + PERMAKILL_PROCESSING_TAG + " tag to " + victim.getName() + " (Stage " + victimStage + ", Threshold: " + woodenStakeThreshold + ")");

            } else {
                victim.addScoreboardTag(PROMOTION_BAN_PENDING_TAG);
                this.plugin.logInfo("PROMOTION BAN: Applied " + PROMOTION_BAN_PENDING_TAG + " tag to " + victim.getName() + " (Stage " + victimStage + ", Threshold: " + woodenStakeThreshold + ")");
            }
        }
    }

    /**
     * Drop any cure books that are inside the player's inventory.
     *
     * @param player the player dropping the books.
     */
    private void dropCureBooks(Player player) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();

        // Scan the player's inventory for any cure books
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack book = contents[slot];

            // Ignore items that can't be cure book
            if (book == null || book.getType() != Material.WRITTEN_BOOK) {
                continue;
            }

            final int cureBookNumber = this.plugin.getCureBookReadingListener().getAuthenticCureBookNumber(book);

            // If the book was a cure book, remove it from the player's inventory and drop it where they died
            if (cureBookNumber >= 1 && cureBookNumber <= 4) {
                inventory.setItem(slot, null);
                player.getWorld().dropItemNaturally(player.getLocation(), book);
            }
        }
    }

    /**
     * Drop any souls that are inside the player's inventory.
     *
     * @param player the player dropping their held souls.
     */
    private void dropHeldSouls(Player player) {
        PlayerInventory inventory = player.getInventory();
        ItemStack[] contents = inventory.getContents();

        // Scan the player's inventory for any soul type items
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack checkedItem = contents[slot];

            // Ignore items that can't be a soul
            if (checkedItem != null && ItemTypeChecking.isSoul(checkedItem.getType())) {
                // Remove it from the player's inventory and drop it where they died
                inventory.setItem(slot, null);
                player.getWorld().dropItemNaturally(player.getLocation(), checkedItem);
            }
        }
    }

    /**
     * Spawn a soul at the player's place of death that floats for a few seconds before dropping to the ground.
     *
     * @param player the player who died.
     */
    private void dropPlayerSoul(Player player) {
        // Animation settings
        final double RISE_HEIGHT_BLOCKS = 1.5, SMOOTHING = 0.5;
        final int DELAY_TICKS = 40, RISE_TICKS = 32, HOVER_TICKS = 80;

        // Determine the starting location of the soul
        final Location spawnLocation = player.getLocation().clone();

        // Create and name the soul
        final Material soulMaterial = this.vampireManager.isVampire(player) ? Material.HEART_OF_THE_SEA : Material.NETHER_STAR;
        ItemStack soul = new ItemStack(soulMaterial);
        ItemMeta meta = soul.getItemMeta();

        meta.setDisplayName(player.getName() + "'s soul");
        meta.getPersistentDataContainer().set(SOUL_KEY, PersistentDataType.BYTE, (byte) 1);
        soul.setItemMeta(meta);

        // Play an echo-y sound on the start of the process
        spawnLocation.getWorld().playSound(spawnLocation, Sound.BLOCK_BELL_RESONATE, 4F, ItemTypeChecking.isVampireSoul(soulMaterial) ? 0.4F : 0.7F);

        // Draw attention to the soul's creation point
        this.createPreSoulParticles(spawnLocation, soulMaterial, DELAY_TICKS);

        // Animate the soul's ascent
        new BukkitRunnable() {
            private int tick = 0;
            private Item droppedSoul;

            @Override
            public void run() {
                // Give the bell echo a moment to reach the audible stage before creating the soul
                if (droppedSoul == null) {
                    // Drop the soul at the dead player's feet
                    droppedSoul = player.getWorld().dropItem(spawnLocation, soul);

                    // Suspend the soul in the air
                    droppedSoul.setGravity(false);
                    droppedSoul.setVelocity(new Vector(0, 0, 0));
                    droppedSoul.setPickupDelay(Integer.MAX_VALUE);

                    return;
                }

                // Finish the ascent
                if (tick >= RISE_TICKS) {
                    cancel();

                    // Suspend the soul before releasing it
                    droppedSoul.setVelocity(new Vector(0, 0, 0));
                    hoverSoul(droppedSoul, soulMaterial, HOVER_TICKS);
                    droppedSoul.getWorld().playSound(droppedSoul.getLocation(), Sound.BLOCK_AMETHYST_BLOCK_CHIME, 2F, ItemTypeChecking.isVampireSoul(soulMaterial) ? 0.5F : 0.9F);

                    return;
                }

                tick++;

                // Calculate the desired height for the next tick
                final double progress = (double)tick / RISE_TICKS, easedProgress = (1 - SMOOTHING) * progress + SMOOTHING * ((1 - Math.cos(Math.PI * progress)) / 2);
                final double targetY = spawnLocation.getY() + RISE_HEIGHT_BLOCKS * easedProgress;

                // Calculate the velocity needed to reach that height
                final double velocityY = targetY - droppedSoul.getLocation().getY();

                // Move using Minecraft's native entity physics
                droppedSoul.setVelocity(new Vector(0, velocityY, 0));
            }
        }.runTaskTimer(plugin, DELAY_TICKS, 1L);
    }

    /**
     * Create a ring of matching dust particles to draw attention to where the soul spawns at.
     *
     * @param soulLocation the soul's spawn location.
     * @param soulMaterial the item of the soul.
     * @param delayTicks the ticks between the player's death and the soul's creation.
     */
    private void createPreSoulParticles(Location soulLocation, Material soulMaterial, int delayTicks) {
        final Location spawnLocation = soulLocation.clone();
        final World world = spawnLocation.getWorld();

        // Determine particle color based on soul type
        final Particle.DustOptions dust = new Particle.DustOptions(ItemTypeChecking.isVampireSoul(soulMaterial) ? Color.BLACK : Color.WHITE, 0.65f);

        // Particle animation settings
        final double radius = 0.4, rotationSpeed = 0.12;
        final int particleCount = 2;

        new BukkitRunnable() {
            private int tick = 0;

            @Override
            public void run() {
                // End the animation when the soul is dropped
                if (tick >= delayTicks) {
                    cancel();
                    return;
                }

                // Rotate particles around the soul's future spawn point
                for (int i = 0; i < particleCount; ++i) {
                    final double angle = tick * rotationSpeed + i * 2 * Math.PI / particleCount;
                    final Location particleLoc = spawnLocation.clone().add(Math.cos(angle) * radius, 0.05, Math.sin(angle) * radius);

                    world.spawnParticle(Particle.DUST, particleLoc, 1, 0, 0, 0, 0, dust);
                }

                tick++;
            }
        }.runTaskTimer(plugin, 1L, 1L);
    }

    /**
     * Suspends a soul in the air with a surrounding particle effect before dropping the item.
     *
     * @param soul the dropped soul item.
     * @param soulMaterial the soul's material.
     * @param hoverTicks the duration of the hovering phase.
     */
    private void hoverSoul(Item soul, Material soulMaterial, int hoverTicks) {
        if (!soul.isValid()) {
            return;
        }

        // Determine particle color based on soul type
        final Particle.DustOptions dust = new Particle.DustOptions(ItemTypeChecking.isVampireSoul(soulMaterial) ? Color.BLACK : Color.WHITE, 0.65f);

        // Particle animation settings
        final double radius = 0.4, rotationSpeed = 0.12;
        final int particleCount = 3;

        // Generate the particles around the soul
        new BukkitRunnable() {
            private int tick = 0;

            @Override
            public void run() {
                // Release the soul when the hover phase ends
                if (tick >= hoverTicks) {
                    soul.setGravity(true);
                    soul.setPickupDelay(0);

                    cancel();
                    return;
                }

                final Location center = soul.getLocation().clone().add(0, 0.15, 0);

                // Generate orbiting particles
                for (int i = 0; i < particleCount; i++) {
                    double angle = tick * rotationSpeed + (2 * Math.PI * i / particleCount);
                    final double x = radius * Math.cos(angle), z = radius * Math.sin(angle);

                    // Add a natural vertical oscillation
                    soul.getWorld().spawnParticle(Particle.DUST, center.clone().add(x, 0, z), 1, 0, 0.2 * Math.sin(angle * 2), 0, 0, dust);
                }

                tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }

    /**
     * Alert the server that a player has been permanently killed.
     *
     * @param victim the player who was killed.
     */
    public void broadcastPermaKill(Player victim) {
        // Default messages for players who have avoided being placed on a team
        String vampireMessage = "A player has met their final death.", humanMessage = "A player has been slain.";

        // Broadcast a death message depending on what team the slain player was on
        if (vampireManager.isHuman(victim)) {
            if (CUSTOM_DEATH_MESSAGES) {
                humanMessage = this.textConfig.getString("combat-death-announcement.human-death-to-humans", "Custom death message failed to load: human-death-to-humans");
                vampireMessage = this.textConfig.getString("combat-death-announcement.human-death-to-vampires", "Custom death message failed to load: human-death-to-vampires");
            } else {
                humanMessage = "§cA shiver runs down your spine, as a human soul is torn from this realm...";
                vampireMessage = "§2You sense the fading light of a soul, unnoticed until its disappearance... One of your prey has been slain.";
            }
        } else if (vampireManager.isVampire(victim)) {
            if (CUSTOM_DEATH_MESSAGES) {
                humanMessage = this.textConfig.getString("combat-death-announcement.vampire-death-to-humans", "Custom death message failed to load: vampire-death-to-humans");
                vampireMessage = this.textConfig.getString("combat-death-announcement.vampire-death-to-vampires", "Custom death message failed to load: vampire-death-to-vampires");
            } else {
                humanMessage = "§aYou feel the realm has been purged of an evil spirit... Someone has successfully killed a vampire. Permanently.";
                vampireMessage = "§4You feel a dark soul ripped from its human coil, somebody has slain a member of your monstrous family...";
            }
        }

        // Send the curated death message to all online players
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Don't send the message to the player who died
            if (!player.getUniqueId().equals(victim.getUniqueId())) {
                if (this.vampireManager.isVampire(player)) {
                    player.sendMessage(vampireMessage);
                } else {
                    player.sendMessage(humanMessage);
                }
            }
        }

        this.plugin.logInfo("PERMA-KILL: " + victim.getName() + " was permanently killed");
    }

    /**
     * Make the announcements and apply the conditions marking a human as having been permanently killed.<br/>
     * Doesn't actively kill the player due to a bug with stacking deaths when events are canceled.
     *
     * @param attacker the player who killed the human.
     * @param victim the human who died.
     * @param wasTurnAttempt {@code true} if the human died from a vampire attempting to turn them.
     */
    public void triggerHumanPermadeath(Player attacker, Player victim, boolean wasTurnAttempt) {
        // Exit early if there is no one to permakill
        if (victim == null) {
            return;
        }

        if (attacker != null) {
            attacker.sendMessage(Component.text("You watch the light of " + victim.getName() + "'s eyes fade, and extinguish. Lost forever.", NamedTextColor.DARK_RED));
        }

        if (wasTurnAttempt) {
            victim.sendMessage(Component.text("The world grows dim, blurry, you feel a darkness reach out, offering you one last chance to live, as a creature of the night... But you refuse... And slip under the veil of the afterlife.", NamedTextColor.GRAY));
        } else {
            victim.sendMessage(Component.text("The world grows dim, blurry... the light which drew you back so many times beckons once more, but it seems fainter now, out of reach... You lose your grip, and slip under the veil of the afterlife.", NamedTextColor.GRAY));
        }

        victim.addScoreboardTag(PERMADEATH_CHOSEN_TAG);
    }

    /**
     * Create the particle and sound effects around a vampire's final death.
     *
     * @param deathLocation the location where the vampire was staked.
     */
    public void createVampireDeathEffects(Location deathLocation) {
        if (deathLocation.getWorld() != null) {
            Location centerLoc = deathLocation.clone().add(0.0, 1.0, 0.0);
            deathLocation.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, centerLoc, 60, 1.5, 1.0, 1.5, 0.1);
            deathLocation.getWorld().spawnParticle(Particle.FLAME, centerLoc, 40, 1.2, 0.8, 1.2, 0.08);
            deathLocation.getWorld().spawnParticle(Particle.WHITE_ASH, centerLoc, 50, 1.0, 1.5, 1.0, 0.05);
            deathLocation.getWorld().spawnParticle(Particle.LARGE_SMOKE, centerLoc, 30, 1.8, 1.2, 1.8, 0.02);
            deathLocation.getWorld().playSound(deathLocation, Sound.ITEM_FIRECHARGE_USE, SoundCategory.PLAYERS, 1.5F, 0.8F);

            this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                deathLocation.getWorld().spawnParticle(Particle.WHITE_ASH, centerLoc, 30, 1.5, 2.0, 1.5, 0.03);
                deathLocation.getWorld().spawnParticle(Particle.SOUL_FIRE_FLAME, centerLoc, 20, 1.0, 0.5, 1.0, 0.02);
                deathLocation.getWorld().playSound(deathLocation, Sound.BLOCK_FIRE_EXTINGUISH, SoundCategory.PLAYERS, 1.0F, 1.2F);
            }, 20L);

            this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                deathLocation.getWorld().spawnParticle(Particle.LARGE_SMOKE, centerLoc, 15, 2.0, 1.8, 2.0, 0.01);
                deathLocation.getWorld().spawnParticle(Particle.WHITE_ASH, centerLoc, 10, 1.8, 2.5, 1.8, 0.02);
            }, 40L);
        }
    }
}
