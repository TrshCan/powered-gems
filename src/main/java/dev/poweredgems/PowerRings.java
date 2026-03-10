package dev.poweredgems;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public final class PowerRings extends JavaPlugin implements Listener {

    static final MiniMessage MM     = MiniMessage.miniMessage();
    static final String      PREFIX = "<gold>Power Rings <gray>» <white>";

    /** PDC key stamped onto ring ItemStacks to identify their type. */
    private NamespacedKey ringTypeKey;
    /** PDC key stored on a Player (as a Long ms timestamp) for Speed Ring cooldown. */
    private NamespacedKey speedCooldownKey;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void onLoad() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                "pg",
                "Power Rings command",
                List.of("poweredgems", "powerrings"),
                new PgCommand(this)
            )
        );
    }

    @Override
    public void onEnable() {
        getLogger().info("Power Rings enabling...");

        ringTypeKey      = new NamespacedKey(this, "ring_type");
        speedCooldownKey = new NamespacedKey(this, "speed_ring_cooldown");

        registerRecipes();
        getServer().getPluginManager().registerEvents(this, this);

        // Passive ring effect scan every 4 seconds (80 ticks)
        new BukkitRunnable() {
            @Override public void run() { applyPassiveEffects(); }
        }.runTaskTimer(this, 0L, 80L);

        getLogger().info("Power Rings enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Power Rings disabled.");
    }

    // -------------------------------------------------------------------------
    // Item factories
    // -------------------------------------------------------------------------

    /**
     * Enchanted Diamond Block — the core crafting ingredient for all rings.
     * Gold name, glint override for the glow effect (no enchantment hack needed).
     */
    public ItemStack createEnchantedDiamondBlock() {
        ItemStack item = new ItemStack(Material.DIAMOND_BLOCK);
        ItemMeta  meta = item.getItemMeta();

        meta.displayName(
            Component.text("Enchanted Diamond Block")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("A core ingredient for Power Rings")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        // Modern 1.21 API — forces the enchantment glint without adding an enchant
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "enchanted_diamond_block");

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Ruby Silver Ring — Speed II passive, Speed IV active (60 s cooldown).
     *
     * <p><b>Name is plain white with no color component.</b> The resource pack's
     * {@code items/redstone.json} selects the ring model by matching the literal
     * string {@code "Ruby Silver Ring"} against {@code minecraft:custom_name}.
     * Any color or style decoration would break the match.
     */
    public ItemStack createRubySilverRing(int amount) {
        ItemStack item = new ItemStack(Material.REDSTONE, amount);
        ItemMeta  meta = item.getItemMeta();

        // Plain text — no color, italic suppressed
        meta.displayName(
            Component.text("Ruby Silver Ring")
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Passive: Speed II")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false),
            Component.text("Right-click: Speed IV (60s cooldown)")
                .color(NamedTextColor.YELLOW)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "ruby_silver_ring");

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Ruby Golden Ring — Resistance I passive.
     *
     * <p><b>Name is plain white with no color component</b> for resource pack
     * model selection (see {@link #createRubySilverRing}).
     */
    public ItemStack createRubyGoldenRing(int amount) {
        ItemStack item = new ItemStack(Material.REDSTONE, amount);
        ItemMeta  meta = item.getItemMeta();

        meta.displayName(
            Component.text("Ruby Golden Ring")
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Passive: Resistance I")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "ruby_golden_ring");

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Factory dispatch used by {@link PgCommand}.
     *
     * @param ringId  the PDC type key (e.g. {@code "ruby_silver_ring"})
     * @param amount  stack size 1–64
     * @return the constructed item, or {@code null} if {@code ringId} is unknown
     */
    public @Nullable ItemStack createRingItem(String ringId, int amount) {
        return switch (ringId) {
            case "ruby_silver_ring"        -> createRubySilverRing(amount);
            case "ruby_golden_ring"        -> createRubyGoldenRing(amount);
            case "enchanted_diamond_block" -> {
                ItemStack edb = createEnchantedDiamondBlock();
                edb.setAmount(amount);
                yield edb;
            }
            default -> null;
        };
    }

    /** Returns all ring/ingredient IDs this plugin provides (for tab-completion). */
    public List<String> getRingIds() {
        return List.of("ruby_silver_ring", "ruby_golden_ring", "enchanted_diamond_block");
    }

    // -------------------------------------------------------------------------
    // Recipe registration
    // -------------------------------------------------------------------------

    private void registerRecipes() {
        ItemStack edb       = createEnchantedDiamondBlock();
        // ExactChoice enforces that ONLY an Enchanted Diamond Block (with matching PDC)
        // can be used as the 'E' ingredient — plain Diamond Blocks won't work.
        RecipeChoice edbChoice = new RecipeChoice.ExactChoice(edb);

        // ── Enchanted Diamond Block: 9 × DIAMOND_BLOCK ─────────────────────
        NamespacedKey edbKey = new NamespacedKey(this, "enchanted_diamond_block");
        ShapedRecipe edbRecipe = new ShapedRecipe(edbKey, edb);
        edbRecipe.shape("DDD", "DDD", "DDD");
        edbRecipe.setIngredient('D', Material.DIAMOND_BLOCK);
        getServer().addRecipe(edbRecipe);

        // ── Ruby Silver Ring: 8 EDB + EMERALD_BLOCK center ─────────────────
        //   E E E
        //   E G E
        //   E E E
        NamespacedKey silverKey = new NamespacedKey(this, "ruby_silver_ring");
        ShapedRecipe silverRecipe = new ShapedRecipe(silverKey, createRubySilverRing(1));
        silverRecipe.shape("EEE", "EGE", "EEE");
        silverRecipe.setIngredient('E', edbChoice);
        silverRecipe.setIngredient('G', Material.EMERALD_BLOCK);
        getServer().addRecipe(silverRecipe);

        // ── Ruby Golden Ring: 8 EDB + GOLDEN_APPLE center ──────────────────
        //   E E E
        //   E A E
        //   E E E
        NamespacedKey goldenKey = new NamespacedKey(this, "ruby_golden_ring");
        ShapedRecipe goldenRecipe = new ShapedRecipe(goldenKey, createRubyGoldenRing(1));
        goldenRecipe.shape("EEE", "EAE", "EEE");
        goldenRecipe.setIngredient('E', edbChoice);
        goldenRecipe.setIngredient('A', Material.GOLDEN_APPLE);
        getServer().addRecipe(goldenRecipe);

        getLogger().info("Registered 3 Power Rings recipes.");
    }

    // -------------------------------------------------------------------------
    // Passive effects (every 4 s / 80 ticks)
    // -------------------------------------------------------------------------

    /**
     * Scans every online player's full inventory.
     * <ul>
     *   <li>Ruby Silver Ring → Speed II for 10 s</li>
     *   <li>Ruby Golden Ring → Resistance I for 10 s</li>
     * </ul>
     * Effect duration (200 ticks) is slightly longer than the 80-tick interval
     * so the buff never flickers.
     */
    private void applyPassiveEffects() {
        for (Player player : getServer().getOnlinePlayers()) {
            boolean hasSilver = false, hasGolden = false;

            for (ItemStack item : player.getInventory().getContents()) {
                if (isRingType(item, "ruby_silver_ring")) hasSilver = true;
                if (isRingType(item, "ruby_golden_ring")) hasGolden = true;
                if (hasSilver && hasGolden) break;
            }

            if (hasSilver) {
                player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SPEED, 200, 1, true, false)
                );
            }
            if (hasGolden) {
                player.addPotionEffect(
                    new PotionEffect(PotionEffectType.RESISTANCE, 200, 0, true, false)
                );
            }
        }
    }

    // -------------------------------------------------------------------------
    // Active effect — right-click Speed Ring (Speed IV, 60 s cooldown)
    // -------------------------------------------------------------------------

    /**
     * Fires when a player right-clicks with a Ruby Silver Ring in their main hand.
     * <ol>
     *   <li>Checks PDC cooldown timestamp on the Player.</li>
     *   <li>If on cooldown: sends "<red>You must wait Xs!"</li>
     *   <li>If ready: grants Speed IV (amplifier 3) for 10 s and stores the next
     *       allowed activation time in the player's PDC.</li>
     * </ol>
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player    player = event.getPlayer();
        ItemStack hand   = player.getInventory().getItemInMainHand();

        if (!isRingType(hand, "ruby_silver_ring")) return;

        long now           = System.currentTimeMillis();
        long cooldownUntil = player.getPersistentDataContainer()
            .getOrDefault(speedCooldownKey, PersistentDataType.LONG, 0L);

        if (now < cooldownUntil) {
            long secsLeft = (long) Math.ceil((cooldownUntil - now) / 1000.0);
            player.sendMessage(MM.deserialize(
                PREFIX + "<red>You must wait <white>" + secsLeft + "s<red>!"));
            return;
        }

        // Speed IV = amplifier 3 (0-indexed), 10 seconds = 200 ticks
        player.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, 200, 3, true, true));
        player.getPersistentDataContainer()
            .set(speedCooldownKey, PersistentDataType.LONG, now + 60_000L);

        player.sendMessage(MM.deserialize(
            PREFIX + "<yellow>Speed IV activated for <gold>10 seconds<yellow>!"));
    }

    // -------------------------------------------------------------------------
    // Helper
    // -------------------------------------------------------------------------

    /** Returns {@code true} if the item's PDC {@code ring_type} matches {@code expected}. */
    private boolean isRingType(@Nullable ItemStack item, String expected) {
        if (item == null || !item.hasItemMeta()) return false;
        String value = item.getItemMeta()
            .getPersistentDataContainer()
            .get(ringTypeKey, PersistentDataType.STRING);
        return expected.equals(value);
    }
}
