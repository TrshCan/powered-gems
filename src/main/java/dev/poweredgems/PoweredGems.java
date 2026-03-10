package dev.poweredgems;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.*;
import org.bukkit.configuration.ConfigurationSection;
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
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

public final class PoweredGems extends JavaPlugin implements Listener {

    /** NamespacedKey used to tag gem items in their PersistentDataContainer. */
    private NamespacedKey gemTypeKey;
    /** Key for the 'vitality_unlocked' flag stored on a Player's PDC. */
    private NamespacedKey vitalityKey;
    /** Tracks every recipe key registered from config so they can be removed on reload. */
    private final List<NamespacedKey> registeredRecipeKeys = new ArrayList<>();

    // -------------------------------------------------------------------------
    // Lifecycle
    // -------------------------------------------------------------------------

    /**
     * Registers the /pg command during the COMMANDS lifecycle phase.
     * Must happen in onLoad (before onEnable) so Paper can bake commands
     * into the dispatcher before the server finishes starting.
     */
    @Override
    @SuppressWarnings("UnstableApiUsage")
    public void onLoad() {
        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                "pg",
                "PoweredGems main command",
                List.of("poweredgems"),
                new PgCommand(this)
            )
        );
    }

    @Override
    public void onEnable() {
        getLogger().info("Hello World");

        gemTypeKey  = new NamespacedKey(this, "gem_type");
        vitalityKey = new NamespacedKey(this, "vitality_unlocked");

        // Write config.yml to the plugin data folder if it doesn't exist yet
        saveDefaultConfig();

        // Dynamically register recipes from config.yml
        loadGemsFromConfig();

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

        getLogger().info("PoweredGems enabled.");
    }

    @Override
    public void onDisable() {
        getLogger().info("PoweredGems has been disabled.");
    }

    // -------------------------------------------------------------------------
    // Config-driven gem loader
    // -------------------------------------------------------------------------

    /**
     * Reads the {@code gems} section of {@code config.yml}, builds each gem's
     * {@link ItemStack} via {@link #createGemItemFromConfig}, and registers a
     * {@link ShapedRecipe} for it. All registered recipe keys are tracked in
     * {@link #registeredRecipeKeys} for later removal during a reload.
     */
    private void loadGemsFromConfig() {
        ConfigurationSection gemsSection = getConfig().getConfigurationSection("gems");
        if (gemsSection == null) {
            getLogger().warning("No 'gems' section found in config.yml – skipping recipe registration.");
            return;
        }

        for (String gemKey : gemsSection.getKeys(false)) {
            ItemStack item = createGemItemFromConfig(gemKey, 1);
            if (item == null) continue;

            ConfigurationSection gem = gemsSection.getConfigurationSection(gemKey);
            List<String> pattern               = gem.getStringList("recipe");
            ConfigurationSection ingredients   = gem.getConfigurationSection("ingredients");

            if (pattern.size() == 3 && ingredients != null) {
                NamespacedKey recipeKey = new NamespacedKey(this, gemKey);
                ShapedRecipe recipe = new ShapedRecipe(recipeKey, item);
                recipe.shape(pattern.get(0), pattern.get(1), pattern.get(2));

                for (String charKey : ingredients.getKeys(false)) {
                    if (charKey.length() != 1) continue;
                    Material ing = Material.matchMaterial(ingredients.getString(charKey, ""));
                    if (ing != null) recipe.setIngredient(charKey.charAt(0), ing);
                }

                getServer().addRecipe(recipe);
                registeredRecipeKeys.add(recipeKey);
                getLogger().info("Registered recipe for gem: " + gemKey);
            } else {
                getLogger().warning("Gem '" + gemKey + "' has an incomplete recipe – skipping recipe registration.");
            }
        }
    }

    // -------------------------------------------------------------------------
    // Public API (used by PgCommand)
    // -------------------------------------------------------------------------

    /**
     * Builds a gem {@link ItemStack} from the {@code gems.<gemKey>} config section.
     *
     * @param gemKey the YAML key (e.g. {@code "speed_gem"})
     * @param amount stack size (1–64)
     * @return the constructed item, or {@code null} if the key is unknown / config is invalid
     */
    public @Nullable ItemStack createGemItemFromConfig(String gemKey, int amount) {
        ConfigurationSection gemsSection = getConfig().getConfigurationSection("gems");
        if (gemsSection == null) return null;

        ConfigurationSection gem = gemsSection.getConfigurationSection(gemKey);
        if (gem == null) return null;

        String materialName = gem.getString("material", "DIAMOND");
        Material material   = Material.matchMaterial(materialName);
        if (material == null) {
            getLogger().warning("Unknown material '" + materialName + "' for gem '" + gemKey + "'");
            return null;
        }

        ItemStack item = new ItemStack(material, amount);
        ItemMeta  meta = item.getItemMeta();

        // Display name with '&' color codes
        String rawName = gem.getString("display_name", gemKey);
        meta.displayName(
            LegacyComponentSerializer.legacyAmpersand()
                .deserialize(rawName)
                .decoration(TextDecoration.ITALIC, false)
        );

        // Lore: list or single string
        List<Component> loreComponents = new ArrayList<>();
        if (gem.isList("lore")) {
            for (String line : gem.getStringList("lore")) {
                loreComponents.add(
                    LegacyComponentSerializer.legacyAmpersand()
                        .deserialize(line)
                        .decoration(TextDecoration.ITALIC, false)
                );
            }
        } else {
            String rawLore = gem.getString("lore", "");
            if (!rawLore.isEmpty()) {
                loreComponents.add(
                    LegacyComponentSerializer.legacyAmpersand()
                        .deserialize(rawLore)
                        .decoration(TextDecoration.ITALIC, false)
                );
            }
        }
        meta.lore(loreComponents);

        // PDC tag – the config key IS the gem_type value
        meta.getPersistentDataContainer()
            .set(gemTypeKey, PersistentDataType.STRING, gemKey);

        item.setItemMeta(meta);
        return item;
    }

    /**
     * Removes all recipes registered by this plugin, reloads {@code config.yml}
     * from disk, and re-registers every gem recipe defined in the new config.
     */
    public void reloadGems() {
        registeredRecipeKeys.forEach(key -> getServer().removeRecipe(key));
        registeredRecipeKeys.clear();
        reloadConfig();
        loadGemsFromConfig();
        getLogger().info("Gems reloaded from config.");
    }

    /**
     * Returns the list of gem keys currently defined under {@code gems:} in config.
     * Used by {@link PgCommand} to provide tab-completion for gem IDs.
     */
    public List<String> getGemIds() {
        ConfigurationSection gems = getConfig().getConfigurationSection("gems");
        if (gems == null) return List.of();
        return List.copyOf(gems.getKeys(false));
    }

    // -------------------------------------------------------------------------
    // Effects – periodic tasks
    // -------------------------------------------------------------------------

    /** Applies Speed II to every online player currently holding a Speed Gem (main hand). */
    private void applyGemEffects() {
        for (Player player : getServer().getOnlinePlayers()) {
            if (isGemType(player.getInventory().getItemInMainHand(), "speed_gem")) {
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
                if (isGemType(item, "speed_gem")) {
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

        if (isGemType(newItem, "speed_gem")) {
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
