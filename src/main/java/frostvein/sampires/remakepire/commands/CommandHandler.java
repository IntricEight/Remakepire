package frostvein.sampires.remakepire.commands;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import frostvein.sampires.remakepire.RemakepirePlugin;
import frostvein.sampires.remakepire.abilities.tome.TomeAbility;
import frostvein.sampires.remakepire.beacons.BeaconSite;
import frostvein.sampires.remakepire.beacons.BeaconSite.BeaconState;
import frostvein.sampires.remakepire.listeners.CureBookReadingListener;
import frostvein.sampires.remakepire.listeners.DeathHandler;
import frostvein.sampires.remakepire.managers.BeaconManager;
import frostvein.sampires.remakepire.managers.ConfigManager;
import frostvein.sampires.remakepire.managers.SessionManager;
import frostvein.sampires.remakepire.managers.TomeManager;
import frostvein.sampires.remakepire.managers.VampireManager;

public class CommandHandler implements CommandExecutor {
    private final RemakepirePlugin plugin;
    private final ConfigManager configManager;
    private final SessionManager sessionManager;
    private final VampireManager vampireManager;
    private final BeaconManager beaconManager;
    private final TomeManager tomeManager;

    /**
     * Create an instance of the plugin's custom commands' handler.
     *
     * @param plugin the host plugin object.
     */
    public CommandHandler(RemakepirePlugin plugin) {
        this.plugin = plugin;
        this.configManager = plugin.getConfigManager();
        this.sessionManager = plugin.getSessionManager();
        this.vampireManager = plugin.getVampireManager();
        this.beaconManager = plugin.getBeaconManager();
        this.tomeManager = plugin.getTomeManager();
    }

    /**
     * Handle the command execution of the custom plugin admin commands.
     *
     * @return {@code true} if the command didn't trigger a fatal error.
     */
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("vampiresmp.admin")) {
            // Prevent players who don't have permission to use admin commands from executing the following functions
            sender.sendMessage(Component.text("You don't have permission to use this command.", NamedTextColor.RED));
            return true;

        } else if (command.getName().equalsIgnoreCase("help")) {
            // Send a help message for the admin
            this.sendAdminHelp(sender);
            return true;

        } else if (command.getName().equalsIgnoreCase("init")) {
            // Begin the process of initializing a new game of Vampires
            return this.handleInitCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("session")) {
            // Change the session's current state
            return this.handleSessionCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("vampire")) {
            // Change a player's state in the vampire system
            return this.handleVampireCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("beacon")) {
            // View or modify beacon data
            return this.handleBeaconCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("vampirecooldowns")) {
            // Reset vampire ability cooldowns for designated parties
            return this.handleVampireCooldownCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("resettomecooldowns")) {
            // Reset tome ability cooldowns for designated parties
            return this.handleResetTomeCooldownCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("break_warning")) {
            // Cause two warning sounds to signal the end of a game session
            return this.handleBreakWarningCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("givetome")) {
            // Give a player a physical tome book
            return this.handleGiveTomeCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("select_tomes")) {
            // Give a player access to tome abilities or cure book readings without requiring its book
            return this.handleSelectTomesCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("give_cure_book")) {
            // Give a player a physical cure book
            return this.handleGiveCureBookCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("stash_cure_book")) {
            // Remotely hide a cure book within a tome chest
            return this.handleStashCureBookCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("distributetomes")) {
            // Distribute the tome ability, enchantment, and cure books throughout the tome chests
            return this.handleDistributeTomesCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("clearbloodmoonbuffs")) {
            // Clear the buffs from being under a blood moon from a player
            return this.handleClearBloodMoonBuffsCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("fixattributes")) {
            // Restore the player's attributes to the expected state
            return this.handleFixAttributesCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("removeendermen")) {
            // Control the active removal of endermen spawning
            return this.handleRemoveEndermenCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("removecreepers")) {
            // Control the active removal of creeper spawning
            return this.handleRemoveCreeperCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("setupplayer")) {
            // Give the player the starting equipment for a new game
            return this.handleSetupPlayerCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("spawnanimals")) {
            // Spawn passive animals in available locations around the map
            return this.handleSpawnAnimalsCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("addtomechest")) {
            // Add a new tome chest at the player's current location
            return this.handleAddTomeChestCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("removetomechest")) {
            // Remove a tome chest near the player's current location
            return this.handleRemoveTomeChestCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("listtomechests")) {
            // Send the player a list of the tome chest locations
            return this.handleListTomeChestsCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("resetplayer")) {
            // Clear a player's stats, tags, and (optionally) inventory
            return this.handleResetPlayerCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("playercount")) {
            // Get the number of players on each team
            return this.handlePlayerCountCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("make_incurable")) {
            // Make a player impossible to cure (Remove the tag CannotCure to reverse this process)
            return this.makePlayerIncurable(sender, args);

        } else if (command.getName().equalsIgnoreCase("config")) {
            // Allow admins to change some elements within the configuration file without needing to restart the server
            return this.handleConfigCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("set_vampire_spawn")) {
            // Set the respawn location for vampires after they temporarily die
            return this.handleSetVampireSpawnCommand(sender, args);

        } else if (command.getName().equalsIgnoreCase("cure-all-vampires")) {
            // Cure every vampire in the game that meets a stage, and possibly a distance, requirement
            return this.handleCureAllVampires(sender, args);
        }

        return false;
    }

    /**
     * Print to the sender a list of available admin commands they can run using the pow admin command.
     *
     * @param sender the admin sending the command.
     */
    public void sendAdminHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(Component.text("=== VampireSMP Admin Commands ===", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));

        sendCommandInstruction(sender, "/pow admin init", "Initialize a new game (full reset)");
        sendCommandInstruction(sender, "/pow admin session <start | pause | end | prime | resume | building>", "Manage session state");
        sendCommandInstruction(sender, "/pow admin vampire <player> <human | 1 | 2 | 3 | turn>", "Manage vampire status");
        sendCommandInstruction(sender, "/pow admin beacon <subcommand>", "Manage beacon sites (use tab for options)");
        sendCommandInstruction(sender, "/pow admin config <configuration>", "Configure values in the configuration file live and in-game");
        sendCommandInstruction(sender, "/pow admin vampirecooldowns <reset | clear> [player]", "Reset vampire ability cooldowns");
        sendCommandInstruction(sender, "/pow admin resettomecooldowns [player]", "Reset tome ability cooldowns");
        sendCommandInstruction(sender, "/pow admin break_warning", "Play break warning sounds");
        sendCommandInstruction(sender, "/pow admin givetome <player> <ability> [amount]", "Give tome to player");
        sendCommandInstruction(sender, "/pow admin select_tomes <player>", "Open GUI to grant tome abilities");
        sendCommandInstruction(sender, "/pow admin give_cure_book <player> <1 | 2 | 3 | 4>", "Give cure book item to player");
        sendCommandInstruction(sender, "/pow admin stash_cure_book <1 | 2 | 3 | 4> [x y z]", "Spawn a cure book inside a tome chest. Don't provide coordinates to randomize book spawn location.");
        sendCommandInstruction(sender, "/pow admin distributetomes", "Manually trigger tome distribution");
        sendCommandInstruction(sender, "/pow admin clearbloodmoonbuffs <all | player>", "Clear blood moon buffs");
        sendCommandInstruction(sender, "/pow admin fixattributes <all | player>", "Fix stuck attribute modifiers (health/speed)");
        sendCommandInstruction(sender, "/pow admin make_incurable [player]", "Makes the player incapable of being cured.");
        sendCommandInstruction(sender, "/pow admin removeendermen <all | toggle | status>", "Manage enderman removal");
        sendCommandInstruction(sender, "/pow admin removecreepers <all | toggle | status>", "Manage creeper removal");
        sendCommandInstruction(sender, "/pow admin setupplayer <player>", "Give starter items to player");
        sendCommandInstruction(sender, "/pow admin resetplayer <player>", "Fully reset player to fresh state");
        sendCommandInstruction(sender, "/pow admin playercount <all | human | vampire | canCure | canForceCure> [spoiler]", "Retrieve the number of players who meet certain criteria. If [spoiler] is true, the player names will be listed as well.");
        sendCommandInstruction(sender, "/pow admin spawnanimals", "Manually trigger passive mob spawning");
        sendCommandInstruction(sender, "/pow admin addtomechest", "Add current location as tome chest spawn");
        sendCommandInstruction(sender, "/pow admin removetomechest", "Remove nearest tome chest within 10 blocks");
        sendCommandInstruction(sender, "/pow admin listtomechests", "List all tome chest locations");
        sendCommandInstruction(sender, "/pow admin set_vampire_spawn [x y z]", "Set vampire respawn location");
    }

    /**
     * Reset a player's stats and tags to a default human state.<br/>
     * Optionally, clear the player's inventory during the reset.
     *
     * @return {@code true}
     */
    private boolean handleResetPlayerCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /pow admin resetplayer <player> [true | false]", NamedTextColor.RED));
            sender.sendMessage(Component.text("  true/false = clear inventory", NamedTextColor.GRAY));

            return true;
        }

        // Determine if players should have their inventories reset
        final boolean clearInventory = args.length >= 2 && args[1].equalsIgnoreCase("true");

        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.resetPlayer(player, clearInventory);
                playercount++;
            }

            sender.sendMessage(Component.text("Reset ", NamedTextColor.GREEN)
                    .append(Component.text(playercount, NamedTextColor.YELLOW))
                    .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " to to a fresh state.", NamedTextColor.GREEN))
            );

            this.plugin.logInfo("Admin " + sender.getName() + " reset " + playercount + " players to fresh state.");

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player not found: " + args[0], NamedTextColor.RED));
                return true;
            }

            // Reset the player's game state
            this.resetPlayer(target, clearInventory);

            sender.sendMessage(Component.text("Player " + target.getName() + " has been reset to a fresh state.", NamedTextColor.GREEN));

            // Clear the player's inventory
            if (clearInventory) {
                sender.sendMessage(Component.text("Cleared " + target.getName() + "'s inventory and ender chest.", NamedTextColor.GRAY));
            }

            this.plugin.logInfo("Admin " + sender.getName() + " reset player " + target.getName() + " to fresh state");
        }

        return true;
    }

    /**
     * Reset the player's game statistics.
     *
     * @param player the player being reset.
     * @param clearInventory {@code true} if the player's inventory should be wiped;
     */
    private void resetPlayer(Player player, boolean clearInventory) {
        if (player.getGameMode() == GameMode.SPECTATOR) {
            player.setGameMode(GameMode.SURVIVAL);
        }

        this.vampireManager.setPlayerAsHuman(player);

        // Clear the player of all tags before assigning them the human tag
        for (String tag : new HashSet<>(player.getScoreboardTags())) {
            player.removeScoreboardTag(tag);
        }

        player.addScoreboardTag(VampireManager.HUMAN_TAG);

        // Reset the new human's death counter
        try {
            Scoreboard mainScoreboard = Bukkit.getScoreboardManager().getMainScoreboard();
            Objective deathObjective = mainScoreboard.getObjective("vsmp_death");

            if (deathObjective != null) {
                deathObjective.getScore(player.getName()).setScore(0);
            }
        } catch (Exception e) {
            this.plugin.getLogger().warning("Failed to reset death count for " + player.getName() + ": " + e.getMessage());
            e.printStackTrace();
        }

        if (tomeManager != null) {
            tomeManager.removeAllAbilities(player);
        }

        if (this.plugin.getThirstManager() != null) {
            player.removeScoreboardTag("ThirstImmunity");
        }

        if (this.plugin.getSireManager() != null) {
            this.plugin.getSireManager().removeSire(player.getName());
        }

        if (this.plugin.getVampireAbilityManager() != null) {
            this.plugin.getVampireAbilityManager().clearAllCooldowns(player);
        }

        // Reset the player's stats
        player.getActivePotionEffects().forEach((effect) -> player.removePotionEffect(effect.getType()));
        AttributeInstance healthAttribute = player.getAttribute(Attribute.MAX_HEALTH);
        healthAttribute.getModifiers().forEach(healthAttribute::removeModifier);
        healthAttribute.setBaseValue(20.0);
        player.setHealth(healthAttribute.getValue());
        player.setFoodLevel(20);
        player.setSaturation(5.0F);
        player.setExp(0.0F);
        player.setLevel(0);

        if (this.plugin.getBeaconMajorityManager() != null) {
            this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
        }

        player.setInvulnerable(false);

        // Clear the player's inventory
        if (clearInventory) {
            player.getInventory().clear();
            player.getEnderChest().clear();
        }

        player.sendMessage(Component.text("You have been reset to a fresh state by an administrator.", NamedTextColor.GREEN));
        player.sendMessage(Component.text("All vampire status, abilities, cooldowns, and death count have been cleared." + (clearInventory ? " Your inventory has also been cleared." : ""), NamedTextColor.GRAY));
    }

    /**
     * Let the admin know the number of humans, vampires, or total living players in the game at the moment.
     *
     * @param sender the admin sending the command.
     * @param args the arguments attached to the command.
     * @return {@code true}
     */
    private boolean handlePlayerCountCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin playercount <all | human | vampire | canCure | canForceCure> <spoiler>", NamedTextColor.RED));
            CommandHandler.sendCommandCorrection(sender, "  all", "See the number of alive players.");
            CommandHandler.sendCommandCorrection(sender, "  human", "See the number of alive human players.");
            CommandHandler.sendCommandCorrection(sender, "  vampire", "See the number of \"alive\" vampire players.");
            CommandHandler.sendCommandCorrection(sender, "  canCure", "See the number of alive players who can cure themselves.");
            CommandHandler.sendCommandCorrection(sender, "  canForceCure", "See the number of alive players who can cure others.");
            CommandHandler.sendCommandCorrection(sender, "  spoiler", "Learn the names of the players counted.");

            return true;
        }

        String consoleReport;
        List<Player> players = new ArrayList<>();
        int playerCount;

        switch (args[0].toLowerCase()) {
            case "all":
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    // Make sure the player is active in the game
                    if (onlinePlayer.getGameMode() != GameMode.SPECTATOR && (!onlinePlayer.getScoreboardTags().contains(DeathHandler.PERMAKILLED_TAG) || onlinePlayer.isDead())
                    ) {
                        players.add(onlinePlayer);
                    }
                }

                playerCount = players.size();
                sender.sendMessage(Component.text("There " + (playerCount == 1 ? "is" : "are") + " currently ", NamedTextColor.WHITE)
                        .append(Component.text(playerCount, NamedTextColor.GRAY))
                        .append(Component.text(" player" + (playerCount == 1 ? "" : "s") + " in the session.", NamedTextColor.WHITE))
                );

                consoleReport = "Admin " + sender.getName() + " checked the game player count";
                break;

            case "human":
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    // Make sure the player is active in the game
                    if ((onlinePlayer.getGameMode() == GameMode.SURVIVAL || onlinePlayer.getGameMode() == GameMode.ADVENTURE)
                            && (!onlinePlayer.getScoreboardTags().contains(DeathHandler.PERMAKILLED_TAG) || onlinePlayer.isDead())
                            && vampireManager.isHuman(onlinePlayer)
                    ) {
                        players.add(onlinePlayer);
                    }
                }

                playerCount = players.size();
                sender.sendMessage(Component.text("There " + (playerCount == 1 ? "is" : "are") + " currently ", NamedTextColor.WHITE)
                        .append(Component.text(playerCount, NamedTextColor.GOLD))
                        .append(Component.text(" human" + (playerCount == 1 ? "" : "s") + " in the session.", NamedTextColor.WHITE))
                );

                consoleReport = "Admin " + sender.getName() + " checked the human player count";
                break;

            case "vampire":
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    // Make sure the player is active in the game
                    if ((onlinePlayer.getGameMode() == GameMode.SURVIVAL || onlinePlayer.getGameMode() == GameMode.ADVENTURE)
                            && (!onlinePlayer.getScoreboardTags().contains(DeathHandler.PERMAKILLED_TAG) || onlinePlayer.isDead())
                            && vampireManager.isVampire(onlinePlayer)
                    ) {
                        players.add(onlinePlayer);
                    }
                }

                playerCount = players.size();
                sender.sendMessage(Component.text("There " + (playerCount == 1 ? "is" : "are") + " currently ", NamedTextColor.WHITE)
                        .append(Component.text(playerCount, NamedTextColor.RED))
                        .append(Component.text(" vampire" + (playerCount == 1 ? "" : "s") + " in the session.", NamedTextColor.WHITE))
                );

                consoleReport = "Admin " + sender.getName() + " checked the vampire player count";
                break;

            case "cancure":
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    // Make sure the player is active in the game
                    if ((onlinePlayer.getGameMode() == GameMode.SURVIVAL || onlinePlayer.getGameMode() == GameMode.ADVENTURE)
                            && (!onlinePlayer.getScoreboardTags().contains(DeathHandler.PERMAKILLED_TAG) || onlinePlayer.isDead())
                            && CureBookReadingListener.hasReadAllCureBooks(onlinePlayer)
                    ) {
                        players.add(onlinePlayer);
                    }
                }

                playerCount = players.size();
                sender.sendMessage(Component.text("There " + (playerCount == 1 ? "is" : "are") + " currently ", NamedTextColor.WHITE)
                        .append(Component.text(playerCount, NamedTextColor.AQUA))
                        .append(Component.text(" player" + (playerCount == 1 ? "" : "s") + " who can cure themselves in the session.", NamedTextColor.WHITE))
                );

                consoleReport = "Admin " + sender.getName() + " checked the count of players who can cure";
                break;

            case "canforcecure":
                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    // Make sure the player is active in the game
                    if ((onlinePlayer.getGameMode() == GameMode.SURVIVAL || onlinePlayer.getGameMode() == GameMode.ADVENTURE)
                            && (!onlinePlayer.getScoreboardTags().contains(DeathHandler.PERMAKILLED_TAG) || onlinePlayer.isDead())
                            && CureBookReadingListener.hasReadAllCureBooks(onlinePlayer) && CureBookReadingListener.hasReadFourthBook(onlinePlayer)
                    ) {
                        players.add(onlinePlayer);
                    }
                }

                playerCount = players.size();
                sender.sendMessage(Component.text("There " + (playerCount == 1 ? "is" : "are") + " currently ", NamedTextColor.WHITE)
                        .append(Component.text(playerCount, NamedTextColor.DARK_AQUA))
                        .append(Component.text(" player" + (playerCount == 1 ? "" : "s") + " who can cure others in the session.", NamedTextColor.WHITE))
                );

                consoleReport = "Admin " + sender.getName() + " checked the count of players who can force cure";
                break;

            default:
                sender.sendMessage(Component.text("Invalid action. Use 'all', 'human', or 'vampire'.", NamedTextColor.RED));
                return true;
        }

        // Display the names of the players who meet the conditions searched for
        if (args.length >= 2 && !players.isEmpty()) {
            final boolean spoiler = Boolean.parseBoolean(args[1]);

            if (spoiler) {
                StringBuilder playerNames = new StringBuilder();

                for (Player onlinePlayer : players) {
                    playerNames.append(onlinePlayer.getName()).append("  ");
                }

                sender.sendMessage(Component.text(playerNames.toString(), NamedTextColor.WHITE));

                consoleReport += " using the SPOILER view.";
            }
        }

        this.plugin.logInfo(consoleReport);
        return true;
    }

    /**
     * Execute commands sent using the config admin options.
     *
     * @param sender the admin sending the command.
     * @param args the arguments attached to the command.
     * @return {@code true}
     */
    private boolean handleConfigCommand(CommandSender sender, String[] args) {
        /* Configuration Commands design
        * If only 1 argument is passed:
        * * Retrieve the current config value and give it to the sender.
        *
        * If 2 or more arguments are passed:
        * * Execute a change command, updating the value inside the config.yml file.
        */

        // Store and template the update message to send to the player
        Component senderMessage = null;

        if (args.length == 0) {
            // If the command was sent by a player, open up the configuration control GUI
            if (sender instanceof Player admin) {
                this.plugin.getConfigGuiManager().openConfigGUI(admin);
            }

        } else if (args.length == 1) {
            switch (args[0].toLowerCase()) {
                case "help":
                    this.sendConfigHelp(sender);
                    break;

                case "alert_on_quit":
                    senderMessage = this.configValueMessage("alert-on-player-leave", this.configManager.shouldAlertOnPlayerQuit());
                    break;

                case "holy_water_cap":
                    senderMessage = this.configValueMessage("holy-water-session-capped", this.configManager.isHolyWaterSessionCapped());
                    break;

                case "tome_cap":
                    senderMessage = this.configValueMessage("tome-absorption-capping", this.configManager.isTomeAbsorptionCapped());
                    break;

                case "vampire_level_cap":
                    senderMessage = this.configValueMessage("vampire-level-capping", this.configManager.isVampireLevelingCapped());
                    break;

                case "new_vampire_tracking":
                    senderMessage = this.configValueMessage("new_vampire_tracking", this.configManager.canTrackNewVampires());
                    break;

                case "sun_through_glass":
                    senderMessage = this.configValueMessage("new_vampire_tracking", this.configManager.doesSunAffectThroughGlass());
                    break;

                case "allow_vampire_mounts":
                    senderMessage = this.configValueMessage("allow_vampire_mounts", this.configManager.canVampiresRideLivingMounts());
                    break;

                case "restrict_known_vampires":
                    senderMessage = this.configValueMessage("restrict_known_vampires", this.configManager.areKnownVampiresRestricted());
                    break;

                case "vampire_health_check":
                    senderMessage = this.configValueMessage("vampire_health_check_ticks", this.configManager.getVampireHealthCheckTicks() + " (" + (this.configManager.getVampireHealthCheckTicks() / 20) + " seconds)");
                    break;

                case "damage_suppression":
                    senderMessage = Component.text("Current damage suppression: ", NamedTextColor.WHITE)
                            .append(Component.text(this.configManager.getDamageSuppression() + "%", NamedTextColor.GOLD));
                    break;

                case "cure_requires_dead_sire":
                    senderMessage = this.configValueMessage("sire-death-requirement", this.configManager.doCuresRequireSireDeath());
                    break;

                case "cure_requires_daylight":
                    senderMessage = this.configValueMessage("daylight-requirement", this.configManager.doCuresRequireDaytime());
                    break;

                case "cure_book_spawning":
                    senderMessage = this.configValueMessage("cure_books_enabled", this.sessionManager.isCureBooksEnabled());
                    break;

                case "enable_npc_mobs":
                    senderMessage = this.configValueMessage("enable-npc-mobs", this.configManager.areNpcMobsEnabled());
                    break;

                case "breeding_out_of_session":
                    senderMessage = this.configValueMessage("allow-breeding-out-of-session", this.configManager.canBreedAnimalsOutOfSession());
                    break;

                case "stake_permadeath_stage":
                    senderMessage = this.configValueMessage("permadeath-minimum-stage", this.configManager.getPermadeathMinimumStage());
                    break;

                case "human_life_limit":
                    senderMessage = this.configValueMessage("enforce-life-limit", this.configManager.isLifeLimitEnforced());
                    break;

                case "death_causes_max_heart_loss":
                    senderMessage = this.configValueMessage("death-causes-heart-loss", this.configManager.doHumansLoseHearts());
                    break;

                case "one_human_left":
                    senderMessage = this.configValueMessage("one_human_left", this.sessionManager.isOneHumanLeftActive());
                    break;

                case "border_active":
                    senderMessage = this.configValueMessage("border_active", this.sessionManager.isBorderActive());
                    break;

                default:
                    senderMessage = Component.text("Invalid configuration. Use \"/pow admin config help\" for a list of config command options.", NamedTextColor.RED);
            }
        } else {
            switch (args[0].toLowerCase()) {
                case "alert_on_quit":
                    configManager.setAlertOnPlayerQuit(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("alert-on-player-leave", Boolean.parseBoolean(args[1]));
                    break;

                case "holy_water_cap":
                    configManager.setHolyWaterCapping(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("holy-water-session-capped", Boolean.parseBoolean(args[1]));
                    break;

                case "tome_cap":
                    configManager.setTomeAbsorptionCapping(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("tome-absorption-capping", Boolean.parseBoolean(args[1]));

                    // Clear the list of tome absorption if the cap is being disabled
                    if (!Boolean.parseBoolean(args[1])) {
                        tomeManager.clearAllTomeUsage();
                    }

                    break;

                case "vampire_level_cap":
                    configManager.setVampireLevelCapping(Boolean.parseBoolean(args[1]));

                    // Clear existing promotion and stage bans if capping is being disabled
                    if (!Boolean.parseBoolean(args[1])) {
                        vampireManager.clearAllPromotionBans();
                        vampireManager.clearAllStageCaps();
                    }

                    senderMessage = this.configUpdateMessage("vampire-level-capping", Boolean.parseBoolean(args[1]));
                    break;

                case "new_vampire_tracking":
                    configManager.setTrackingNewVampires(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("new-vampire-tracking", Boolean.parseBoolean(args[1]));
                    break;

                case "sun_through_glass":
                    configManager.setSunAffectThroughGlass(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("sun-affects-through-glass", Boolean.parseBoolean(args[1]));
                    break;

                case "allow_vampire_mounts":
                    configManager.setVampiresRideLivingMounts(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("allow-vampire-mounts", Boolean.parseBoolean(args[1]));
                    break;

                case "restrict_known_vampires":
                    configManager.setKnownVampireRestriction(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("restrict-known-vampires", Boolean.parseBoolean(args[1]));
                    break;

                case "vampire_health_check":
                    try {
                        if (Integer.parseInt(args[1]) < 1) {
                            senderMessage = Component.text("Interval must be at least 1 tick.", NamedTextColor.RED);
                        } else {
                            this.configManager.setVampireHealthCheckTicks(Integer.parseInt(args[1]));
                            senderMessage = this.configUpdateMessage("vampire_health_check_ticks", Integer.parseInt(args[1]) + " ticks (" + Integer.parseInt(args[1]) / 20.0 + " seconds)");
                        }
                    } catch (NumberFormatException e) {
                        senderMessage = Component.text("Invalid number: " + args[1], NamedTextColor.RED);
                    }

                    break;

                case "damage_suppression":
                    if (Integer.parseInt(args[1]) >= 0 && Integer.parseInt(args[1]) <= 100) {
                        configManager.setDamageSuppression(Integer.parseInt(args[1]));
                        senderMessage = this.configUpdateMessage("damage_suppression", Integer.parseInt(args[1]) + "%");
                        this.plugin.logInfo("Admin " + sender.getName() + " set damage suppression to " + Integer.parseInt(args[1]) + "%");

                    } else {
                        senderMessage = Component.text("Percentage must be between 0 and 100.", NamedTextColor.RED);
                    }

                    break;

                case "cure_requires_dead_sire":
                    configManager.setCureRequiresSireDeath(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("sire-death-requirement", Boolean.parseBoolean(args[1]));
                    break;

                case "cure_requires_daylight":
                    configManager.setCureRequiresDaytime(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("daylight-requirement", Boolean.parseBoolean(args[1]));
                    break;

                case "cure_book_spawning":
                    sessionManager.setCureBooksEnabled(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("cure_books_enabled", Boolean.parseBoolean(args[1]));
                    break;

                case "enable_npc_mobs":
                    sessionManager.setNpcSpawningGamerules(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("enable-npc-mobs", Boolean.parseBoolean(args[1]));
                    break;

                case "breeding_out_of_session":
                    configManager.setBreedAnimalsOutOfSession(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("allow-breeding-out-of-session", Boolean.parseBoolean(args[1]));
                    break;

                case "stake_permadeath_stage":
                    if (Integer.parseInt(args[1]) >= VampireManager.MIN_STAGE && Integer.parseInt(args[1]) <= VampireManager.MAX_STAGE) {
                        configManager.setStakePermadeathMinimumStage(Integer.parseInt(args[1]));
                        senderMessage = this.configUpdateMessage("permadeath-minimum-stage", Integer.parseInt(args[1]));
                    } else {
                        senderMessage = Component.text("Invalid stage! Use 1, 2, or 3", NamedTextColor.RED);
                    }

                    break;

                case "human_life_limit":
                    configManager.setLifeLimitEnforced(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("enforce-life-limit", Boolean.parseBoolean(args[1]));
                    break;

                case "death_causes_max_heart_loss":
                    configManager.setHumansLoseHearts(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("death-causes-heart-loss", Boolean.parseBoolean(args[1]));
                    break;

                case "one_human_left":
                    this.sessionManager.setOneHumanLeftActive(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("one_human_left", Boolean.parseBoolean(args[1]))
                            .append(Component.newline())
                            .append(Component.text(Boolean.parseBoolean(args[1])
                                            ? "One Human Left mode ACTIVATED: Humans no longer have beacon cooldowns"
                                            : "One Human Left mode DEACTIVATED: Normal beacon cooldowns restored for all players",
                                    Boolean.parseBoolean(args[1])
                                            ? NamedTextColor.GREEN
                                            : NamedTextColor.RED
                            ));
                    break;

                case "border_active":
                    this.sessionManager.setBorderActive(Boolean.parseBoolean(args[1]));
                    senderMessage = this.configUpdateMessage("border_active", Boolean.parseBoolean(args[1]));
                    break;

                default:
                    senderMessage = Component.text("Invalid configuration. Use \"/pow admin config help\" for a list of config command options.", NamedTextColor.RED);
            }

            // Update the config GUI screen with the updated config value for the item that was changed.
            this.plugin.getConfigGuiManager().refreshConfigGuiItem(args[0].toLowerCase());
        }

        if (senderMessage != null) {
            sender.sendMessage(senderMessage);
        }

        return true;
    }

    /**
     * Create a message about the config variable's current setting for the admin.
     *
     * @param configName the name of the configuration variable within the config file.
     * @param configValue the current setting of the configuration variable.
     * @return A {@code Component} in the format of "[GOLD]<configName>[WHITE] is currently: <configValue>".
     */
    private Component configValueMessage(String configName, Object configValue) {
        return Component.text(configName, NamedTextColor.GOLD)
                .append(Component.text(" is currently: " + configValue, NamedTextColor.WHITE));
    }

    /**
     * Create a message about the config variable's new setting for the admin.
     *
     * @param configName the name of the configuration variable within the config file.
     * @param configValue the current setting of the configuration variable.
     * @return A {@code Component} in the format of "[WHITE]Config for [GOLD]<configName>[WHITE] set to <configValue>".
     */
    private Component configUpdateMessage(String configName, Object configValue) {
        return Component.text("Config for ", NamedTextColor.WHITE)
                .append(Component.text(configName, NamedTextColor.GOLD))
                .append(Component.text(" set to: " + configValue, NamedTextColor.WHITE));
    }

    /**
     * Relay the usage information of the config commands to the sender.
     *
     * @param sender the player sending the command.
     */
    private void sendConfigHelp(CommandSender sender) {
        sender.sendMessage(Component.text("Usage: /pow admin config <configuration> <new setting>", NamedTextColor.GREEN));
        sender.sendMessage(Component.text("Use ", NamedTextColor.WHITE)
                .append(Component.text("/pow admin config", NamedTextColor.YELLOW))
                .append(Component.text(" to use the Configuration GUI", NamedTextColor.WHITE))
        );

        sendCommandInstruction(sender, "  alert_on_quit [true | false]", "Alert admins when a player leaves");
        sendCommandInstruction(sender, "  holy_water_cap [true | false]", "Limit holy water creation");
        sendCommandInstruction(sender, "  tome_cap [true | false]", "Limit new tome abilities absorbed");
        sendCommandInstruction(sender, "  vampire_level_cap [true | false]", "Prevent vampires from returning to lost levels");
        sendCommandInstruction(sender, "  new_vampire_tracking [true | false]", "Allow vampires to track down newly created vampires");
        sendCommandInstruction(sender, "  allow_vampire_mounts [true | false]", "Allow vampires to ride living mounts");
        sendCommandInstruction(sender, "  vampire_health_check [ticks]", "Configure vampire health check interval");
        sendCommandInstruction(sender, "  damage_suppression [percentage]", "Configure damage suppression");
        sendCommandInstruction(sender, "  cure_requires_dead_sire [true | false]", "Require a sire's permadeath before their spawn can be cured");
        sendCommandInstruction(sender, "  cure_requires_daylight [true | false]", "Require it to be day time for vampires to be cured");
        sendCommandInstruction(sender, "  cure_book_spawning [true | false]", "Allow cure books to spawn within tome chests");
        sendCommandInstruction(sender, "  enable_npc_mobs [true | false]", "Allow NPC mobs to naturally spawn");
        sendCommandInstruction(sender, "  breeding_out_of_session [true | false]", "Allow animals to be bred and hatched outside of active session");
        sendCommandInstruction(sender, "  stake_permadeath_stage [1 | 2 | 3]", "Set stage that vampires can permadie on");
        sendCommandInstruction(sender, "  human_life_limit [true | false]", "Humans always die on their sixth death");
        sendCommandInstruction(sender, "  death_causes_max_heart_loss [true | false]", "Humans lose a maximum heart each time they die");
        sendCommandInstruction(sender, "  one_human_left [true | false]", "Activate One Human Left mode (no beacon cooldowns)");
        sendCommandInstruction(sender, "  border_active [true | false]", "Activate or deactivate the game boundary for trapped players");
    }

    /**
     * Set a new default respawn location for the vampires.<br/>
     * Using a bed will override this respawn location.
     *
     * @return {@code true}
     */
    private boolean handleSetVampireSpawnCommand(CommandSender sender, String[] args) {
        double x, y, z;

        if (args.length >= 3) {
            try {
                x = Double.parseDouble(args[0]);
                y = Double.parseDouble(args[1]);
                z = Double.parseDouble(args[2]);

            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid coordinates. Usage: /pow admin set_vampire_spawn <x> <y> <z>", NamedTextColor.RED));
                return true;
            }
        } else {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(Component.text("Console must provide coordinates: /pow admin set_vampire_spawn <x> <y> <z>", NamedTextColor.RED));
                return true;
            }

            Location loc = player.getLocation();
            x = loc.getX();
            y = loc.getY();
            z = loc.getZ();
        }

        String locationStr = (int)x + "," + (int)y + "," + (int)z;
        configManager.setVampireRespawnLocation(locationStr);
        this.plugin.reloadVampireRespawnLocation();

        sender.sendMessage(Component.text("Vampire spawn location set to: ", NamedTextColor.GREEN)
                .append(Component.text(locationStr, NamedTextColor.YELLOW)));
        this.plugin.logInfo("Admin " + sender.getName() + " set vampire spawn to " + locationStr);

        return true;
    }

    /**
     * Begin or cancel the process of initializing a new Vampires game.
     *
     * @return {@code true}
     */
    private boolean handleInitCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player admin)) {
            sender.sendMessage(Component.text("Only players can use this command.", NamedTextColor.RED));

        } else if (args.length > 0 && args[0].equalsIgnoreCase("cancel")) {
            this.plugin.getInitGameManager().cancelInitialization(admin);

        } else {
            this.plugin.getInitGameManager().startInitialization(admin);
        }

        return true;
    }

    /**
     * Reset the cooldowns on vampire abilities for either a chosen player or all online players.
     *
     * @return {@code true}
     */
    private boolean handleVampireCooldownCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin vampirecooldowns <reset | clear> [player]", NamedTextColor.RED));
            CommandHandler.sendCommandCorrection(sender, "  reset", "Reset all cooldowns for all online players");
            CommandHandler.sendCommandCorrection(sender, "  reset <player>", "Reset cooldowns for a specific player");
            CommandHandler.sendCommandCorrection(sender, "  clear", "Same as reset");

            return true;
        }

        final String action = args[0].toLowerCase();
        if (!action.equals("reset") && !action.equals("clear")) {
            sender.sendMessage(Component.text("Invalid action. Use 'reset' or 'clear'.", NamedTextColor.RED));

        } else if (args.length >= 2) {
            Player target = Bukkit.getPlayerExact(args[1]);

            if (target == null) {
                sender.sendMessage(Component.text("Player '" + args[1] + "' not found.", NamedTextColor.RED));

            } else {
                this.resetPlayerCooldowns(target);

                sender.sendMessage(Component.text("Reset all cooldowns for player: ", NamedTextColor.GREEN)
                        .append(Component.text(target.getName(), NamedTextColor.YELLOW)));
                target.sendMessage(Component.text("Your vampire ability cooldowns have been reset by an administrator.", NamedTextColor.GREEN));
            }
        } else {
            int playersAffected = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.resetPlayerCooldowns(player);
                player.sendMessage(Component.text("Your vampire ability cooldowns have been reset by an administrator.", NamedTextColor.GREEN));
                ++playersAffected;
            }

            sender.sendMessage(Component.text("Reset all vampire ability cooldowns for ", NamedTextColor.GREEN)
                    .append(Component.text(playersAffected, NamedTextColor.YELLOW))
                    .append(Component.text(" online player" + (playersAffected == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );
            this.plugin.logInfo("Admin " + sender.getName() + " reset cooldowns for " + playersAffected + " players");
        }

        return true;
    }

    /**
     * Reset all vampire ability cooldowns for the player.
     *
     * @param player the player whose cooldowns are being reset.
     */
    private void resetPlayerCooldowns(Player player) {
        this.plugin.getVampireAbilityManager().clearAllCooldowns(player);
        this.plugin.getVampireAbilityManager().clearGlobalCooldowns();
    }

    /**
     * Reset the cooldowns on tome abilities for either a chosen player or all online players.
     *
     * @return {@code true}
     */
    private boolean handleResetTomeCooldownCommand(CommandSender sender, String[] args) {
        int humansAffected = 0;

        // Handle the cooldown command for individual players
        if (args.length == 0) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (vampireManager.isHuman(player)) {
                    TomeAbility.clearAllCooldowns(player);

                    player.removeScoreboardTag(SessionManager.BLESSING_USED_SESSION);
                    player.removeScoreboardTag(SessionManager.STOPTHEBLEEDING_USED_SESSION);

                    player.sendMessage(Component.text("Your tome ability cooldowns have been reset by an administrator.", NamedTextColor.GREEN));
                    ++humansAffected;
                }
            }
        } else {
            // Handle the cooldown command for a single player
            Player target = Bukkit.getPlayerExact(args[0]);

            if (target != null && vampireManager.isHuman(target)) {
                TomeAbility.clearAllCooldowns(target);

                target.removeScoreboardTag(SessionManager.BLESSING_USED_SESSION);
                target.removeScoreboardTag(SessionManager.STOPTHEBLEEDING_USED_SESSION);

                target.sendMessage(Component.text("Your tome ability cooldowns have been reset by an administrator.", NamedTextColor.GREEN));
                ++humansAffected;
            }
        }

        if (humansAffected == 0) {
            sender.sendMessage(Component.text("No humans online to reset tome cooldowns for.", NamedTextColor.YELLOW));
        } else {
            sender.sendMessage(Component.text("Reset all tome ability cooldowns for ", NamedTextColor.GREEN)
                    .append(Component.text(humansAffected, NamedTextColor.YELLOW))
                    .append(Component.text(" human player" + (humansAffected == 1 ? "" : "s") + "." , NamedTextColor.GREEN))
            );
        }

        this.plugin.logInfo("Admin " + sender.getName() + " reset tome cooldowns for " + humansAffected + " human players");
        return true;
    }

    /**
     * Trigger a warning sound immediately, and schedule a second sound to trigger in 5 minutes.
     *
     * @return {@code true}
     */
    private boolean handleBreakWarningCommand(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Playing first warning sound for all players...", NamedTextColor.YELLOW));

        // Send the first warning noise (crows)
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.playSound(player.getLocation(), "crimson:crimson.sound.crimson_warning_1", SoundCategory.MASTER, 1.0F, 1.0F);
        }

        sender.sendMessage(Component.text("First warning sound played. Second warning will play in 5 minutes.", NamedTextColor.GREEN));

        // Send the second warning noise (bells) after 5 minutes
        Bukkit.getScheduler().runTaskLater(this.plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), "crimson:crimson.sound.crimson_warning_2", SoundCategory.MASTER, 1.0F, 1.0F);
            }

            this.plugin.logInfo("Second warning sound played for all online players");
        }, 6000L);

        return true;
    }

    /**
     * Change the state of the game session.
     *
     * @return {@code true}
     */
    private boolean handleSessionCommand(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(Component.text("Usage: /pow admin session <start | pause | end | prime | resume | building>", NamedTextColor.RED));
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "start":
                int currentState = this.sessionManager.getSessionState();
                if (currentState == 3) {
                    sender.sendMessage(Component.text("Session ended - auto-priming for new session...", NamedTextColor.YELLOW));
                    this.sessionManager.primeNewSession();
                    currentState = this.sessionManager.getSessionState();
                }

                if (currentState != 0 && currentState != 4) {
                    sender.sendMessage(Component.text("Cannot start session. Session must be primed or in building mode first.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.startSession();
                sender.sendMessage(Component.text("Session started.", NamedTextColor.GREEN));
                break;

            case "pause":
                if (this.sessionManager.getSessionState() != 1) {
                    sender.sendMessage(Component.text("Cannot pause session. No session is currently running.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.pauseSession();
                sender.sendMessage(Component.text("Session paused.", NamedTextColor.YELLOW));
                break;

            case "end":
                if (this.sessionManager.getSessionState() != 1 && this.sessionManager.getSessionState() != 2) {
                    sender.sendMessage(Component.text("Cannot end session. No session is currently running or paused.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.endSession();
                sender.sendMessage(Component.text("Session ended.", NamedTextColor.RED));
                break;

            case "prime":
                if (this.sessionManager.getSessionState() == 0) {
                    sender.sendMessage(Component.text("Cannot prime session. A session is already primed. Start it with '/pow admin session start'.", NamedTextColor.RED));
                    return true;

                } else if (this.sessionManager.getSessionState() == 1) {
                    sender.sendMessage(Component.text("Cannot prime session. A session is currently running. End it first with '/pow admin session end'.", NamedTextColor.RED));
                    return true;

                } else if (this.sessionManager.getSessionState() == 2) {
                    sender.sendMessage(Component.text("Cannot prime session. A session is currently paused. Resume it first with '/pow admin session resume'.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.primeNewSession();
                sender.sendMessage(Component.text("Session primed. Use '/pow admin session start' to begin.", NamedTextColor.GREEN));
                break;

            case "resume":
                if (this.sessionManager.getSessionState() != 2) {
                    sender.sendMessage(Component.text("Cannot resume session. No session is currently paused.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.resumeSession();
                sender.sendMessage(Component.text("Session resumed.", NamedTextColor.GREEN));
                break;

            case "building":
                if (this.sessionManager.getSessionState() != 0) {
                    sender.sendMessage(Component.text("Cannot enter building mode. Session must be primed first. Use '/pow admin session prime' to prepare a new session.", NamedTextColor.RED));
                    return true;
                }

                this.sessionManager.preStartSession();
                break;

            default:
                sender.sendMessage(Component.text("Invalid action. Use: start, pause, end, prime, resume, or building.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Change a player's condition in the vampire system.
     *
     * @return {@code true}
     */
    private boolean handleVampireCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin vampire <player> <human | 1 | 2 | 3 | turn | clearcap | clearban>", NamedTextColor.RED));
            sendCommandCorrection(sender, "  clearcap", "Remove stage cap (allows vampire to level up after thirst demotion)");
            sendCommandCorrection(sender, "  clearban", "Remove promotion ban (allows vampire to level up again)");

            return true;
        }

        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            switch (args[1].toLowerCase()) {
                case "human":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        this.vampireManager.setPlayerAsHuman(target);
                        target.getActivePotionEffects().forEach((effect) -> target.removePotionEffect(effect.getType()));

                        if (this.plugin.getBeaconMajorityManager() != null) {
                            this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
                        }

                        target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                        target.sendMessage(Component.text("You have been set as human.", NamedTextColor.GREEN));
                        this.plugin.getVampireTexturePackManager().sendHumanTexturePackPrompt(target);

                        playercount++;
                    }

                    sender.sendMessage(Component.text(playercount, NamedTextColor.LIGHT_PURPLE)
                            .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " have been set to human.", NamedTextColor.DARK_PURPLE)));
                    break;

                case "1":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        this.vampireManager.setPlayerAsVampire(target, 1, true);

                        if (this.plugin.getBeaconMajorityManager() != null) {
                            this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                            this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                        }

                        target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                        this.applyVampireNightVision(target);
                        target.setExp(0.5F);

                        target.sendMessage(Component.text("You have been set as a Stage 1 vampire.", NamedTextColor.DARK_PURPLE));
                        this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);

                        playercount++;
                    }

                    sender.sendMessage(Component.text(playercount, NamedTextColor.LIGHT_PURPLE)
                            .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " have been set to a Stage 1 vampire.", NamedTextColor.DARK_PURPLE)));
                    break;

                case "2":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        this.vampireManager.setPlayerAsVampire(target, 2, true);

                        if (this.plugin.getBeaconMajorityManager() != null) {
                            this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                            this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                        }

                        target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                        this.applyVampireNightVision(target);
                        target.setExp(0.5F);

                        target.sendMessage(Component.text("You have been set as a Stage 2 vampire.", NamedTextColor.DARK_PURPLE));
                        this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);

                        playercount++;
                    }

                    sender.sendMessage(Component.text(playercount, NamedTextColor.LIGHT_PURPLE)
                            .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " have been set to a Stage 2 vampire.", NamedTextColor.DARK_PURPLE)));
                    break;

                case "3":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        this.vampireManager.setPlayerAsVampire(target, 3, true);

                        if (this.plugin.getBeaconMajorityManager() != null) {
                            this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                            this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                        }

                        target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                        this.applyVampireNightVision(target);
                        target.setExp(0.5F);

                        target.sendMessage(Component.text("You have been set as a Stage 3 vampire.", NamedTextColor.DARK_PURPLE));
                        this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);

                        playercount++;
                    }

                    sender.sendMessage(Component.text(playercount, NamedTextColor.LIGHT_PURPLE)
                            .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " have been set to a Stage 3 vampire.", NamedTextColor.DARK_PURPLE)));
                    break;

                case "turn":
                    sender.sendMessage(Component.text("'@a' is not a supported option when causing a turn for a sire.", NamedTextColor.RED));
                    return true;

                case "clearcap":
                case "clear_stage_cap":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        if (this.vampireManager.hasStageCap(target)) {
                            this.vampireManager.clearStageCap(target);
                            target.sendMessage(Component.text("Your stage cap has been removed by an administrator. You can now level up freely.", NamedTextColor.GREEN));

                            playercount++;
                        }
                    }

                    sender.sendMessage(Component.text("Cleared the stage cap for ", NamedTextColor.DARK_PURPLE)
                            .append(Component.text(playercount, NamedTextColor.LIGHT_PURPLE))
                            .append(Component.text(" vampire" + (playercount == 1 ? "" : "s") + ".", NamedTextColor.DARK_PURPLE))
                    );
                    break;

                case "clearban":
                case "clear_promotion_ban":
                    for (Player target : Bukkit.getOnlinePlayers()) {
                        if (this.vampireManager.hasPromotionBan(target)) {
                            this.vampireManager.clearPromotionBan(target);
                            target.sendMessage(Component.text("Your promotion ban has been removed by an administrator. You can now level up.", NamedTextColor.GREEN));

                            playercount++;
                        }
                    }

                    sender.sendMessage(Component.text("Cleared the promotion ban for ", NamedTextColor.DARK_PURPLE)
                            .append(Component.text(playercount, NamedTextColor.LIGHT_PURPLE))
                            .append(Component.text(" vampire" + (playercount == 1 ? "" : "s") + ".", NamedTextColor.DARK_PURPLE))
                    );
                    break;

                default:
                    sender.sendMessage(Component.text("Invalid type. Use: human, 1, 2, 3, turn, clearcap, or clearban.", NamedTextColor.RED));
                    return true;
            }

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player not found.", NamedTextColor.RED));
                return true;
            }

            switch (args[1].toLowerCase()) {
                case "human":
                    this.vampireManager.setPlayerAsHuman(target);
                    target.getActivePotionEffects().forEach((effect) -> target.removePotionEffect(effect.getType()));

                    if (this.plugin.getBeaconMajorityManager() != null) {
                        this.plugin.getBeaconMajorityManager().updateBeaconMajorityBonuses();
                    }

                    target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                    sender.sendMessage(Component.text(target.getName() + " is now human.", NamedTextColor.DARK_PURPLE));
                    target.sendMessage(Component.text("You have been set as human.", NamedTextColor.GREEN));
                    this.plugin.getVampireTexturePackManager().sendHumanTexturePackPrompt(target);
                    break;

                case "1":
                    this.vampireManager.setPlayerAsVampire(target, 1, true);

                    if (this.plugin.getBeaconMajorityManager() != null) {
                        this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                        this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                    }

                    target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                    this.applyVampireNightVision(target);
                    target.setExp(0.5F);

                    sender.sendMessage(Component.text(target.getName() + " is now a Stage 1 vampire.", NamedTextColor.DARK_PURPLE));
                    target.sendMessage(Component.text("You have been set as a Stage 1 vampire.", NamedTextColor.DARK_PURPLE));
                    this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);
                    break;

                case "2":
                    this.vampireManager.setPlayerAsVampire(target, 2, true);

                    if (this.plugin.getBeaconMajorityManager() != null) {
                        this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                        this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                    }

                    target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                    this.applyVampireNightVision(target);
                    target.setExp(0.5F);

                    sender.sendMessage(Component.text(target.getName() + " is now a Stage 2 vampire.", NamedTextColor.DARK_PURPLE));
                    target.sendMessage(Component.text("You have been set as a Stage 2 vampire.", NamedTextColor.DARK_PURPLE));
                    this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);
                    break;

                case "3":
                    this.vampireManager.setPlayerAsVampire(target, 3, true);

                    if (this.plugin.getBeaconMajorityManager() != null) {
                        this.plugin.getBeaconMajorityManager().removeBonusesFromPlayer(target);
                        this.plugin.getBeaconMajorityManager().applyBonusesToPlayer(target);
                    }

                    target.setHealth(target.getAttribute(Attribute.MAX_HEALTH).getValue());
                    this.applyVampireNightVision(target);
                    target.setExp(0.5F);

                    sender.sendMessage(Component.text(target.getName() + " is now a Stage 3 vampire.", NamedTextColor.DARK_PURPLE));
                    target.sendMessage(Component.text("You have been set as a Stage 3 vampire.", NamedTextColor.DARK_PURPLE));
                    this.plugin.getVampireTexturePackManager().sendVampireTexturePackPrompt(target);
                    break;

                case "turn":
                    return this.handleTurnCommand(sender, target, args);

                case "clearcap":
                case "clear_stage_cap":
                    if (this.vampireManager.hasStageCap(target)) {
                        int cap = this.vampireManager.getStageCap(target);
                        this.vampireManager.clearStageCap(target);

                        sender.sendMessage(Component.text("Cleared stage cap for " + target.getName() + " (was capped at stage " + cap + ")", NamedTextColor.GREEN));
                        target.sendMessage(Component.text("Your stage cap has been removed by an administrator. You can now level up freely.", NamedTextColor.GREEN));

                    } else {
                        sender.sendMessage(Component.text(target.getName() + " does not have a stage cap.", NamedTextColor.RED));
                    }
                    break;

                case "clearban":
                case "clear_promotion_ban":
                    if (this.vampireManager.hasPromotionBan(target)) {
                        this.vampireManager.clearPromotionBan(target);
                        sender.sendMessage(Component.text("Cleared promotion ban for " + target.getName(), NamedTextColor.GREEN));
                        target.sendMessage(Component.text("Your promotion ban has been removed by an administrator. You can now level up.", NamedTextColor.GREEN));

                    } else {
                        sender.sendMessage(Component.text(target.getName() + " does not have a promotion ban.", NamedTextColor.RED));
                    }
                    break;

                default:
                    sender.sendMessage(Component.text("Invalid type. Use: human, 1, 2, 3, turn, clearcap, or clearban.", NamedTextColor.RED));
                    return true;
            }
        }

        return true;
    }

    /**
     * Handle commands to view or modify beacon data.
     *
     * @return {@code true}
     */
    private boolean handleBeaconCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            this.sendBeaconHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "add":
                return this.handleBeaconAdd(sender, args);
            case "remove":
            case "delete":
                return this.handleBeaconRemove(sender, args);
            case "list":
                return this.handleBeaconList(sender, args);
            case "reload":
                return this.handleBeaconReload(sender, args);
            case "stats":
                return this.handleBeaconStats(sender, args);
            case "info":
                return this.handleBeaconInfo(sender, args);
            case "validate":
                return this.handleBeaconValidate(sender, args);
            case "holy":
                return this.handleBeaconHoly(sender, args);
            case "desecrated":
            case "desecrate":
                return this.handleBeaconDesecrated(sender, args);
            case "break":
            case "corrupt":
            case "corrupted":
                return this.handleBeaconCorrupted(sender, args);
            case "neutral":
                return this.handleBeaconNeutral(sender, args);
            case "fix":
            case "repair":
                return this.handleBeaconFix(sender, args);
            case "debug":
                return this.handleBeaconDebug(sender, args);
            case "refresh":
                return this.handleBeaconRefresh(sender, args);
            case "cleanup":
                return this.handleBeaconCleanup(sender, args);
            case "clearcooldowns":
                return this.handleBeaconClearCooldowns(sender, args);
            default:
                sender.sendMessage(Component.text("Unknown beacon command: " + args[0].toLowerCase(), NamedTextColor.RED));
                this.sendBeaconHelp(sender);
                return true;
        }
    }

    /**
     * Refresh and validate the beacon visuals.
     *
     * @return {@code true}
     */
    private boolean handleBeaconFix(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Validating and repairing beacon displays...", NamedTextColor.YELLOW));
        this.beaconManager.validateDisplays();
        sender.sendMessage(Component.text("Beacon display repair complete. Check console for details.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Debug the beacon display for either a specified beacon or all the beacons
     *
     * @return {@code true}
     */
    private boolean handleBeaconDebug(CommandSender sender, String[] args) {
        if (args.length != 1) {
            if (args.length == 2) {
                final String beaconName = args[1];
                final String debugInfo = this.beaconManager.getBeaconDisplayDebugInfo(beaconName);

                if (debugInfo != null) {
                    sender.sendMessage(Component.text("=== BEACON DISPLAY DEBUG: " + beaconName.toUpperCase() + " ===", NamedTextColor.GOLD));
                    sender.sendMessage(debugInfo);

                } else {
                    sender.sendMessage(Component.text("Beacon '" + beaconName + "' not found.", NamedTextColor.RED));
                }

            } else {
                sender.sendMessage(Component.text("Usage: /pow admin beacon debug [beacon_name]", NamedTextColor.RED));
            }
        } else {
            sender.sendMessage("");
            sender.sendMessage(Component.text("=== BEACON DISPLAY DEBUG INFO ===", NamedTextColor.GOLD));

            for (BeaconSite beacon : this.beaconManager.getAllBeacons()) {
                sender.sendMessage(Component.text(this.beaconManager.getBeaconDisplayDebugInfo(beacon.getName())));
            }
        }

        return true;
    }

    /**
     * Refresh all the beacon displays to match their stored state.
     *
     * @return {@code true}
     */
    private boolean handleBeaconRefresh(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Force refreshing all beacon displays...", NamedTextColor.YELLOW));
        this.beaconManager.forceRefreshAllDisplays();
        sender.sendMessage(Component.text("Beacon display refresh complete. All displays should now match their beacon states.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Replace all the beacon displays to ensure they match their stored state.
     *
     * @return {@code true}
     */
    private boolean handleBeaconCleanup(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("WARNING: ", NamedTextColor.RED)
                .decorate(TextDecoration.BOLD)
                .append(Component.text("Performing aggressive cleanup of ALL item displays at beacon locations...", NamedTextColor.YELLOW)
                        .decoration(TextDecoration.BOLD, false))
        );

        this.beaconManager.cleanupAllDisplays();
        sender.sendMessage(Component.text("Aggressive beacon cleanup complete. All item displays at beacon locations have been removed and recreated.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Remove the conversion cooldown for all beacon displays.
     *
     * @return {@code true}
     */
    private boolean handleBeaconClearCooldowns(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Clearing all beacon conversion cooldowns...", NamedTextColor.YELLOW));
        this.beaconManager.clearAllBeaconCooldownsForNewSession();
        sender.sendMessage(Component.text("All beacon conversion cooldowns have been cleared. Beacons can now be converted immediately.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Add a new beacon to the game.
     *
     * @return {@code true}
     */
    private boolean handleBeaconAdd(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon add <name> [radius]", NamedTextColor.RED));

        } else if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("Only players can add beacons.", NamedTextColor.RED));

        } else {
            String name = args[1];

            if (this.beaconManager.getBeacon(name) != null) {
                sender.sendMessage(Component.text("A beacon named '" + name + "' already exists.", NamedTextColor.RED));

            } else {
                Location playerLocation = player.getLocation();
                Location blockLocation = new Location(playerLocation.getWorld(), playerLocation.getBlockX() + 0.5, playerLocation.getBlockY(), playerLocation.getBlockZ() + 0.5, 0.0F, 0.0F);
                blockLocation.getBlock().setType(Material.BARRIER);

                if (this.beaconManager.addBeacon(name, blockLocation)) {
                    sender.sendMessage(Component.text("Beacon '" + name + "' added at your location.", NamedTextColor.GREEN));
                    sender.sendMessage(Component.text("Location: ", NamedTextColor.GRAY)
                            .append(Component.text(blockLocation.getWorld().getName() + " (" + blockLocation.getBlockX() + ", " + blockLocation.getBlockY() + ", " + blockLocation.getBlockZ() + ")", NamedTextColor.WHITE)));
                    sender.sendMessage(Component.text("An item display beacon has been created at this location.", NamedTextColor.GRAY));
                    player.playSound(blockLocation, Sound.BLOCK_BEACON_ACTIVATE, SoundCategory.BLOCKS, 1.0F, 1.0F);

                    if (args.length >= 3) {
                        try {
                            int radius = Integer.parseInt(args[2]);

                            if (radius > 0 && radius <= 100) {
                                BeaconSite beacon = this.beaconManager.getBeacon(name);
                                beacon.setCaptureRadius(radius);
                                this.beaconManager.saveBeacons();
                                sender.sendMessage(Component.text("Capture radius set to: ", NamedTextColor.GRAY)
                                        .append(Component.text(radius + " blocks", NamedTextColor.YELLOW)));

                            } else {
                                sender.sendMessage(Component.text("Radius must be between 1 and 100. Using default radius of 10.", NamedTextColor.RED));
                            }
                        } catch (NumberFormatException e) {
                            sender.sendMessage(Component.text("Invalid radius number. Using default radius of 10.", NamedTextColor.RED));
                        }
                    }
                } else {
                    sender.sendMessage(Component.text("Failed to add beacon.", NamedTextColor.RED));
                    blockLocation.getBlock().setType(Material.AIR);
                }
            }
        }

        return true;
    }

    /**
     * Remove an existing beacon from the game.
     *
     * @return {@code true}
     */
    private boolean handleBeaconRemove(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon remove <name>", NamedTextColor.RED));
            return true;
        }

        final String name = args[1];
        BeaconSite beacon = this.beaconManager.getBeacon(name);

        if (beacon == null) {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));

        } else {
            if (sender instanceof Player player) {
                Location beaconLoc = beacon.getLocation();

                if (beaconLoc != null && beaconLoc.getWorld() != null) {
                    Location originalLoc = player.getLocation().clone();
                    player.teleport(beaconLoc);
                    sender.sendMessage(Component.text("Teleported to beacon location to ensure chunk is loaded...", NamedTextColor.GRAY));

                    this.plugin.getServer().getScheduler().runTaskLater(this.plugin, () -> {
                        if (this.beaconManager.removeBeacon(name)) {
                            sender.sendMessage(Component.text("Beacon '" + name + "' removed.", NamedTextColor.GREEN));
                        } else {
                            sender.sendMessage(Component.text("Failed to remove beacon '" + name + "'.", NamedTextColor.RED));
                        }

                        player.teleport(originalLoc);
                        sender.sendMessage(Component.text("Teleported back to original location.", NamedTextColor.GRAY));
                    }, 5L);

                    return true;
                }
            }

            if (this.beaconManager.removeBeacon(name)) {
                sender.sendMessage(Component.text("Beacon '" + name + "' removed.", NamedTextColor.GREEN));
            } else {
                sender.sendMessage(Component.text("Failed to remove beacon '" + name + "'.", NamedTextColor.RED));
            }
        }

        return true;
    }

    /**
     * Retrieve a list of existing beacons grouped into their alignments.
     *
     * @return {@code true}
     */
    private boolean handleBeaconList(CommandSender sender, String[] args) {
        for (String line : this.beaconManager.getBeaconList()) {
            sender.sendMessage(line);
        }

        return true;
    }

    /**
     * Reset beacon states to their versions stored within the plugin folder.
     *
     * @return {@code true}
     */
    private boolean handleBeaconReload(CommandSender sender, String[] args) {
        this.beaconManager.reloadBeacons();
        sender.sendMessage(Component.text("Beacons reloaded from file.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Retrieve the alignment distribution and names of the beacons.
     *
     * @return {@code true}
     */
    private boolean handleBeaconStats(CommandSender sender, String[] args) {
        Map<BeaconSite.BeaconState, Integer> stateStats = this.beaconManager.getStateStats();
        final int total = stateStats.values().stream().mapToInt(Integer::intValue).sum();

        sender.sendMessage("");
        sender.sendMessage(Component.text("=== BEACON STATISTICS ===", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));
        sender.sendMessage(Component.text("Total Beacons: ", NamedTextColor.GRAY)
                .append(Component.text(total, NamedTextColor.YELLOW)));
        sender.sendMessage("");
        sender.sendMessage(Component.text("=== SPIRITUAL INFLUENCE ===", NamedTextColor.WHITE)
                .decorate(TextDecoration.BOLD));

        for (BeaconSite.BeaconState state : BeaconState.values()) {
            final int count = stateStats.get(state);
            final double percentage = total > 0 ? count * 100.0 / (double)total : 0;
            String icon = "";

            switch (state) {
                case HOLY -> icon = "✦ ";
                case DESECRATED -> icon = "☠ ";
                case NEUTRAL -> icon = "◯ ";
            }

            sender.sendMessage(Component.text(state.getColorCode() + icon + state.getDisplayName())
                    .append(Component.text(": ", NamedTextColor.WHITE))
                    .append(Component.text(count, NamedTextColor.YELLOW))
                    .append(Component.text(String.format(" (%.1f%%)", percentage), NamedTextColor.GRAY))
            );
        }

        return true;
    }

    /**
     * Retrieve the info on a specific beacon.
     *
     * @return {@code true}
     */
    private boolean handleBeaconInfo(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon info <name>", NamedTextColor.RED));
            return true;
        }

        final String name = args[1];
        BeaconSite beacon = this.beaconManager.getBeacon(name);

        if (beacon == null) {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));
            return true;
        }

        sender.sendMessage(Component.text("=== BEACON INFO ===", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));
        sender.sendMessage(beacon.getStatusString(sessionManager));

        return true;
    }

    /**
     * Check that all beacons have an attached location in the current world.
     *
     * @return {@code true}
     */
    private boolean handleBeaconValidate(CommandSender sender, String[] args) {
        this.beaconManager.validateBeacons();
        sender.sendMessage(Component.text("Beacon validation complete. Check console for any issues.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Set a beacon as holy aligned.
     *
     * @return {@code true}
     */
    private boolean handleBeaconHoly(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon holy <name>", NamedTextColor.RED));
            return true;
        }

        final String name = args[1];

        if (this.beaconManager.setBeaconHoly(name)) {
            sender.sendMessage(Component.text("Beacon '" + name + "' has been consecrated as holy.", NamedTextColor.GREEN));
            sender.sendMessage(Component.text("The beacon now emanates divine light and protection.", NamedTextColor.GRAY));

        } else {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Set a beacon as darkness aligned.
     *
     * @return {@code true}
     */
    private boolean handleBeaconDesecrated(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon desecrated <name>", NamedTextColor.RED));
            return true;
        }

        final String name = args[1];

        if (this.beaconManager.setBeaconDesecrated(name)) {
            sender.sendMessage(Component.text("Beacon '" + name + "' has been desecrated by dark forces.", NamedTextColor.DARK_RED));
            sender.sendMessage(Component.text("The beacon now radiates malevolent energy and shadow.", NamedTextColor.GRAY));

        } else {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Set a beacon as a broken beacon (corrupted).
     *
     * @return {@code true}
     */
    private boolean handleBeaconCorrupted(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon corrupted <name>", NamedTextColor.RED));
            return true;
        }

        final String name = args[1];

        if (this.beaconManager.setBeaconCorrupted(name)) {
            sender.sendMessage(Component.text("Beacon '" + name + "' has been corrupted by an expulsion of light and dark.", NamedTextColor.DARK_RED));
            sender.sendMessage(Component.text("A lifeless energy leaks from the beacon.", NamedTextColor.GRAY));

        } else {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Set a beacon as unaligned (neutral).
     *
     * @return {@code true}.
     */
    private boolean handleBeaconNeutral(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin beacon neutral <name>", NamedTextColor.RED));
            return false;
        }

        final String name = args[1];

        if (this.beaconManager.setBeaconNeutral(name)) {
            sender.sendMessage(Component.text("Beacon '" + name + "' has been unaligned and set to neutral.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("The beacon texture has changed. Players will receive a notification in " + configManager.getBeaconNeutralAnnouncementDelaySeconds() + " seconds.", NamedTextColor.GRAY));

        } else {
            sender.sendMessage(Component.text("Beacon '" + name + "' not found.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Provide the sender with a helpful list of instructions on using POW's plugin commands
     */
    private void sendBeaconHelp(CommandSender sender) {
        sender.sendMessage("");
        sender.sendMessage(Component.text("=== BEACON COMMANDS ===", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));

        sendCommandInstruction(sender, "  add <name> [radius]", "Add beacon at your location");
        sendCommandInstruction(sender, "  remove <name>", "Remove a beacon");
        sendCommandInstruction(sender, "  list", "List all beacons");
        sendCommandInstruction(sender, "  stats", "Show spiritual influence statistics");
        sendCommandInstruction(sender, "  reload", "Reload beacons from file");
        sendCommandInstruction(sender, "  reload", "Check for invalid beacons");

        sendCommandInstruction(sender, "  holy <name>", "Instantly convert the beacon to holy");
        sendCommandInstruction(sender, "  desecrated <name>", "Instantly convert the beacon to desecrated");
        sendCommandInstruction(sender, "  corrupted <name>", "Instantly corrupt and break the beacon");
        sendCommandInstruction(sender, "  neutral <name>", "Instantly convert the beacon to neutral");

        sendCommandInstruction(sender, "  fix", "Repair missing item displays");
        sendCommandInstruction(sender, "  refresh", "Force refresh all beacon displays");
        sendCommandInstruction(sender, "  cleanup", "AGGRESSIVE cleanup of all item displays at beacons");
        sendCommandInstruction(sender, "  clearcooldowns", "Clear all beacon conversion cooldowns");
        sendCommandInstruction(sender, "  debug [name]", "Debug beacon display info");
    }

    /**
     * Handle the command to turn a human player into a new vampire.
     *
     * @param target the player being turned into a fledgling vampire.
     * @return {@code true}
     */
    private boolean handleTurnCommand(CommandSender sender, Player target, String[] args) {
        if (!this.vampireManager.isHuman(target)) {
            sender.sendMessage(Component.text(target.getName() + " is not human. Only humans can be turned into vampires.", NamedTextColor.RED));
            return true;
        }

        Player turner = null;

        if (args.length >= 3) {
            turner = Bukkit.getPlayerExact(args[2]);

            if (turner == null) {
                sender.sendMessage(Component.text("Turner player '" + args[2] + "' not found.", NamedTextColor.RED));
                return true;
            }

            if (!this.vampireManager.isVampire(turner)) {
                sender.sendMessage(Component.text(turner.getName() + " is not a vampire. Only vampires can turn humans.", NamedTextColor.RED));
                return true;
            }
        } else {
            sender.sendMessage(Component.text("Missing crucial argument for the turner player.", NamedTextColor.RED));
        }

        vampireManager.performVampireTurning(target, turner);
        return true;
    }

    /**
     * Handle the command to give out physical tome ability book(s) directly to players.
     *
     * @return {@code true}
     */
    private boolean handleGiveTomeCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin givetome <player> <ability> [amount]", NamedTextColor.RED));
            return true;
        }

        // Make sure the inputs are valid before flooding the admin with failure messages
        int amount = 1;
        String abilityName = args[1];

        if (!this.tomeManager.isValidAbility(abilityName)) {
            sender.sendMessage(Component.text("Unknown tome ability: '" + abilityName + "'", NamedTextColor.RED)
                    .append(Component.newline())
                    .append(Component.text("Available abilities: " + String.join(", ", this.tomeManager.getAllAbilityNames()), NamedTextColor.GRAY))
            );

            return true;
        }

        if (args.length >= 3) {
            try {
                amount = Integer.parseInt(args[2]);

                if (amount < 1 || amount > 64) {
                    sender.sendMessage(Component.text("Amount must be between 1 and 64.", NamedTextColor.RED));
                    return true;
                }
            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid amount: '" + args[2] + "'. Must be a number between 1 and 64.", NamedTextColor.RED));
                return true;
            }
        }

        // Determine whether a single player or everyone should get the tome book
        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                if (!vampireManager.isRestrictedVampire(player)) {
                    this.giveTome(player, abilityName, amount);
                    playercount++;
                }
            }

            sender.sendMessage(Component.text("Gave " + amount + "x Tome of ", NamedTextColor.GREEN)
                    .append(Component.text(abilityName, NamedTextColor.DARK_GREEN))
                    .append(Component.text(" to ", NamedTextColor.GREEN))
                    .append(Component.text(playercount, NamedTextColor.YELLOW))
                    .append(Component.text(" player" + (playercount == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player '" + args[0] + "' not found.", NamedTextColor.RED));
                return true;
            }

            this.giveTome(target, abilityName, amount);
            sender.sendMessage(Component.text("Gave " + amount + "x Tome of ", NamedTextColor.GREEN)
                    .append(Component.text(abilityName, NamedTextColor.DARK_GREEN))
                    .append(Component.text(" to ", NamedTextColor.GREEN))
                    .append(Component.text(target.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(".", NamedTextColor.GREEN))
            );
        }

        return true;
    }

    /**
     * Give physical tome ability book(s) to a player.
     *
     * @param target the player receiving a tome book.
     * @param abilityName the tome ability provided by the book.
     * @param amount the number of tome books to give the player.
     */
    private void giveTome(Player target, String abilityName, int amount) {
        final TomeAbility ability = this.tomeManager.getAbility(abilityName);
        final ItemStack tome = this.plugin.getTomeDistributionManager().createTomeItem(ability != null ? ability.getName() : abilityName, amount);

        if (target.getInventory().firstEmpty() == -1) {
            target.getWorld().dropItemNaturally(target.getLocation(), tome);
            target.sendMessage(Component.text("A mysterious tome appears at your feet...", NamedTextColor.YELLOW));

        } else {
            target.getInventory().addItem(tome);
            target.sendMessage(Component.text("A mysterious tome has appeared in your inventory...", NamedTextColor.YELLOW));
        }
    }

    /**
     * Open a menu and let an admin select the tome ability and cure books that a player is tagged to have read.
     *
     * @return {@code true}
     */
    private boolean handleSelectTomesCommand(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /pow admin select_tomes <player>", NamedTextColor.RED));
            return true;
        }

        Player target = this.getPlayerFromParameter(sender, args[0]);

        if (target == null) {
            sender.sendMessage(Component.text("Player '" + args[0] + "' not found.", NamedTextColor.RED));
            return true;
        }

        if (sender instanceof Player admin) {
            this.tomeManager.openTomeSelectionGUI(admin, target);
        } else {
            this.tomeManager.openTomeSelectionGUI(target, target);
        }

        return true;
    }

    /**
     * Give a physical cure book to a player.
     *
     * @return {@code true}
     */
    private boolean handleGiveCureBookCommand(CommandSender sender, String[] args) {
        if (args.length < 2) {
            sender.sendMessage(Component.text("Usage: /pow admin give_cure_book <player> <1 | 2 | 3 | 4>", NamedTextColor.RED));
            return true;
        }

        // Make sure the inputs are valid before flooding the admin with failure messages
        int bookNum;

        try {
            bookNum = Integer.parseInt(args[1]);

            if (bookNum < 1 || bookNum > 4) {
                sender.sendMessage(Component.text("Book number must be 1, 2, 3, or 4.", NamedTextColor.RED));
                return true;
            }
        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid book number: '" + args[1] + "'. Must be 1, 2, 3, or 4.", NamedTextColor.RED));
            return true;
        }

        // Determine whether a single player or everyone should get the cure book
        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.giveCureBook(player, bookNum);
                playercount++;
            }

            sender.sendMessage(Component.text("Gave Cure Book " + bookNum + " to ", NamedTextColor.GREEN)
                    .append(Component.text(playercount, NamedTextColor.YELLOW))
                    .append(Component.text(" player" + (playercount == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player '" + args[0] + "' not found.", NamedTextColor.RED));
                return true;
            }

            this.giveCureBook(target, bookNum);
            sender.sendMessage(Component.text("Gave Cure Book " + bookNum + " to ", NamedTextColor.GREEN)
                    .append(Component.text(target.getName(), NamedTextColor.YELLOW)));
        }

        return true;
    }

    /**
     * Give a physical cure book to a player.
     *
     * @param target the player receiving a cure book.
     * @param bookNum the cure book to give the player.
     */
    private void giveCureBook(Player target, int bookNum) {
        final ItemStack book = this.plugin.getCureBookManager().getCureBook(bookNum);

        if (target.getInventory().firstEmpty() == -1) {
            target.getWorld().dropItemNaturally(target.getLocation(), book);
            target.sendMessage(Component.text("An ancient tome appears at your feet...", NamedTextColor.DARK_PURPLE));

        } else {
            target.getInventory().addItem(book);
            target.sendMessage(Component.text("An ancient tome has appeared in your inventory...", NamedTextColor.DARK_PURPLE));
        }
    }

    /**
     * Place a cure book within a tome chest.
     *
     * @return {@code true}
     */
    private boolean handleStashCureBookCommand(CommandSender sender, String[] args) {
        // Catch if an improper number of parameters was provided
        if (args.length != 1 && args.length != 4) {
            sender.sendMessage(Component.text("Usage: /pow admin stash_cure_book <1 | 2 | 3 | 4> <x> <y> <z>", NamedTextColor.RED));
            return true;
        }

        int bookNumber, x, y, z;
        Random random = new Random();

        // Retrieve the book number from the first argument parameter
        try {
            bookNumber = Integer.parseInt(args[0]);

        } catch (NumberFormatException e) {
            sender.sendMessage(Component.text("Invalid book number. Use whole numbers.", NamedTextColor.RED));
            return true;
        }

        // Check a valid cure book number was provided
        if (bookNumber < 1 || bookNumber > 4) {
            sender.sendMessage(Component.text("Invalid book number. Choose a number between 1 and 4.", NamedTextColor.RED));
            return true;
        }

        if (args.length == 1) {
            // Choose a random tome chest to deposit the cure book into
            List<Location> tomeLocations = this.plugin.getTomeDistributionManager().getTomeLocations();
            Location tomeLocation = tomeLocations.get(random.nextInt(tomeLocations.size()));

            x = tomeLocation.getBlockX();
            y = tomeLocation.getBlockY();
            z = tomeLocation.getBlockZ();

        } else {
            // Store the provided location coordinates from the command
            try {
                x = Integer.parseInt(args[1]);
                y = Integer.parseInt(args[2]);
                z = Integer.parseInt(args[3]);

            } catch (NumberFormatException e) {
                sender.sendMessage(Component.text("Invalid coordinates. Use whole numbers.", NamedTextColor.RED));
                return true;
            }
        }

        // Stash the cure book inside the chest at the location, if it exists
        if (sender instanceof Player admin) {
            this.plugin.getCureBookManager().stashCureBook(admin, bookNumber, x, y, z);
            this.plugin.logInfo(admin.getName() + " used /stash_cure_book - placed " + this.plugin.getCureBookManager().getCureBookName(bookNumber, true) + " at " + x + ", " + y + ", " + z);

        } else {
            this.plugin.getCureBookManager().stashCureBook(bookNumber, x, y, z);
            this.plugin.logInfo("Cure book stashed with /stash_cure_book - placed " + this.plugin.getCureBookManager().getCureBookName(bookNumber, true) + " at " + x + ", " + y + ", " + z);
        }

        return true;
    }

    /**
     * Trigger the tome chests to fill with a rotation of books.
     *
     * @return {@code true}
     */
    private boolean handleDistributeTomesCommand(CommandSender sender, String[] args) {
        if (this.plugin.getTomeDistributionManager().getTomeLocations().isEmpty()) {
            sender.sendMessage(Component.text("Warning: ", NamedTextColor.RED)
                    .decorate(TextDecoration.BOLD)
                    .append(Component.text("No tome chest locations are configured!", NamedTextColor.RED)
                            .decoration(TextDecoration.BOLD, false))
            );
            sender.sendMessage(Component.text("Use ", NamedTextColor.GRAY)
                    .append(Component.text("/pow admin addtomechest", NamedTextColor.YELLOW))
                    .append(Component.text(" to add tome chest locations first.", NamedTextColor.GRAY))
            );

        } else {
            sender.sendMessage(Component.text("Triggering tome distribution...", NamedTextColor.YELLOW));
            this.plugin.getTomeDistributionManager().triggerDistribution();
            sender.sendMessage(Component.text("Tome distribution complete. Check the tome locations for new tomes.", NamedTextColor.GREEN));
        }

        return true;
    }

    /**
     * Add a new tome chest at the admin's location.
     *
     * @return {@code true}
     */
    private boolean handleAddTomeChestCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
            return true;
        }

        Location location = player.getLocation();

        if (this.plugin.getTomeDistributionManager().addTomeLocation(location)) {
            location.getBlock().setType(Material.CHEST);
            sender.sendMessage(Component.text("✔ Successfully added tome chest location.", NamedTextColor.GREEN));
            sender.sendMessage(Component.text("Location: ", NamedTextColor.GRAY)
                    .append(Component.text(location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ(), NamedTextColor.YELLOW)));
            sender.sendMessage(Component.text("A chest has been placed at this location.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Total tome chest locations: ", NamedTextColor.GRAY)
                    .append(Component.text(this.plugin.getTomeDistributionManager().getTomeLocations().size(), NamedTextColor.YELLOW)));

        } else {
            sender.sendMessage(Component.text("✖ This location already exists in the tome chest list.", NamedTextColor.RED));
            sender.sendMessage(Component.text("Location: ", NamedTextColor.GRAY)
                    .append(Component.text(location.getBlockX() + ", " + location.getBlockY() + ", " + location.getBlockZ(), NamedTextColor.YELLOW)));
        }

        return true;
    }

    /**
     * Remove the nearest tome chest within 10 blocks of the admin.
     *
     * @return {@code true}
     */
    private boolean handleRemoveTomeChestCommand(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
            return true;
        }

        Location playerLocation = player.getLocation(), nearestLocation = null;
        List<Location> tomeLocations = this.plugin.getTomeDistributionManager().getTomeLocations();
        double nearestDistance = Double.MAX_VALUE, distance;

        for (Location loc : tomeLocations) {
            if (loc.getWorld() != null && loc.getWorld().equals(playerLocation.getWorld())) {
                distance = playerLocation.distance(loc);

                if (distance < nearestDistance) {
                    nearestDistance = distance;
                    nearestLocation = loc;
                }
            }
        }

        if (nearestLocation != null && !(nearestDistance > 10)) {
            if (nearestLocation.getBlock().getType() == Material.CHEST) {
                nearestLocation.getBlock().setType(Material.AIR);
                sender.sendMessage(Component.text("Removed physical chest at location.", NamedTextColor.GRAY));
            }

            if (this.plugin.getTomeDistributionManager().removeTomeLocation(nearestLocation)) {
                sender.sendMessage(Component.text("✔ Successfully removed tome chest location.", NamedTextColor.GREEN));
                sender.sendMessage(Component.text("Location: ", NamedTextColor.GRAY)
                        .append(Component.text(nearestLocation.getBlockX() + ", " + nearestLocation.getBlockY() + ", "+ nearestLocation.getBlockZ(), NamedTextColor.YELLOW)));
                sender.sendMessage(Component.text("Distance: ", NamedTextColor.GRAY)
                        .append(Component.text(String.format("%.1f", nearestDistance) + " blocks", NamedTextColor.YELLOW)));
                sender.sendMessage(Component.text("Total tome chest locations: ", NamedTextColor.GRAY)
                        .append(Component.text(this.plugin.getTomeDistributionManager().getTomeLocations().size(), NamedTextColor.YELLOW)));

            } else {
                sender.sendMessage(Component.text("✖ Failed to remove tome chest location from config.", NamedTextColor.RED));
            }
        } else {
            sender.sendMessage(Component.text("✖ No tome chest found within 10 blocks.", NamedTextColor.RED));
            sender.sendMessage(Component.text("Move closer to a tome chest location and try again.", NamedTextColor.GRAY));
        }

        return true;
    }

    /**
     * List out the tome chest locations and offer the sender the option to teleport to them.
     *
     * @return {@code true}
     */
    private boolean handleListTomeChestsCommand(CommandSender sender, String[] args) {
        List<Location> tomeLocations = this.plugin.getTomeDistributionManager().getTomeLocations();

        sender.sendMessage("");
        sender.sendMessage(Component.text("=== TOME CHEST LOCATIONS ===", NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD));
        sender.sendMessage(Component.text("Total: ", NamedTextColor.GRAY)
                .append(Component.text(tomeLocations.size() + " locations", NamedTextColor.YELLOW)));
        sender.sendMessage("");

        if (tomeLocations.isEmpty()) {
            sender.sendMessage(Component.text("No tome chest locations configured.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("Use ", NamedTextColor.GRAY)
                    .append(Component.text("/pow admin addtomechest", NamedTextColor.YELLOW))
                    .append(Component.text(" to add a location.", NamedTextColor.GRAY))
            );

            return true;
        }

        int index = 1;

        for (Location loc : tomeLocations) {
            final boolean hasChest = loc.getWorld() != null && loc.getBlock().getType() == Material.CHEST;
            final String tpCommand = String.format("/tp %d %d %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());

            sender.sendMessage(Component.text(index + ". ", NamedTextColor.GRAY)
                    .append(Component.text(String.format("%d, %d, %d", loc.getBlockX(), loc.getBlockY(), loc.getBlockZ()), NamedTextColor.YELLOW)
                            .clickEvent(ClickEvent.runCommand(tpCommand))
                            .hoverEvent(HoverEvent.showText(Component.text("Click to teleport to this location", NamedTextColor.GREEN)))
                    )
                    .append(Component.text(" (chest: ", NamedTextColor.GRAY))
                    .append(hasChest ?
                            Component.text("✔", NamedTextColor.GREEN) :
                            Component.text("✖", NamedTextColor.RED))
                    .append(Component.text(")", NamedTextColor.GRAY)));

            ++index;
        }

        sender.sendMessage("");
        sender.sendMessage(Component.text("Click a location to teleport, or use ", NamedTextColor.GRAY)
                .append(Component.text("/pow admin removetomechest", NamedTextColor.YELLOW))
                .append(Component.text(" nearby to remove.", NamedTextColor.GRAY))
        );

        return true;
    }

    /**
     * Remove the buffs from being under a blood moon from a vampire.
     *
     * @return {@code true}
     */
    private boolean handleClearBloodMoonBuffsCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin clearbloodmoonbuffs <player | all>", NamedTextColor.RED));
            sender.sendMessage(Component.text("This command removes stacked blood moon attribute modifiers", NamedTextColor.GRAY));
            return true;
        }

        final String target = args[0].toLowerCase();

        if (target.equals("all")) {
            int playersAffected = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.plugin.getBloodMoonAttributeListener().forceRemoveBloodMoonAttributes(player);
                ++playersAffected;
            }

            sender.sendMessage(Component.text("Cleared blood moon buffs for ", NamedTextColor.GREEN)
                    .append(Component.text(playersAffected, NamedTextColor.YELLOW))
                    .append(Component.text(" online player" + (playersAffected == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );
            this.plugin.logInfo("Admin " + sender.getName() + " cleared blood moon buffs for all players");

        } else {
            Player targetPlayer = Bukkit.getPlayerExact(target);

            if (targetPlayer == null) {
                sender.sendMessage(Component.text("Player '" + target + "' not found or not online.", NamedTextColor.RED));
                return true;
            }

            this.plugin.getBloodMoonAttributeListener().forceRemoveBloodMoonAttributes(targetPlayer);
            sender.sendMessage(Component.text("Cleared blood moon buffs for ", NamedTextColor.GREEN)
                    .append(Component.text(targetPlayer.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(".", NamedTextColor.GREEN))
            );
            targetPlayer.sendMessage(Component.text("An admin has cleared your blood moon buffs.", NamedTextColor.GREEN));
            this.plugin.logInfo("Admin " + sender.getName() + " cleared blood moon buffs for " + targetPlayer.getName());
        }

        return true;
    }

    /**
     * Mark a player as impossible to cure of vampirism.
     *
     * @return {@code true}
     */
    private boolean makePlayerIncurable(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin make_incurable <player>", NamedTextColor.RED));
            sender.sendMessage(Component.text("This command makes a vampire impossible to cure, and immune to the force cure movement trap.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("The plugin will treat the player as though their sire was still alive.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("However, it will still prevent curing even if the config is toggled to ignore whether the vampire's sire is alive.", NamedTextColor.GRAY));
            sender.sendMessage(Component.text("To undo, use '/tag <name> remove CannotCure' to manually remove the CannotCure tag from the player.", NamedTextColor.GRAY));

            return true;
        }

        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.addScoreboardTag("CannotCure");
                player.sendMessage(Component.text("An admin has made you impossible to cure.", NamedTextColor.GREEN));
                playercount++;
            }

            sender.sendMessage(Component.text("Made ", NamedTextColor.GREEN)
                    .append(Component.text(playercount, NamedTextColor.YELLOW))
                    .append(Component.text(" player" + (playercount == 1 ? "" : "s") + " immune to the cure.", NamedTextColor.GREEN))
            );
            this.plugin.logInfo("Admin " + sender.getName() + " made " + playercount + " players impossible to cure");

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player '" + args[0] + "' not found or not online.", NamedTextColor.RED));
                return true;
            }

            target.addScoreboardTag("CannotCure");

            sender.sendMessage(Component.text("Made ", NamedTextColor.GREEN)
                    .append(Component.text(target.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(" immune to the cure.", NamedTextColor.GREEN))
            );
            target.sendMessage(Component.text("An admin has made you impossible to cure.", NamedTextColor.GREEN));

            this.plugin.logInfo("Admin " + sender.getName() + " made " + target.getName() + " impossible to cure");
        }

        return true;
    }

    /**
     * Refresh a player's attributes to match their alignment and state.
     *
     * @return {@code true}
     */
    private boolean handleFixAttributesCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            if (sender instanceof Player) {
                this.plugin.getBloodMoonAttributeListener().forceCleanupOnJoin((Player) sender);
                sender.sendMessage(Component.text("Aggressively cleaned your attribute modifiers.", NamedTextColor.GREEN));

            } else {
                sender.sendMessage(Component.text("Usage: /pow admin fixattributes <player | all>", NamedTextColor.RED));
            }

            return true;
        }

        final String target = args[0].toLowerCase();

        if (target.equals("all")) {
            int playersAffected = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.plugin.getBloodMoonAttributeListener().forceCleanupOnJoin(player);
                ++playersAffected;
            }

            sender.sendMessage(Component.text("Aggressively cleaned attribute modifiers for ", NamedTextColor.GREEN)
                    .append(Component.text(playersAffected, NamedTextColor.YELLOW))
                    .append(Component.text(" online player" + (playersAffected == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );
            this.plugin.logInfo("Admin " + sender.getName() + " fixed attributes for all players");

        } else {
            Player targetPlayer = Bukkit.getPlayerExact(target);

            if (targetPlayer == null) {
                sender.sendMessage(Component.text("Player '" + target + "' not found or not online.", NamedTextColor.RED));
                return true;
            }

            this.plugin.getBloodMoonAttributeListener().forceCleanupOnJoin(targetPlayer);
            sender.sendMessage(Component.text("Aggressively cleaned attribute modifiers for ", NamedTextColor.GREEN)
                    .append(Component.text(targetPlayer.getName(), NamedTextColor.YELLOW))
                    .append(Component.text(".", NamedTextColor.GREEN))
            );
            this.plugin.logInfo("Admin " + sender.getName() + " fixed attributes for " + targetPlayer.getName());
        }

        return true;
    }

    /**
     * Toggle or trigger the endermen spawn prevention system.
     *
     * @return {@code true}
     */
    private boolean handleRemoveEndermenCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin removeendermen <all | toggle | status>", NamedTextColor.RED));
            CommandHandler.sendCommandCorrection(sender, "  all", "Remove all existing endermen from loaded chunks");
            CommandHandler.sendCommandCorrection(sender, "  toggle", "Toggle enderman spawn prevention on/off");
            CommandHandler.sendCommandCorrection(sender, "  status", "Check if enderman removal is enabled");

            return true;
        }

        switch (args[0].toLowerCase()) {
            case "all":
                final int removedCount = this.plugin.getSpawnRemovalListener().removeAllEndermen();
                sender.sendMessage(Component.text("Removed ", NamedTextColor.GREEN)
                        .append(Component.text(removedCount, NamedTextColor.YELLOW))
                        .append(Component.text(" endermen from all loaded chunks.", NamedTextColor.GREEN))
                );
                this.plugin.logInfo("Admin " + sender.getName() + " removed " + removedCount + " endermen");
                break;

            case "toggle":
                final boolean currentStatus = this.plugin.getSpawnRemovalListener().isEndermanRemovalEnabled();
                this.plugin.getSpawnRemovalListener().setEndermanRemovalEnabled(!currentStatus);

                final String newStatus = !currentStatus ? "ENABLED" : "DISABLED";
                sender.sendMessage(Component.text("Enderman removal is now ", NamedTextColor.GREEN)
                        .append(Component.text(newStatus, NamedTextColor.YELLOW))
                        .append(Component.text(".", NamedTextColor.GREEN))
                );
                this.plugin.logInfo("Admin " + sender.getName() + " toggled enderman removal to " + newStatus);
                break;

            case "status":
                sender.sendMessage(Component.text("Enderman removal is currently: ", NamedTextColor.GRAY)
                        .append(this.plugin.getSpawnRemovalListener().isEndermanRemovalEnabled()
                                ? Component.text("ENABLED", NamedTextColor.GREEN)
                                : Component.text("DISABLED", NamedTextColor.RED)));
                break;

            default:
                sender.sendMessage(Component.text("Invalid action. Use 'all', 'toggle', or 'status'.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Toggle or trigger the creeper spawn prevention system.
     *
     * @return {@code true}
     */
    private boolean handleRemoveCreeperCommand(CommandSender sender, String[] args) {
        if (args.length == 0) {
            sender.sendMessage(Component.text("Usage: /pow admin removecreepers <all | toggle | status>", NamedTextColor.RED));
            CommandHandler.sendCommandCorrection(sender, "  all", "Remove all existing creepers from loaded chunks");
            CommandHandler.sendCommandCorrection(sender, "  toggle", "Toggle creeper spawn prevention on/off");
            CommandHandler.sendCommandCorrection(sender, "  status", "Check if creeper removal is enabled");

            return true;
        }

        switch (args[0].toLowerCase()) {
            case "all":
                final int removedCount = this.plugin.getSpawnRemovalListener().removeAllCreepers();
                sender.sendMessage(Component.text("Removed ", NamedTextColor.GREEN)
                        .append(Component.text(removedCount, NamedTextColor.YELLOW))
                        .append(Component.text(" creepers from all loaded chunks.", NamedTextColor.GREEN))
                );

                this.plugin.logInfo("Admin " + sender.getName() + " removed " + removedCount + " creepers");
                break;

            case "toggle":
                final boolean currentStatus = this.plugin.getSpawnRemovalListener().isCreeperRemovalEnabled();
                this.plugin.getSpawnRemovalListener().setCreeperRemovalEnabled(!currentStatus);

                final String newStatus = !currentStatus ? "ENABLED" : "DISABLED";
                sender.sendMessage(Component.text("Creeper removal is now ", NamedTextColor.GREEN)
                        .append(Component.text(newStatus, NamedTextColor.YELLOW))
                        .append(Component.text(".", NamedTextColor.GREEN))
                );

                this.plugin.logInfo("Admin " + sender.getName() + " toggled creeper removal to " + newStatus);
                break;

            case "status":
                final Component statusMessage = this.plugin.getSpawnRemovalListener().isCreeperRemovalEnabled()
                        ? Component.text("ENABLED", NamedTextColor.GREEN)
                        : Component.text("DISABLED", NamedTextColor.RED);
                sender.sendMessage(Component.text("Creeper removal is currently: ", NamedTextColor.GRAY)
                        .append(statusMessage));
                break;

            default:
                sender.sendMessage(Component.text("Invalid action. Use 'all', 'toggle', or 'status'.", NamedTextColor.RED));
        }

        return true;
    }

    /**
     * Give a player the default starting game items.
     *
     * @return {@code true}
     */
    private boolean handleSetupPlayerCommand(CommandSender sender, String[] args) {
        if (args.length != 1) {
            sender.sendMessage(Component.text("Usage: /pow admin setupplayer <playername>", NamedTextColor.RED));
            return true;
        }

        if (args[0].equalsIgnoreCase("@a")) {
            int playercount = 0;

            for (Player player : Bukkit.getOnlinePlayers()) {
                this.setupPlayer(player);
                playercount++;
            }

            sender.sendMessage(Component.text("Gave starter items to ", NamedTextColor.GREEN)
                    .append(Component.text(playercount, NamedTextColor.YELLOW))
                    .append(Component.text(" player" + (playercount == 1 ? "" : "s") + ".", NamedTextColor.GREEN))
            );

        } else {
            Player target = this.getPlayerFromParameter(sender, args[0]);

            if (target == null) {
                sender.sendMessage(Component.text("Player '" + args[0] + "' not found.", NamedTextColor.RED));
                return true;
            }

            // Reset the player
            final int[] itemReport = setupPlayer(target);

            sender.sendMessage(Component.text("Gave starter items to " + target.getName() + ". (" + itemReport[0] + " in inventory, " + itemReport[1] + " dropped)", NamedTextColor.GREEN));
        }

        return true;
    }

    /**
     * Give a player the default starting items.
     *
     * @param player the player being given their starting items.
     * @return A 2-element Integer array, where the first element is the number of items placed into the player's inventory, and the second element is the number of items that were dropped at the player's feet.
     */
    private int[] setupPlayer(Player player) {
        List<ItemStack> starterItems = new ArrayList<>();

        // The items players will start a game with
        starterItems.add(new ItemStack(Material.STONE_SWORD, 1));
        starterItems.add(new ItemStack(Material.STONE_PICKAXE, 1));
        starterItems.add(new ItemStack(Material.STONE_AXE, 1));
        starterItems.add(new ItemStack(Material.COOKED_CHICKEN, 4));
        starterItems.add(new ItemStack(Material.COOKED_SALMON, 4));
        starterItems.add(new ItemStack(Material.BREAD, 4));
        starterItems.add(new ItemStack(Material.BAKED_POTATO, 4));

        int itemsGiven = 0, itemsDropped = 0;

        for (ItemStack item : starterItems) {
            if (player.getInventory().firstEmpty() != -1) {
                player.getInventory().addItem(item);
                ++itemsGiven;

            } else {
                player.getWorld().dropItemNaturally(player.getLocation(), item);
                ++itemsDropped;
            }
        }

        if (itemsGiven > 0) {
            player.sendMessage(Component.text("You have received starter items. (" + itemsGiven + " items added to inventory)", NamedTextColor.GREEN));
        }

        if (itemsDropped > 0) {
            player.sendMessage(Component.text("Your inventory was full. " + itemsDropped + " items were dropped at your feet.", NamedTextColor.YELLOW));
        }

        return new int[]{itemsGiven, itemsDropped};
    }

    /**
     * Trigger the spawning of passive animals around the map.
     *
     * @return {@code true}
     */
    private boolean handleSpawnAnimalsCommand(CommandSender sender, String[] args) {
        sender.sendMessage(Component.text("Manually spawning passive animals across the world...", NamedTextColor.YELLOW));
        this.plugin.getPassiveMobSpawningManager().triggerSpawning();
        sender.sendMessage(Component.text("Passive mob spawning complete. Check console for spawn details.", NamedTextColor.GREEN));
        return true;
    }

    /**
     * Trigger a cure of all vampires at a provided stage or below.
     *
     * @return {@code true}
     */
    private boolean handleCureAllVampires(CommandSender sender, String[] args) {
        if (args.length < 1) {
            sender.sendMessage(Component.text("Usage: /pow admin cure-all-vampires <stage> <distance>", NamedTextColor.RED));
            return true;
        }

        final int maxStage = Integer.parseInt(args[0]);

        // Ensure the provided stage is a valid one
        if (maxStage < 1 || maxStage > 3) {
            sender.sendMessage(Component.text("Stage must be between 1 and 3.", NamedTextColor.RED));
            return true;
        }

        double distance = 0;

        // Ensure a valid distance was provided
        if (args.length >= 2) {
            distance = Double.parseDouble(args[1]);
        }

        int playercount = 0;
        final Location senderLoc = this.getSenderLocation(sender);
        List<Player> playersToCure = new ArrayList<>();

        if (senderLoc == null) {
            return true;
        }

        // Retrieve the players who will be cured
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (this.vampireManager.isVampire(player) && this.vampireManager.getVampireStage(player) <= maxStage && player.getGameMode() != GameMode.SPECTATOR) {
                if (args.length >= 2 && senderLoc.distanceSquared(player.getLocation()) > distance) continue;

                playersToCure.add(player);
                playercount++;
            }
        }

        // Force cure every listed player. This cure overrides all protections that would otherwise prevent a cure from happening, and does not use up a beacon.
        for (Player player : playersToCure) {
            this.plugin.getForcedCureChoiceManager().openChoiceGUI(null, player, null);
        }

        sender.sendMessage(Component.text(playercount + " vampire" + (playercount == 1 ? "" : "s") + " have been offered a choice: Return to Humanity... or death.", NamedTextColor.DARK_PURPLE));
        return true;
    }

    /**
     * Give an infinite night vision effect to the player.
     *
     * @param player the vampire gaining night vision.
     */
    private void applyVampireNightVision(Player player) {
        player.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, -1, 0, false, false, false));
    }

    /**
     * Create a message about the command in a help list for players to learn about.
     *
     * @param command the exact command that readers are learning about.
     * @param info the details of the command.
     * @return A {@code Component} in the format of "[YELLOW]<command>[GRAY] - <info>".
     */
    public static Component formatCommandInstruction(String command, String info) {
        return Component.text(command, NamedTextColor.YELLOW)
                .append(Component.text(" - " + info, NamedTextColor.GRAY));
    }

    /**
     * Create a message about the proper usage of a command when players trigger one wrong.
     *
     * @param command the exact command that readers are being corrected on.
     * @param info the details of the command.
     * @return A {@code Component} in the format of "[GRAY]<command>[DARK GRAY] - <info>".
     */
    public static Component formatCommandCorrection(String command, String info) {
        return Component.text(command, NamedTextColor.GRAY)
                .append(Component.text(" - " + info, NamedTextColor.DARK_GRAY));
    }

    /**
     * Send a message about the command in a help list for players to learn about.
     *
     * @param sender the player to send the help message to.
     * @param command the exact command that readers are learning about.
     * @param info the details of the command.
     */
    public static void sendCommandInstruction(CommandSender sender, String command, String info) {
        sender.sendMessage(formatCommandInstruction(command, info));
    }

    /**
     * Send a message about the proper usage of a command when players trigger one wrong.
     *
     * @param sender the player to send the informative message to.
     * @param command the exact command that readers inputted incorrectly.
     * @param info the details of the command.
     */
    public static void sendCommandCorrection(CommandSender sender, String command, String info) {
        sender.sendMessage(formatCommandCorrection(command, info));
    }

    /**
     * Retrieve a single player based on the argument passed in.
     *
     * @param sender a command triggering entity or block.
     * @param argument the player's name or a single-target @ command.<br/>
     *                 Supports @p, @r, and @s.
     * @return A player to be used by the command.
     */
    private Player getPlayerFromParameter(CommandSender sender, String argument) {
        Player target = null;

        // @p = Nearest, @r = Random, @s = Self
        if (argument.equalsIgnoreCase("@p")) {
            if (sender instanceof Player player) {
                target = player;

            } else {
                Location senderLoc = this.getSenderLocation(sender);

                if (senderLoc == null) {
                    return null;
                }

                // Find the closest player to the sender
                double nearestDistance = Double.MAX_VALUE, distance;

                for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
                    distance = senderLoc.distanceSquared(onlinePlayer.getLocation());

                    if (distance < nearestDistance) {
                        nearestDistance = distance;
                        target = onlinePlayer;
                    }
                }
            }
        } else if (argument.equalsIgnoreCase("@r")) {
            ArrayList<Player> allPlayers = new ArrayList<>(Bukkit.getOnlinePlayers());
            target = allPlayers.get(new Random().nextInt(allPlayers.size()));

        } else if (argument.equalsIgnoreCase("@s")) {
            if (sender instanceof Player player) {
                target = player;

            } else {
                sender.sendMessage(Component.text("Only players can use this command on themselves.", NamedTextColor.RED));
                return null;
            }
        } else {
            target = Bukkit.getPlayerExact(argument);
        }

        return target;
    }

    /**
     * Retrieve the location that a command is sent from.
     *
     * @return The {@code Location} of the command's source.
     */
    private Location getSenderLocation(CommandSender sender) {
        Location location;

        // Get the sending location
        if (sender instanceof Entity entity) {
            location = entity.getLocation();

        } else if (sender instanceof BlockCommandSender blockSender) {
            location = blockSender.getBlock().getLocation();

        } else {
            sender.sendMessage(Component.text("Could not determine the sender's location.", NamedTextColor.RED));
            return null;
        }

        return location;
    }
}
