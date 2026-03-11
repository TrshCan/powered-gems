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
 * Handles /pg (alias /poweredgems, /powerrings).
 *
 * <p>Subcommands (require {@code poweredgems.admin}):
 * <ul>
 *   <li>{@code /pg reload} — reload config and re-register recipes</li>
 *   <li>{@code /pg give <player> <ring_id> [amount]}</li>
 * </ul>
 */
@SuppressWarnings("UnstableApiUsage")
public class PgCommand implements BasicCommand {

    private static final MiniMessage MM     = MiniMessage.miniMessage();
    private static final String      PREFIX = "<gold>Power Rings <gray>» <white>";

    private final PowerRings plugin;

    public PgCommand(PowerRings plugin) {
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
    // /pg reload
    // -------------------------------------------------------------------------

    private void handleReload(CommandSender sender) {
        plugin.reloadPlugin();
        sender.sendMessage(MM.deserialize(PREFIX + "<green>Config and recipes reloaded!"));
    }

    // -------------------------------------------------------------------------
    // /pg give <player> <ring_id> [amount]
    // -------------------------------------------------------------------------

    private void handleGive(CommandSender sender, String[] args) {
        if (args.length < 3) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Usage: <white>/pg give <player> <ring_id> [amount]"));
            return;
        }

        Player target = Bukkit.getPlayer(args[1]);
        if (target == null) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Player not found: <white>" + args[1]));
            return;
        }

        String ringId = args[2];
        int    amount = 1;

        if (args.length >= 4) {
            try {
                amount = Math.max(1, Math.min(64, Integer.parseInt(args[3])));
            } catch (NumberFormatException e) {
                sender.sendMessage(MM.deserialize(PREFIX
                        + "<red>Invalid amount — must be a number between 1 and 64."));
                return;
            }
        }

        ItemStack ring = plugin.createRingItem(ringId, amount);
        if (ring == null) {
            sender.sendMessage(MM.deserialize(PREFIX
                    + "<red>Unknown ring ID: <white>" + ringId
                    + " <red>Valid IDs: <white>"
                    + String.join(", ", plugin.getRingIds())));
            return;
        }

        target.getInventory().addItem(ring);
        target.sendMessage(MM.deserialize(PREFIX + "<gold>Received ring!"));
        sender.sendMessage(MM.deserialize(PREFIX
                + "Gave <yellow>" + amount + "x <white>" + ringId
                + " <gray>to <yellow>" + target.getName()));
    }

    // -------------------------------------------------------------------------
    // Tab completion
    // -------------------------------------------------------------------------

    @Override
    public @NotNull Collection<String> suggest(
            @NotNull CommandSourceStack stack, @NotNull String[] args) {

        if (!stack.getSender().hasPermission("poweredgems.admin")) return List.of();

        // Guard: args is empty when player types /pg with nothing after it
        if (args.length == 0) return List.of("reload", "give");

        // /pg <sub>
        if (args.length == 1) return filterPrefix(List.of("reload", "give"), args[0]);

        if ("give".equalsIgnoreCase(args[0])) {
            // /pg give <player>
            if (args.length == 2) {
                return Bukkit.getOnlinePlayers().stream()
                        .map(Player::getName)
                        .filter(n -> n.toLowerCase().startsWith(args[1].toLowerCase()))
                        .toList();
            }
            // /pg give <player> <ring_id>
            if (args.length == 3) return filterPrefix(plugin.getRingIds(), args[2]);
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
                + "<yellow>Usage: <white>/pg reload <gray>| <white>/pg give <player> <ring_id> [amount]"));
    }
}
