package dev.poweredgems;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.List;

/**
 * Handles the /pg (alias /poweredgems) command.
 *
 * <p>Subcommands (all require {@code poweredgems.admin}):
 * <ul>
 *   <li>{@code /pg reload} — reload config.yml and re-register recipes</li>
 *   <li>{@code /pg give <player> <gem_id> [amount]} — give a configured gem</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class PgCommand implements BasicCommand {

    private static final MiniMessage MM     = MiniMessage.miniMessage();
    private static final String      PREFIX = "<gold>PoweredGems <gray>» <white>";

    private final PoweredGems plugin;

    public PgCommand(PoweredGems plugin) {
        this.plugin = plugin;
    }

    // -------------------------------------------------------------------------
    // Execute
    // -------------------------------------------------------------------------

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!sender.hasPermission("poweredgems.admin")) {
            sender.sendMessage(MM.deserialize(PREFIX + "<red>You don't have permission."));
            return;
        }

        if (args.length == 0) {
            sendUsage(sender);
            return;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> handleReload(sender);
            case "give"   -> handleGive(sender, args);
            default       -> sendUsage(sender);
        }
    }

    // -------------------------------------------------------------------------
    // Subcommand handlers
    // -------------------------------------------------------------------------

    private void handleReload(CommandSender sender) {
        plugin.reloadGems();
        sender.sendMessage(MM.deserialize(PREFIX + "<green>Config and Recipes reloaded!"));
    }

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Usage: <white>/pg give <player> <gem_id> [amount]"));
            return;
        }

        // Resolve target
        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Player not found: <white>" + args[1]));
            return;
        }

        String gemId = args[2];

        // Optional amount (1–64)
        int amount = 1;
        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException e) {
                sender.sendMessage(MM.deserialize(PREFIX
                        + "<red>Invalid amount. Must be a number between 1 and 64."));
                return;
            }
        }

        // Build item from config
        ItemStack gem = plugin.createGemItemFromConfig(gemId, amount);
        if (gem == null) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Unknown gem ID: <white>" + gemId
                    + "<red>. Check config.yml for valid gem keys."));
            return;
        }

        // Give item
        target.getInventory().addItem(gem);

        target.sendMessage(MM.deserialize(
                PREFIX + "<gold>Received gem!"));
        sender.sendMessage(MM.deserialize(
                PREFIX + "Gave <yellow>" + amount + "x <white>"
                        + gemId + " <gray>to <yellow>" + target.getName()));
    }

    // -------------------------------------------------------------------------
    // Tab completion
    // -------------------------------------------------------------------------

    @Override
    public @NotNull Collection<String> suggest(
            @NotNull CommandSourceStack stack, @NotNull String[] args) {

        if (!stack.getSender().hasPermission("poweredgems.admin")) return List.of();

        // /pg <subcommand>
        if (args.length == 1) {
            return filterPrefix(List.of("reload", "give"), args[0]);
        }

        if ("give".equalsIgnoreCase(args[0])) {
            // /pg give <player>
            if (args.length == 2) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(name -> name.toLowerCase().startsWith(args[1].toLowerCase()))
                        .toList();
            }
            // /pg give <player> <gem_id>
            if (args.length == 3) {
                return filterPrefix(plugin.getGemIds(), args[2]);
            }
        }

        return List.of();
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private List<String> filterPrefix(List<String> options, String partial) {
        String lower = partial.toLowerCase();
        return options.stream()
                .filter(o -> o.toLowerCase().startsWith(lower))
                .toList();
    }

    private void sendUsage(CommandSender sender) {
        sender.sendMessage(MM.deserialize(PREFIX
                + "<yellow>Subcommands: <white>reload <gray>| <white>give <player> <gem_id> [amount]"));
    }
}
