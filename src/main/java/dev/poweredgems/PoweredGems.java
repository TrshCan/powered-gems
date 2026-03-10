package dev.poweredgems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.List;

public final class PoweredGems extends JavaPlugin implements Listener {

    /** NamespacedKey used to tag gem items in their PersistentDataContainer. */
    private NamespacedKey gemTypeKey;
    /** Key for the 'vitality_unlocked' flag stored on a Player's PDC. */
    private NamespacedKey vitalityKey;

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    @Override
    public void onEnable() {
        getLogger().info("Hello World");

        gemTypeKey  = new NamespacedKey(this, "gem_type");
        vitalityKey = new NamespacedKey(this, "vitality_unlocked");

        // Register recipes
        registerSpeedGemRecipe();

        // Register this class as a Bukkit event listener
        getServer().getPluginManager().registerEvents(this, this);

        // Task 1 – held-item check every 5 s (100 ticks)
        getServer().getScheduler().runTaskTimer(this, this::applyGemEffects, 0L, 100L);

        // Task 2 – passive inventory scan every 4 s (80 ticks)
        new BukkitRunnable() {
            @Override
            public void run() {
                applyPassiveInventoryEffect();
            }
        }.runTaskTimer(this, 0L, 80L);

        getLogger().info("PoweredGems enabled – Speed Gem recipe registered.");
    }

    @Override
    public void onDisable() {
        getLogger().info("PoweredGems has been disabled.");
    }

    // -------------------------------------------------------------------------
    // Speed Gem factory
    // -------------------------------------------------------------------------

    /**
     * Creates and returns a new Speed Gem {@link ItemStack}.
     *
     * <p>The item is a {@link Material#DIAMOND} with:
     * <ul>
     *   <li>Gold display name "Speed Gem" (italic suppressed)</li>
     *   <li>Lore "Harness the wind"</li>
     *   <li>PersistentDataContainer key {@code gem_type} = {@code "speed"}</li>
     * </ul>
     */
    public static ItemStack createSpeedGem(NamespacedKey gemTypeKey) {
        ItemStack gem = new ItemStack(Material.DIAMOND);

        ItemMeta meta = gem.getItemMeta();

        // Gold display name; disable the default italic applied to custom names
        meta.displayName(
            Component.text("Speed Gem")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
        );

        // Lore line (white, non-italic)
        meta.lore(List.of(
            Component.text("Harness the wind")
                .color(NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false)
        ));

        // Persistent tag so we can recognise this item later
        meta.getPersistentDataContainer()
            .set(gemTypeKey, PersistentDataType.STRING, "speed");

        gem.setItemMeta(meta);
        return gem;
    }

    // -------------------------------------------------------------------------
    // Recipe registration
    // -------------------------------------------------------------------------

    /**
     * Registers a {@link ShapedRecipe} for the Speed Gem.
     *
     * <pre>
     * D G D
     * G N G
     * D G D
     * </pre>
     * D = Diamond, G = Gold Block, N = Nether Star
     */
    private void registerSpeedGemRecipe() {
        NamespacedKey recipeKey = new NamespacedKey(this, "speed_gem");
        ItemStack result = createSpeedGem(gemTypeKey);

        ShapedRecipe recipe = new ShapedRecipe(recipeKey, result);
        recipe.shape(
            "DGD",
            "GNG",
            "DGD"
        );
        recipe.setIngredient('D', Material.DIAMOND);
        recipe.setIngredient('G', Material.GOLD_BLOCK);
        recipe.setIngredient('N', Material.NETHER_STAR);

        getServer().addRecipe(recipe);
    }

    // -------------------------------------------------------------------------
    // Effects – periodic tasks
    // -------------------------------------------------------------------------

    /** Applies Speed II to every online player currently holding a Speed Gem (main hand). */
    private void applyGemEffects() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (isGemType(player.getInventory().getItemInMainHand(), "speed")) {
                grantSpeed(player);
            }
        }
    }

    /**
     * Passive inventory scan – runs every 4 seconds (80 ticks).
     * Grants Speed II for 10 seconds to any online player who has at least one
     * Speed Gem anywhere in their inventory, even if it's not in their hand.
     */
    private void applyPassiveInventoryEffect() {
        for (Player player : getServer().getOnlinePlayers()) {
            for (ItemStack item : player.getInventory().getContents()) {
                if (isGemType(item, "speed")) {
                    player.addPotionEffect(
                        new PotionEffect(
                            PotionEffectType.SPEED,
                            200,   // 10 seconds – well beyond the 4 s interval
                            1,     // amplifier 1 = Speed II
                            true,  // ambient
                            false  // hide particles
                        )
                    );
                    break; // one gem is enough; move on to the next player
                }
            }
        }
    }

    /** Shared helper: grants Speed II for 6 seconds (ambient, no particles). */
    private void grantSpeed(Player player) {
        player.addPotionEffect(
            new PotionEffect(PotionEffectType.SPEED, 120, 1, true, false)
        );
    }

    // -------------------------------------------------------------------------
    // Event listener – swap item in hand
    // -------------------------------------------------------------------------

    /**
     * Immediately grants Speed II when a player switches to a Speed Gem,
     * so there's no wait for the first periodic tick.
     */
    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();
        ItemStack newItem = player.getInventory().getItem(event.getNewSlot());

        if (isGemType(newItem, "speed")) {
            grantSpeed(player);
        }
    }

    // -------------------------------------------------------------------------
    // Vitality Core – right-click consumable
    // -------------------------------------------------------------------------

    /**
     * Creates a new Vitality Core {@link ItemStack}.
     * <ul>
     *   <li>Material: NETHER_STAR</li>
     *   <li>Display name: "Vitality Core" (light purple)</li>
     *   <li>Lore: "Right-click to absorb"</li>
     *   <li>PDC: {@code gem_type = "vitality_core"}</li>
     * </ul>
     */
    public static ItemStack createVitalityCore(NamespacedKey gemTypeKey) {
        ItemStack core = new ItemStack(Material.NETHER_STAR);
        ItemMeta meta  = core.getItemMeta();

        meta.displayName(
            Component.text("Vitality Core")
                .color(NamedTextColor.LIGHT_PURPLE)
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Right-click to absorb")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer()
            .set(gemTypeKey, PersistentDataType.STRING, "vitality_core");

        core.setItemMeta(meta);
        return core;
    }

    /**
     * Handles right-clicking a Vitality Core.
     * <ol>
     *   <li>Plays ENTITY_PLAYER_LEVELUP sound</li>
     *   <li>Removes 1 Vitality Core from the player's hand</li>
     *   <li>Stores {@code vitality_unlocked = true} in the player's own PDC</li>
     *   <li>Sends a confirmation message</li>
     * </ol>
     * The hand check prevents the event from firing twice (once per hand).
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        // Only fire on main-hand right-clicks
        if (event.getHand() != EquipmentSlot.HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player    player = event.getPlayer();
        ItemStack hand   = player.getInventory().getItemInMainHand();

        if (!isGemType(hand, "vitality_core")) return;

        // 1. Sound
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1f, 1f);

        // 2. Consume one item
        if (hand.getAmount() > 1) {
            hand.setAmount(hand.getAmount() - 1);
        } else {
            player.getInventory().setItemInMainHand(null);
        }

        // 3. Store permanent vitality flag on the player's PDC
        player.getPersistentDataContainer()
            .set(vitalityKey, PersistentDataType.BYTE, (byte) 1);

        // 4. Feedback message
        player.sendMessage(
            Component.text("Your maximum health has increased!")
                .color(NamedTextColor.GREEN)
        );
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Returns {@code true} if the given {@link ItemStack} has a
     * {@code gem_type} PDC entry equal to {@code expectedType}.
     */
    private boolean isGemType(ItemStack item, String expectedType) {
        if (item == null || !item.hasItemMeta()) return false;
        String value = item.getItemMeta()
            .getPersistentDataContainer()
            .get(gemTypeKey, PersistentDataType.STRING);
        return expectedType.equals(value);
    }
}
