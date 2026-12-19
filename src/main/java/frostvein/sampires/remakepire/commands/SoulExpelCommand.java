package frostvein.sampires.remakepire.commands;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.GameMode;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import frostvein.sampires.remakepire.RemakepirePlugin;

public class SoulExpelCommand implements CommandExecutor {
    private final RemakepirePlugin plugin;
    private final NamespacedKey SOUL_KEY;

    /**
     * Create an instance of the plugin's permadeath setting command handler.
     *
     * @param plugin the host plugin object.
     */
    public SoulExpelCommand(RemakepirePlugin plugin) {
        this.plugin = plugin;
        SOUL_KEY = new NamespacedKey(plugin, "player_soul");
    }

    /**
     * Handle the command execution of expelling your soul.
     *
     * @return {@code true} if the command didn't trigger a fatal error.
     */
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Component.text("This command can only be used by players.", NamedTextColor.RED));
            return true;

        } else if (player.getGameMode() == GameMode.SPECTATOR) {
            player.sendMessage(Component.text("Spectators cannot create or expel their soul.", NamedTextColor.RED));
            return true;

        } else if (player.getScoreboardTags().contains("SoulTaken")) {
            player.sendMessage(Component.text("Your soul has already been separated from you.", NamedTextColor.RED));
            return true;
        }


        // Require the player to have an empty hand and at least 10 hit points (5 hearts) remaining
        // Apply blindness and slowness to the player for 10 seconds, and weakness 1 for 5 minutes
        // Create a soul item attached to the player
        // Apply the Border Forbidden tag and a SoulTaken tag




        // Determine the soul's material
        final Material material = this.plugin.getVampireManager().isVampire(player) ? Material.HEART_OF_THE_SEA : Material.NETHER_STAR;

        // Create and name the soul
        ItemStack soul = new ItemStack(material);
        ItemMeta meta = soul.getItemMeta();

        meta.setDisplayName(player.getName() + "'s soul");
        meta.getPersistentDataContainer().set(SOUL_KEY, PersistentDataType.BYTE, (byte) 1);
        soul.setItemMeta(meta);



        return true;
    }
}
