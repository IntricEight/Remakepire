package frostvein.sampires.remakepire.commands;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.command.defaults.BukkitCommand;
import org.bukkit.entity.Player;
import frostvein.sampires.remakepire.RemakepirePlugin;
import frostvein.sampires.remakepire.beacons.BeaconSite;

@SuppressWarnings("unchecked")
public class BrigadierCommands {
    private final RemakepirePlugin plugin;
    private final PowCommand powCommand;
    private final VampireCureCommand cureCommand;
    private final ForcedVampireCureCommand forcedCureCommand;
    private final SoulCureCommand soulCureCommand;
    private final SoulExpelCommand soulExpelCommand;
    public static final List<String> VAMPIRE_ABILITIES = Arrays.asList(
            "bat",
            "bloodties",
            "lunge",
            "vanish",
            "raiseundead",
            "stormcall",
            "beacontravel",
            "vision"
    );
    public static final List<String> TOME_ABILITIES = Arrays.asList(
            "blessing",
            "banishundead",
            "holyword",
            "enlightenedeye",
            "lanternthrash",
            "prayeroffaith",
            "rallyingcry",
            "shoulderbarge",
            "stopthebleeding",
            "turnundead",
            "uncannydirection",
            "unnaturalhaste",
            "wayoftheland",
            "wayofthelumberjack",
            "wayoftheprospector"
    );

    /**
     * Create an instance of the plugin's custom command hierarchy structure.
     *
     * @param plugin the host plugin object.
     */
    public BrigadierCommands(RemakepirePlugin plugin) {
        this.plugin = plugin;
        this.powCommand = new PowCommand(plugin);
        this.cureCommand = new VampireCureCommand(plugin);
        this.forcedCureCommand = new ForcedVampireCureCommand(plugin);
        this.soulCureCommand = new SoulCureCommand(plugin);
        this.soulExpelCommand = new SoulExpelCommand(plugin);
    }

    /**
     * Register all the custom plugin commands into the game's command registrar.
     */
    public void registerAll() {
        this.plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, (event) -> {
            Commands commands = event.registrar();
            this.registerPowCommand(commands);

            // Register the unique cure commands
            this.registerLatinCureCommand(commands);
            this.registerLatinForcedCureCommand(commands);
            this.registerSoulCommands(commands);

            this.plugin.logInfo("Remakepire - All Brigadier commands registered successfully!");
        });
    }

    /**
     * Build out the plugin command tree.
     *
     * @param commands The arguments passed to the command tree.
     */
    private void registerPowCommand(Commands commands) {
        commands.register(((LiteralArgumentBuilder) ( Commands.literal("pow").executes(ctx -> this.executePowCommand(ctx, "pow"))
                .then(Commands.literal("help").executes(ctx -> this.executePowCommand(ctx, "help"))))

                .then(this.buildVampireAbilitySubcommand())
                .then(this.buildTomeAbilitySubcommand())

                .then(Commands.literal("checklives").executes(ctx -> this.executePowCommand(ctx, "checklives"))
                        .then(Commands.argument("player", StringArgumentType.word())
                                .requires(source -> source.getSender().hasPermission("vampiresmp.admin"))
                                .suggests((ctx, builder) -> this.suggestOnlinePlayers(builder))
                                .executes(ctx -> {
                                    final String playerName = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "checklives", playerName);
                                })))

                .then(Commands.literal("beaconstatus").executes(ctx -> this.executePowCommand(ctx, "beaconstatus")))
                .then(Commands.literal("holysites").executes(ctx -> this.executePowCommand(ctx, "beaconstatus")))
                .then(Commands.literal("holy").executes(ctx -> this.executePowCommand(ctx, "beaconstatus")))

                .then(this.buildTextureSubcommand())
                .then(Commands.literal("texturepack").executes(ctx -> this.executePowCommand(ctx, "texture")))
                .then(Commands.literal("resourcepack").executes(ctx -> this.executePowCommand(ctx, "texture")))

                .then(Commands.literal("permadeath").executes(ctx -> this.executePowCommand(ctx, "permadeath"))
                        .then(Commands.literal("on").executes(ctx -> this.executePowCommand(ctx, "permadeath", "on")))
                        .then(Commands.literal("off").executes(ctx -> this.executePowCommand(ctx, "permadeath", "off")))
                        .then(Commands.literal("absolute").executes(ctx -> this.executePowCommand(ctx, "permadeath", "absolute"))))
                .then(Commands.literal("toggle-permadeath").executes(ctx -> this.executePowCommand(ctx, "permadeath"))
                        .then(Commands.literal("on").executes(ctx -> this.executePowCommand(ctx, "permadeath", "on")))
                        .then(Commands.literal("off").executes(ctx -> this.executePowCommand(ctx, "permadeath", "off")))
                        .then(Commands.literal("absolute").executes(ctx -> this.executePowCommand(ctx, "permadeath", "absolute"))))

                .then(Commands.literal("toggle-turning").executes(ctx -> this.executePowCommand(ctx, "toggle-turning")))
                .then(Commands.literal("turning").executes(ctx -> this.executePowCommand(ctx, "toggle-turning")))

                .then(Commands.literal("sendmessage").executes(ctx -> this.executePowCommand(ctx, "sendmessage")))
                .then(Commands.literal("sendpendingmessage").executes(ctx -> this.executePowCommand(ctx, "sendmessage")))

                .then(Commands.literal("reopen").executes(ctx -> this.executePowCommand(ctx, "reopen")))
                .then(Commands.literal("forcedcure-reopen").executes(ctx -> this.executePowCommand(ctx, "reopen")))

                .then(Commands.literal("stake-myself").executes(ctx -> this.executePowCommand(ctx, "stake-myself")))

                .then(Commands.literal("admin").requires(source -> source.getSender().hasPermission("vampiresmp.admin"))
                        .executes(ctx -> this.executePowCommand(ctx, "admin"))
                        .then(Commands.literal("help").executes(ctx -> this.executePowCommand(ctx, "admin", "help")))

                        .then(Commands.literal("init").executes(ctx -> this.executePowCommand(ctx, "admin", "init"))
                                .then(Commands.literal("cancel").executes(ctx -> this.executePowCommand(ctx, "admin", "init", "cancel"))))
                        .then(this.buildSessionSubcommand())
                        .then(this.buildVampireSubcommand())
                        .then(this.buildConfigSubcommand())
                        .then(this.buildBeaconSubcommand())

                        // Give two versions of each command to keep the original wording intact while providing a more consistent head command for them both
                        .then(this.buildVampireCooldownSubcommand("vampirecooldowns"))
                        .then(this.buildVampireCooldownSubcommand("cooldownvampires"))
                        .then(this.buildTomeCooldownSubcommand("resettomecooldowns"))
                        .then(this.buildTomeCooldownSubcommand("cooldownresettomes"))

                        .then(Commands.literal("make_incurable").executes(ctx -> this.executePowCommand(ctx, "admin", "make_incurable"))
                                .then(Commands.literal("@a").executes(ctx -> this.executePowCommand(ctx, "admin", "make_incurable", "@a")))
                                .then(Commands.literal("@p").executes(ctx -> this.executePowCommand(ctx, "admin", "make_incurable", "@p")))
                                .then(Commands.literal("@r").executes(ctx -> this.executePowCommand(ctx, "admin", "make_incurable", "@r")))
                                .then(Commands.literal("@s").executes(ctx -> this.executePowCommand(ctx, "admin", "make_incurable", "@s")))
                                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "admin", "make_incurable", player);
                                })))
                        .then(Commands.literal("cure-all-vampires").executes(ctx -> this.executePowCommand(ctx, "admin", "cure-all-vampires"))
                                .then(Commands.argument("stage", IntegerArgumentType.integer(1, 3)).executes(ctx -> {
                                    final int stage = IntegerArgumentType.getInteger(ctx, "stage");
                                    return this.executePowCommand(ctx, "admin", "cure-all-vampires", String.valueOf(stage));
                                })
                                        .then(Commands.argument("distance", DoubleArgumentType.doubleArg(0)).executes(ctx -> {
                                            final int stage = IntegerArgumentType.getInteger(ctx, "stage");
                                            final double distance = DoubleArgumentType.getDouble(ctx, "distance");
                                            return this.executePowCommand(ctx, "admin", "cure-all-vampires", String.valueOf(stage), String.valueOf(distance));
                                        }))))

                        .then(this.buildPlayerCountSubcommand())

                        .then(Commands.literal("break_warning").executes(ctx -> this.executePowCommand(ctx, "admin", "break_warning")))

                        .then(this.buildGiveTomeSubcommand())
                        .then(Commands.literal("select_tomes").executes(ctx -> {
                                    final String senderName = ctx.getSource().getSender().getName();
                                    return this.executePowCommand(ctx, "admin", "select_tomes", senderName);
                                })
                                .then(Commands.literal("@p").executes((ctx) -> this.executePowCommand(ctx, "admin", "select_tomes", "@p")))
                                .then(Commands.literal("@r").executes((ctx) -> this.executePowCommand(ctx, "admin", "select_tomes", "@r")))
                                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "admin", "select_tomes", player);
                                })))
                        .then(this.buildGiveCureBookSubcommand())
                        .then(Commands.literal("stash_cure_book").executes(ctx -> this.executePowCommand(ctx, "admin", "stash_cure_book"))
                                .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                                    final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                                    return this.executePowCommand(ctx, "admin", "stash_cure_book", String.valueOf(bookNum));
                                })
                                        .then(Commands.argument("x", IntegerArgumentType.integer())
                                                .then(Commands.argument("y", IntegerArgumentType.integer())
                                                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                                                .executes(ctx -> {
                                                                    final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                                                                    final int x = IntegerArgumentType.getInteger(ctx, "x");
                                                                    final int y = IntegerArgumentType.getInteger(ctx, "y");
                                                                    final int z = IntegerArgumentType.getInteger(ctx, "z");

                                                                    return this.executePowCommand(ctx, "admin", "stash_cure_book", String.valueOf(bookNum), String.valueOf(x), String.valueOf(y), String.valueOf(z));
                                                                }))))))
                        .then(Commands.literal("distributetomes").executes(ctx -> this.executePowCommand(ctx, "admin", "distributetomes")))

                        .then((Commands.literal("clearbloodmoonbuffs").executes(ctx -> this.executePowCommand(ctx, "admin", "clearbloodmoonbuffs"))
                                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "admin", "clearbloodmoonbuffs", "all"))))
                                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "admin", "clearbloodmoonbuffs", player);
                                })))
                        .then((Commands.literal("fixattributes").executes(ctx -> this.executePowCommand(ctx, "admin", "fixattributes")))
                                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "admin", "fixattributes", "all")))
                                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "admin", "fixattributes", player);
                                })))
                        .then(Commands.literal("setupplayer").executes(ctx -> this.executePowCommand(ctx, "admin", "setupplayer"))
                                .then(Commands.literal("@a").executes(ctx -> this.executePowCommand(ctx, "admin", "setupplayer", "@a")))
                                .then(Commands.literal("@p").executes(ctx -> this.executePowCommand(ctx, "admin", "setupplayer", "@p")))
                                .then(Commands.literal("@r").executes(ctx -> this.executePowCommand(ctx, "admin", "setupplayer", "@r")))
                                .then(Commands.literal("@s").executes(ctx -> this.executePowCommand(ctx, "admin", "setupplayer", "@s")))
                                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    return this.executePowCommand(ctx, "admin", "setupplayer", player);
                                })))
                        .then(this.buildResetPlayerSubcommand())

                        .then((Commands.literal("removeendermen").executes(ctx -> this.executePowCommand(ctx, "admin", "removeendermen"))
                                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "admin", "removeendermen", "all"))))
                                .then(Commands.literal("toggle").executes(ctx -> this.executePowCommand(ctx, "admin", "removeendermen", "toggle")))
                                .then(Commands.literal("status").executes(ctx -> this.executePowCommand(ctx, "admin", "removeendermen", "status"))))
                        .then((Commands.literal("removecreepers").executes(ctx -> this.executePowCommand(ctx, "admin", "removecreepers"))
                                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "admin", "removecreepers", "all"))))
                                .then(Commands.literal("toggle").executes(ctx -> this.executePowCommand(ctx, "admin", "removecreepers", "toggle")))
                                .then(Commands.literal("status").executes(ctx -> this.executePowCommand(ctx, "admin", "removecreepers", "status"))))

                        .then(Commands.literal("spawnanimals").executes(ctx -> this.executePowCommand(ctx, "admin", "spawnanimals")))

                        .then(Commands.literal("addtomechest").executes(ctx -> this.executePowCommand(ctx, "admin", "addtomechest")))
                        .then(Commands.literal("removetomechest").executes(ctx -> this.executePowCommand(ctx, "admin", "removetomechest")))
                        .then(Commands.literal("listtomechests").executes(ctx -> this.executePowCommand(ctx, "admin", "listtomechests")))

                        .then((Commands.literal("set_vampire_spawn").executes(ctx -> this.executePowCommand(ctx, "admin", "set_vampire_spawn")))
                                .then(Commands.argument("x", IntegerArgumentType.integer())
                                        .then(Commands.argument("y", IntegerArgumentType.integer())
                                                .then(Commands.argument("z", IntegerArgumentType.integer()).executes(ctx -> {
                                                    final int x = IntegerArgumentType.getInteger(ctx, "x");
                                                    final int y = IntegerArgumentType.getInteger(ctx, "y");
                                                    final int z = IntegerArgumentType.getInteger(ctx, "z");

                                                    return this.executePowCommand(ctx, "admin", "set_vampire_spawn", String.valueOf(x), String.valueOf(y), String.valueOf(z));
                                                }))))
                        )
                ).executes(ctx -> this.executePowCommand(ctx, "help"))).build(), "VampireSMP main command", List.of("vampiresmp", "vsmp"));
    }

    /**
     * Build out the vampire ability command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildVampireAbilitySubcommand() {
        return Commands.literal("vability").executes(ctx -> this.executePowCommand(ctx, "vability"))
                .then(Commands.literal("list").executes(ctx -> this.executePowCommand(ctx, "vability", "list")))
                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "vability", "all")))
                .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestVampireAbilities(builder)).executes((ctx) -> {
                    final String ability = StringArgumentType.getString(ctx, "ability");
                    return this.executePowCommand(ctx, "vability", ability);
                }));
    }

    /**
     * Build out the tome ability command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildTomeAbilitySubcommand() {
        return Commands.literal("tome").executes(ctx -> this.executePowCommand(ctx, "tome"))
                .then(Commands.literal("list").executes(ctx -> this.executePowCommand(ctx, "tome", "list")))
                .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestTomeAbilities(ctx, builder)).executes((ctx) -> {
                    final String ability = StringArgumentType.getString(ctx, "ability");
                    return this.executePowCommand(ctx, "tome", ability);
                }));
    }

    /**
     * Build out the command subtree for manually applying a plugin texture pack.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildTextureSubcommand() {
        return Commands.literal("texture").executes(ctx -> this.executePowCommand(ctx, "texture"))
                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "texture", "all")))
                .then(Commands.literal("force").executes(ctx -> this.executePowCommand(ctx, "texture", "force")))
                .then(Commands.literal("vampire").executes(ctx -> this.executePowCommand(ctx, "texture", "vampire")))
                .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "texture", "human")));
    }

    /**
     * Build out the session status command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildSessionSubcommand() {
        return Commands.literal("session").executes(ctx -> this.executePowCommand(ctx, "admin", "session"))
                .then(Commands.literal("prime").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "prime")))
                .then(Commands.literal("building").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "building")))
                .then(Commands.literal("start").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "start")))
                .then(Commands.literal("pause").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "pause")))
                .then(Commands.literal("resume").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "resume")))
                .then(Commands.literal("end").executes(ctx -> this.executePowCommand(ctx, "admin", "session", "end")));
    }

    /**
     * Build out the vampire state command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildVampireSubcommand() {
        return Commands.literal("vampire").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire"))
                .then(Commands.literal("@a")
                        .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "human")))

                        .then(Commands.literal("1").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "1")))
                        .then(Commands.literal("2").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "2")))
                        .then(Commands.literal("3").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "3")))

                        .then(Commands.literal("clearcap").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "clearcap")))
                        .then(Commands.literal("clearban").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@a", "clearban"))))
                .then(Commands.literal("@p")
                        .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "human")))

                        .then(Commands.literal("1").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "1")))
                        .then(Commands.literal("2").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "2")))
                        .then(Commands.literal("3").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "3")))

                        .then((Commands.literal("turn").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "turn")))
                                .then(Commands.argument("turner", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String turner = StringArgumentType.getString(ctx, "turner");
                                    return this.executePowCommand(ctx, "admin", "vampire", "@p", "turn", turner);
                                })))

                        .then(Commands.literal("clearcap").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "clearcap")))
                        .then(Commands.literal("clearban").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@p", "clearban"))))
                .then(Commands.literal("@r")
                        .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "human")))

                        .then(Commands.literal("1").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "1")))
                        .then(Commands.literal("2").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "2")))
                        .then(Commands.literal("3").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "3")))

                        .then((Commands.literal("turn").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "turn")))
                                .then(Commands.argument("turner", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String turner = StringArgumentType.getString(ctx, "turner");
                                    return this.executePowCommand(ctx, "admin", "vampire", "@r", "turn", turner);
                                })))

                        .then(Commands.literal("clearcap").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "clearcap")))
                        .then(Commands.literal("clearban").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@r", "clearban"))))
                .then(Commands.literal("@s")
                        .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "human")))

                        .then(Commands.literal("1").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "1")))
                        .then(Commands.literal("2").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "2")))
                        .then(Commands.literal("3").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "3")))

                        .then((Commands.literal("turn").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "turn")))
                                .then(Commands.argument("turner", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String turner = StringArgumentType.getString(ctx, "turner");
                                    return this.executePowCommand(ctx, "admin", "vampire", "@s", "turn", turner);
                                })))

                        .then(Commands.literal("clearcap").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "clearcap")))
                        .then(Commands.literal("clearban").executes(ctx -> this.executePowCommand(ctx, "admin", "vampire", "@s", "clearban"))))
                .then((Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder))
                        .then(Commands.literal("human").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "human");
                        })))

                        .then(Commands.literal("1").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "1");
                        }))
                        .then(Commands.literal("2").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "2");
                        }))
                        .then(Commands.literal("3").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "3");
                        }))

                        .then((Commands.literal("turn").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "turn");
                        }))
                                .then(Commands.argument("turner", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    final String turner = StringArgumentType.getString(ctx, "turner");
                                    return this.executePowCommand(ctx, "admin", "vampire", player, "turn", turner);
                                })))

                        .then(Commands.literal("clearcap").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "clearcap");
                        }))
                        .then(Commands.literal("clearban").executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampire", player, "clearban");
                        })));
    }

    /**
     * Build out the in-game config control options command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildConfigSubcommand() {
        return Commands.literal("config").executes(ctx -> this.executePowCommand(ctx, "admin", "config"))
                .then(Commands.literal("help").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "help")))

                .then(Commands.literal("alert_on_quit").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "alert_on_quit"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "alert_on_quit", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "alert_on_quit", "false")))
                )

                .then(Commands.literal("holy_water_cap").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "holy_water_cap"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "holy_water_cap", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "holy_water_cap", "false")))
                )

                .then(Commands.literal("tome_cap").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "tome_cap"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "tome_cap", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "tome_cap", "false")))
                )

                .then(Commands.literal("vampire_level_cap").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "vampire_level_cap"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "vampire_level_cap", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "vampire_level_cap", "false")))
                )

                .then(Commands.literal("new_vampire_tracking").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "new_vampire_tracking"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "new_vampire_tracking", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "new_vampire_tracking", "false")))
                )

                .then(Commands.literal("sun_through_glass").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "sun_through_glass"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "sun_through_glass", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "sun_through_glass", "false")))
                )

                .then(Commands.literal("allow_vampire_mounts").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "allow_vampire_mounts"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "allow_vampire_mounts", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "allow_vampire_mounts", "false")))
                )

                .then(Commands.literal("restrict_known_vampires").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "restrict_known_vampires"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "restrict_known_vampires", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "restrict_known_vampires", "false")))
                )

                .then(Commands.literal("vampire_health_check").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "vampire_health_check"))
                        .then(Commands.argument("ticks", IntegerArgumentType.integer(1, 1000)).executes((ctx) -> {
                            final int ticks = IntegerArgumentType.getInteger(ctx, "ticks");
                            return this.executePowCommand(ctx, "admin", "config", "vampire_health_check", String.valueOf(ticks));
                        })))

                .then(Commands.literal("damage_suppression").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "damage_suppression"))
                        .then(Commands.argument("percentage", IntegerArgumentType.integer(0, 100)).executes((ctx) -> {
                            final int percentage = IntegerArgumentType.getInteger(ctx, "percentage");
                            return this.executePowCommand(ctx, "admin", "config", "damage_suppression", String.valueOf(percentage));
                        })))

                .then(Commands.literal("cure_requires_dead_sire").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_dead_sire"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_dead_sire", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_dead_sire", "false")))
                )

                .then(Commands.literal("cure_requires_daylight").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_daylight"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_daylight", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_requires_daylight", "false")))
                )

                .then(Commands.literal("cure_book_spawning").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_book_spawning"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_book_spawning", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "cure_book_spawning", "false")))
                )

                .then(Commands.literal("enable_npc_mobs").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "enable_npc_mobs"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "enable_npc_mobs", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "enable_npc_mobs", "false")))
                )

                .then(Commands.literal("breeding_out_of_session").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "breeding_out_of_session"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "breeding_out_of_session", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "breeding_out_of_session", "false")))
                )

                .then(Commands.literal("stake_permadeath_stage").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "stake_permadeath_stage"))
                        .then(Commands.literal("1").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "stake_permadeath_stage", "1")))
                        .then(Commands.literal("2").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "stake_permadeath_stage", "2")))
                        .then(Commands.literal("3").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "stake_permadeath_stage", "3")))
                )

                .then(Commands.literal("human_life_limit").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "human_life_limit"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "human_life_limit", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "human_life_limit", "false")))
                )

                .then(Commands.literal("one_human_left").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "one_human_left"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "one_human_left", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "one_human_left", "false")))
                )

                .then(Commands.literal("border_active").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "border_active"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "border_active", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "config", "border_active", "false")))
                );
    }

    /**
     * Build out the beacon state command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildBeaconSubcommand() {
        return Commands.literal("beacon").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon"))
                .then(Commands.literal("add")
                        .then((Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "add", name);
                        }))
                                .then(Commands.argument("radius", IntegerArgumentType.integer(1, 100)).executes(ctx -> {
                                    final String name = StringArgumentType.getString(ctx, "name");
                                    final int radius = IntegerArgumentType.getInteger(ctx, "radius");
                                    return this.executePowCommand(ctx, "admin", "beacon", "add", name, String.valueOf(radius));
                                }))))
                .then(Commands.literal("remove")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "remove", name);
                        })))
                .then(Commands.literal("list").executes((ctx) -> this.executePowCommand(ctx, "admin", "beacon", "list")))

                .then(Commands.literal("info")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "info", name);
                        })))
                .then(Commands.literal("stats").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "stats")))

                .then(Commands.literal("reload").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "reload")))
                .then(Commands.literal("validate").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "validate")))

                .then(Commands.literal("holy")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "holy", name);
                        })))
                .then(Commands.literal("desecrated")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "desecrated", name);
                        })))
                .then(Commands.literal("corrupted")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "corrupted", name);
                        })))
                .then(Commands.literal("neutral")
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "neutral", name);
                        })))

                .then(Commands.literal("fix").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "fix")))
                .then(Commands.literal("refresh").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "refresh")))
                .then(Commands.literal("cleanup").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "cleanup")))

                .then(Commands.literal("clearcooldowns").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "clearcooldowns")))
                .then((Commands.literal("debug").executes(ctx -> this.executePowCommand(ctx, "admin", "beacon", "debug")))
                        .then(Commands.argument("name", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestBeaconNames(builder)).executes((ctx) -> {
                            final String name = StringArgumentType.getString(ctx, "name");
                            return this.executePowCommand(ctx, "admin", "beacon", "debug", name);
                        })));
    }

    /**
     * Build out the vampire ability cooldowns command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildVampireCooldownSubcommand(final String commandName) {
        return Commands.literal(commandName).executes(ctx -> this.executePowCommand(ctx, "admin", "vampirecooldowns"))
                .then((Commands.literal("reset").executes(ctx -> this.executePowCommand(ctx, "admin", "vampirecooldowns", "reset")))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampirecooldowns", "reset", player);
                        })))
                .then((Commands.literal("clear").executes(ctx -> this.executePowCommand(ctx, "admin", "vampirecooldowns", "clear")))
                        .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            return this.executePowCommand(ctx, "admin", "vampirecooldowns", "clear", player);
                        })));
    }

    /**
     * Build out the tome ability cooldowns command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildTomeCooldownSubcommand(final String commandName) {
        return Commands.literal(commandName).executes(ctx -> this.executePowCommand(ctx, "admin", "resettomecooldowns"))
                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                    final String player = StringArgumentType.getString(ctx, "player");
                    return this.executePowCommand(ctx, "admin", "resettomecooldowns", player);
                }));
    }

    /**
     * Build out the give tome book command subtree
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildGiveTomeSubcommand() {
        return Commands.literal("givetome").executes(ctx -> this.executePowCommand(ctx, "admin", "givetome"))
                .then(Commands.literal("@a")
                        .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestAllTomeAbilities(builder)).executes((ctx) -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@a", ability);
                                })
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    final int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@a", ability, String.valueOf(amount));
                                }))))
                .then(Commands.literal("@p")
                        .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestAllTomeAbilities(builder)).executes((ctx) -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@p", ability);
                                })
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    final int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@p", ability, String.valueOf(amount));
                                }))))
                .then(Commands.literal("@r")
                        .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestAllTomeAbilities(builder)).executes((ctx) -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@r", ability);
                                })
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    final int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@r", ability, String.valueOf(amount));
                                }))))
                .then(Commands.literal("@s")
                        .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestAllTomeAbilities(builder)).executes((ctx) -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@s", ability);
                                })
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    final int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    return this.executePowCommand(ctx, "admin", "givetome", "@s", ability, String.valueOf(amount));
                                }))))
                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder))
                        .then(Commands.argument("ability", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestAllTomeAbilities(builder)).executes((ctx) -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    return this.executePowCommand(ctx, "admin", "givetome", player, ability);
                                })
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64)).executes(ctx -> {
                                    final String player = StringArgumentType.getString(ctx, "player");
                                    final String ability = StringArgumentType.getString(ctx, "ability");
                                    final int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    return this.executePowCommand(ctx, "admin", "givetome", player, ability, String.valueOf(amount));
                                }))));
    }

    /**
     * Build out the give cure book command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildGiveCureBookSubcommand() {
        return Commands.literal("give_cure_book").executes(ctx -> this.executePowCommand(ctx, "admin", "give_cure_book"))
                .then(Commands.literal("@a")
                        .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                            return this.executePowCommand(ctx, "admin", "give_cure_book", "@a", String.valueOf(bookNum));
                        })))
                .then(Commands.literal("@p")
                        .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                            return this.executePowCommand(ctx, "admin", "give_cure_book", "@p", String.valueOf(bookNum));
                        })))
                .then(Commands.literal("@r")
                        .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                            return this.executePowCommand(ctx, "admin", "give_cure_book", "@r", String.valueOf(bookNum));
                        })))
                .then(Commands.literal("@s")
                        .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                            return this.executePowCommand(ctx, "admin", "give_cure_book", "@s", String.valueOf(bookNum));
                        })))
                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder))
                        .then(Commands.argument("book_number", IntegerArgumentType.integer(1, 4)).executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            final int bookNum = IntegerArgumentType.getInteger(ctx, "book_number");
                            return this.executePowCommand(ctx, "admin", "give_cure_book", player, String.valueOf(bookNum));
                        })));
    }

    /**
     * Build out the player count command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildPlayerCountSubcommand() {
        return Commands.literal("playercount").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount"))
                .then(Commands.literal("all").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "all"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "all", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "all", "false")))
                )
                .then(Commands.literal("human").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "human"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "human", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "human", "false")))
                )
                .then(Commands.literal("vampire").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "vampire"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "vampire", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "vampire", "false")))
                )
                .then(Commands.literal("canCure").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canCure"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canCure", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canCure", "false")))
                )
                .then(Commands.literal("canForceCure").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canForceCure"))
                        .then(Commands.literal("true").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canForceCure", "true")))
                        .then(Commands.literal("false").executes(ctx -> this.executePowCommand(ctx, "admin", "playercount", "canForceCure", "false")))
                );
    }

    /**
     * Build out the give cure book command subtree.
     */
    private LiteralArgumentBuilder<CommandSourceStack> buildResetPlayerSubcommand() {
        return Commands.literal("resetplayer").executes(ctx -> this.executePowCommand(ctx, "admin", "resetplayer"))
                .then(Commands.literal("@a").executes(ctx -> this.executePowCommand(ctx, "admin", "resetplayer", "@a"))
                        .then(Commands.argument("clearInventory", BoolArgumentType.bool()).executes(ctx -> {
                            final boolean clearInv = BoolArgumentType.getBool(ctx, "clearInventory");
                            return this.executePowCommand(ctx, "admin", "resetplayer", "@a", String.valueOf(clearInv));
                        })))
                .then(Commands.literal("@p").executes(ctx -> this.executePowCommand(ctx, "admin", "resetplayer", "@p"))
                        .then(Commands.argument("clearInventory", BoolArgumentType.bool()).executes(ctx -> {
                            final boolean clearInv = BoolArgumentType.getBool(ctx, "clearInventory");
                            return this.executePowCommand(ctx, "admin", "resetplayer", "@p", String.valueOf(clearInv));
                        })))
                .then(Commands.literal("@r").executes(ctx -> this.executePowCommand(ctx, "admin", "resetplayer", "@r"))
                        .then(Commands.argument("clearInventory", BoolArgumentType.bool()).executes(ctx -> {
                            final boolean clearInv = BoolArgumentType.getBool(ctx, "clearInventory");
                            return this.executePowCommand(ctx, "admin", "resetplayer", "@r", String.valueOf(clearInv));
                        })))
                .then(Commands.literal("@s").executes(ctx -> this.executePowCommand(ctx, "admin", "resetplayer", "@s"))
                        .then(Commands.argument("clearInventory", BoolArgumentType.bool()).executes(ctx -> {
                            final boolean clearInv = BoolArgumentType.getBool(ctx, "clearInventory");
                            return this.executePowCommand(ctx, "admin", "resetplayer", "@s", String.valueOf(clearInv));
                        })))
                .then((Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                    final String player = StringArgumentType.getString(ctx, "player");
                    return this.executePowCommand(ctx, "admin", "resetplayer", player);
                }))
                        .then(Commands.argument("clearInventory", BoolArgumentType.bool()).executes(ctx -> {
                            final String player = StringArgumentType.getString(ctx, "player");
                            final boolean clearInv = BoolArgumentType.getBool(ctx, "clearInventory");
                            return this.executePowCommand(ctx, "admin", "resetplayer", player, String.valueOf(clearInv));
                        })));
    }


    /**
     * Build out the voluntary cure command subtree.
     */
    private void registerLatinCureCommand(Commands commands) {
        commands.register((Commands.literal("eka-aurboda-pomuria-sundavr").executes(ctx -> {
            CommandSender sender = (ctx.getSource()).getSender();
            this.cureCommand.onCommand(sender, null, "voluntate-mea-hoc-nefandum-vinculum-abicio", new String[0]);
            return 1;
        })).build(), "Cure yourself from vampirism");
    }

    /**
     * Build out the forced cure command subtree.
     */
    private void registerLatinForcedCureCommand(Commands commands) {
        commands.register((Commands.literal("losna-onr-grathr-orono-deyja")
                .then(Commands.argument("player", StringArgumentType.word()).suggests((ctx, builder) -> this.suggestOnlinePlayers(builder)).executes((ctx) -> {
                    CommandSender sender = (ctx.getSource()).getSender();
                    final String playerName = StringArgumentType.getString(ctx, "player");
                    this.forcedCureCommand.onCommand(sender, null, "hoc-vinculum-tibi-dirumpo-mala-creatura", new String[]{playerName});
                    return 1;
                }))).build(), "Force a vampire back to humanity");
    }

    /**
     * Build out the soul interaction command subtrees.
     */
    private void registerSoulCommands(Commands commands) {
        commands.register((Commands.literal("unin-dauth-waise-heill-abr-onr-sundavr").executes(ctx -> {
            CommandSender sender = (ctx.getSource()).getSender();
            this.soulCureCommand.onCommand(sender, null, "cleanse-soul", new String[0]);
            return 1;
        })).build(), "Cleanse a soul from vampiric corruption");

        commands.register((Commands.literal("pomuria-eldunari-vaetna-fra-eka").executes(ctx -> {
            CommandSender sender = (ctx.getSource()).getSender();
            this.soulExpelCommand.onCommand(sender, null, "expel-soul", new String[0]);
            return 1;
        })).build(), "Remove your soul from yourself");
    }

    /**
     * Reformat the provided command into Bukkit's preferred command  style.
     */
    private int executePowCommand(CommandContext<CommandSourceStack> ctx, String... args) {
        CommandSender sender = (ctx.getSource()).getSender();

        Command dummyCommand = new BukkitCommand("pow") {
            public boolean execute(CommandSender sender, String commandLabel, String[] args) {
                return false;
            }
        };

        this.powCommand.onCommand(sender, dummyCommand, "pow", args);
        return 1;
    }

    /**
     * Assist in retrieving a list of online players to autofill relevant command arguments.
     */
    private CompletableFuture<Suggestions> suggestOnlinePlayers(SuggestionsBuilder builder) {
        final String remaining = builder.getRemainingLowerCase();

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getName().toLowerCase().startsWith(remaining)) {
                builder.suggest(player.getName());
            }
        }

        return builder.buildFuture();
    }

    /**
     * Assist in retrieving a list of all vampire ability command names to autofill relevant command arguments.
     */
    private CompletableFuture<Suggestions> suggestVampireAbilities(SuggestionsBuilder builder) {
        final String remaining = builder.getRemainingLowerCase();

        for (String ability : VAMPIRE_ABILITIES) {
            if (ability.startsWith(remaining)) {
                builder.suggest(ability);
            }
        }

        return builder.buildFuture();
    }

    /**
     * Assist in retrieving a list of owned tome ability command names to autofill relevant command arguments.
     */
    private CompletableFuture<Suggestions> suggestTomeAbilities(CommandContext<CommandSourceStack> ctx, SuggestionsBuilder builder) {
        final String remaining = builder.getRemainingLowerCase();
        CommandSender sender = (ctx.getSource()).getSender();

        if (sender instanceof Player player) {
            for (String ability : this.plugin.getTomeManager().getPlayerAbilities(player)) {
                if (ability.toLowerCase().startsWith(remaining)) {
                    builder.suggest(ability);
                }
            }
        }

        return builder.buildFuture();
    }

    /**
     * Assist in retrieving a list of all tome ability command names to autofill relevant command arguments.
     */
    private CompletableFuture<Suggestions> suggestAllTomeAbilities(SuggestionsBuilder builder) {
        final String remaining = builder.getRemainingLowerCase();

        for (String ability : TOME_ABILITIES) {
            if (ability.startsWith(remaining)) {
                builder.suggest(ability);
            }
        }

        return builder.buildFuture();
    }

    /**
     * Assist in retrieving a list of beacon names to autofill relevant command arguments.
     */
    private CompletableFuture<Suggestions> suggestBeaconNames(SuggestionsBuilder builder) {
        final String remaining = builder.getRemainingLowerCase();

        for (BeaconSite beacon : this.plugin.getBeaconManager().getAllBeacons()) {
            if (beacon.getName().toLowerCase().startsWith(remaining)) {
                builder.suggest(beacon.getName());
            }
        }

        return builder.buildFuture();
    }
}
