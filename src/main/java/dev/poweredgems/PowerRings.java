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
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Power Rings — main plugin class.
 *
 * <p>Responsibilities:
 * <ul>
 *   <li>Plugin lifecycle (onLoad, onEnable, onDisable)</li>
 *   <li>Item factories for all 3 ingredient blocks + 16 rings</li>
 *   <li>Recipe registration (ingredient blocks only — ring recipes TBD)</li>
 *   <li>Starting the 4-second passive effect tick</li>
 *   <li>Registering {@link RingEffects} and (optionally) {@link AuraSkillsHook}</li>
 * </ul>
 */
public final class PowerRings extends JavaPlugin implements Listener {

    static final MiniMessage MM     = MiniMessage.miniMessage();
    static final String      PREFIX = "<gold>Power Rings <gray>» <white>";

    /** PDC key stamped onto ring and ingredient ItemStacks. */
    NamespacedKey ringTypeKey;
    /** PDC key on Player: Sapphire Silver active XP boost expiry (ms timestamp). */
    NamespacedKey sapphireSilverBoostKey;
    /** PDC key on Player: Sapphire Golden active XP boost expiry (ms timestamp). */
    NamespacedKey sapphireGoldenBoostKey;

    /** Tracks every NamespacedKey of a registered recipe so they can be removed on reload. */
    private final List<NamespacedKey> registeredRecipeKeys = new ArrayList<>();

    private RingEffects ringEffects;

    // =========================================================================
    // Lifecycle
    // =========================================================================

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

        saveDefaultConfig();

        ringTypeKey              = new NamespacedKey(this, "ring_type");
        sapphireSilverBoostKey   = new NamespacedKey(this, "sapphire_silver_boost");
        sapphireGoldenBoostKey   = new NamespacedKey(this, "sapphire_golden_boost");

        ringEffects = new RingEffects(this);
        getServer().getPluginManager().registerEvents(ringEffects, this);
        getServer().getPluginManager().registerEvents(this, this);

        // Optional AuraSkills integration
        if (getServer().getPluginManager().isPluginEnabled("AuraSkills")) {
            getServer().getPluginManager().registerEvents(new AuraSkillsHook(this), this);
            getLogger().info("AuraSkills detected — Sapphire ring XP boost enabled.");
        } else {
            getLogger().info("AuraSkills not found — Sapphire ring XP boost disabled.");
        }

        registerRecipes();

        // Passive ring scan every 4 seconds (80 ticks)
        new BukkitRunnable() {
            @Override public void run() { ringEffects.applyPassiveEffects(); }
        }.runTaskTimer(this, 0L, 80L);

        getLogger().info("Power Rings enabled — " + RingType.values().length + " rings loaded.");
    }

    @Override
    public void onDisable() {
        getLogger().info("Power Rings disabled.");
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (getConfig().getBoolean("auto-discover-recipes", true)) {
            event.getPlayer().discoverRecipes(registeredRecipeKeys);
        }
    }

    // =========================================================================
    // Item factories — Ingredient blocks
    // =========================================================================

    /** Enchanted Diamond Block — corner ingredient for all rings. */
    public ItemStack createEnchantedDiamondBlock() {
        return makeMeta(new ItemStack(Material.DIAMOND_BLOCK), "enchanted_diamond_block",
            Component.text("Enchanted Diamond Block").color(NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
            Component.text("Core ring ingredient").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
    }

    /** Enchanted Iron Block — side ingredient for Silver rings. */
    public ItemStack createEnchantedIronBlock() {
        return makeMeta(new ItemStack(Material.IRON_BLOCK), "enchanted_iron_block",
            Component.text("Enchanted Iron Block").color(NamedTextColor.WHITE).decoration(TextDecoration.ITALIC, false),
            Component.text("Core ring ingredient").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
    }

    /** Enchanted Gold Block — side ingredient for Golden rings. */
    public ItemStack createEnchantedGoldBlock() {
        return makeMeta(new ItemStack(Material.GOLD_BLOCK), "enchanted_gold_block",
            Component.text("Enchanted Gold Block").color(NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false),
            Component.text("Core ring ingredient").color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false));
    }

    // =========================================================================
    // Item factories — Rings (all 16)
    // =========================================================================

    // ── Ruby ─────────────────────────────────────────────────────────────────
    public ItemStack createRubySilverRing(int amt) {
        return makeRing(RingType.RUBY_SILVER, amt,
            "Passive: Speed I", "Active: Strength II + Speed II (30s)");
    }
    public ItemStack createRubyGoldenRing(int amt) {
        return makeRing(RingType.RUBY_GOLDEN, amt,
            "Passive: Strength I + Speed I", "Active: Bloodlust — Str IV + Spd III (20s, HP drain)");
    }

    // ── Diamond ───────────────────────────────────────────────────────────────
    public ItemStack createDiamondSilverRing(int amt) {
        return makeRing(RingType.DIAMOND_SILVER, amt,
            "Passive: Resistance I", "Active: Absorption IV + Resistance II (20s)");
    }
    public ItemStack createDiamondGoldenRing(int amt) {
        return makeRing(RingType.DIAMOND_GOLDEN, amt,
            "Passive: Resistance II", "Active: Invulnerability (6s)");
    }

    // ── Amethyst ──────────────────────────────────────────────────────────────
    public ItemStack createAmethystSilverRing(int amt) {
        return makeRing(RingType.AMETHYST_SILVER, amt,
            "Passive: Night Vision", "Active: Levitation X (1s)");
    }
    public ItemStack createAmethystGoldenRing(int amt) {
        return makeRing(RingType.AMETHYST_GOLDEN, amt,
            "Passive: Slow Falling", "Active: Phase Shift (teleport 20 blocks)");
    }

    // ── Onyx ──────────────────────────────────────────────────────────────────
    public ItemStack createOnyxSilverRing(int amt) {
        return makeRing(RingType.ONYX_SILVER, amt,
            "Passive: Haste I", "Active: Fire Resistance (30s)");
    }
    public ItemStack createOnyxGoldenRing(int amt) {
        return makeRing(RingType.ONYX_GOLDEN, amt,
            "Passive: Fire Resistance", "Active: Smite — lightning on nearby hostile mobs");
    }

    // ── Emerald ───────────────────────────────────────────────────────────────
    public ItemStack createEmeraldSilverRing(int amt) {
        return makeRing(RingType.EMERALD_SILVER, amt,
            "Passive: Luck I", "Active: Hero of Village V (30s) + Luck V (2m)");
    }
    public ItemStack createEmeraldGoldenRing(int amt) {
        return makeRing(RingType.EMERALD_GOLDEN, amt,
            "Passive: Hero of Village I", "Active: Greed — refresh villager trades (50% off, 5s)");
    }

    // ── Sapphire ──────────────────────────────────────────────────────────────
    public ItemStack createSapphireSilverRing(int amt) {
        return makeRing(RingType.SAPPHIRE_SILVER, amt,
            "Passive: Skill XP +5% (AuraSkills)", "Active: Skill XP +10% (15s)");
    }
    public ItemStack createSapphireGoldenRing(int amt) {
        return makeRing(RingType.SAPPHIRE_GOLDEN, amt,
            "Passive: Skill XP +10% (AuraSkills)", "Active: Skill XP +20% (30s)");
    }

    // ── Quartz ────────────────────────────────────────────────────────────────
    public ItemStack createQuartzSilverRing(int amt) {
        return makeRing(RingType.QUARTZ_SILVER, amt,
            "Passive: Speed II / +10% damage taken (debuff)", "Active: Glow nearby entities (10 blocks, 10s)");
    }
    public ItemStack createQuartzGoldenRing(int amt) {
        return makeRing(RingType.QUARTZ_GOLDEN, amt,
            "Passive: Invisibility", "Active: Soul Flare — knockback + Blindness (10 blocks)");
    }

    // ── Amber ─────────────────────────────────────────────────────────────────
    public ItemStack createAmberSilverRing(int amt) {
        return makeRing(RingType.AMBER_SILVER, amt,
            "Passive: Full Knockback Resistance", "Active: Slowness V (area 5 blocks, 10s)");
    }
    public ItemStack createAmberGoldenRing(int amt) {
        return makeRing(RingType.AMBER_GOLDEN, amt,
            "Passive: +4 Max HP (+2 hearts)", "Active: Earthquake — freeze nearby enemies (5s)");
    }

    // =========================================================================
    // Config helpers
    // =========================================================================

    /**
     * Returns whether a ring's crafting recipe should be registered.
     * Key format in config: {@code rings.<pdcKey>.crafting} or
     * {@code ingredients.<pdcKey>.crafting}.
     */
    public boolean isCraftingEnabled(String itemKey) {
        // Try rings section first, then ingredients
        String path = getConfig().contains("rings." + itemKey)
            ? "rings." + itemKey + ".crafting"
            : "ingredients." + itemKey + ".crafting";
        return getConfig().getBoolean(path, true);
    }

    /**
     * Returns whether a ring's passive effect and active skill are enabled.
     * Defaults to {@code true} if the key is not found.
     */
    public boolean isUsageEnabled(RingType type) {
        return getConfig().getBoolean("rings." + type.pdcKey + ".usage", true);
    }

    /**
     * Removes all registered recipes, reloads config.yml from disk,
     * and re-registers only the recipes that are enabled in the new config.
     */
    public void reloadPlugin() {
        registeredRecipeKeys.forEach(key -> getServer().removeRecipe(key));
        registeredRecipeKeys.clear();
        reloadConfig();
        registerRecipes();
        getLogger().info("Power Rings config reloaded.");
    }

    // =========================================================================
    // Public API (PgCommand)
    // =========================================================================

    /**
     * Factory dispatch for /pg give.
     * @return the constructed item, or {@code null} if the ID is unknown.
     */
    public @Nullable ItemStack createRingItem(String id, int amount) {
        return switch (id) {
            // Ingredients
            case "enchanted_diamond_block" -> { ItemStack s = createEnchantedDiamondBlock(); s.setAmount(amount); yield s; }
            case "enchanted_iron_block"    -> { ItemStack s = createEnchantedIronBlock();    s.setAmount(amount); yield s; }
            case "enchanted_gold_block"    -> { ItemStack s = createEnchantedGoldBlock();    s.setAmount(amount); yield s; }
            // Rings
            case "ruby_silver_ring"       -> createRubySilverRing(amount);
            case "ruby_golden_ring"       -> createRubyGoldenRing(amount);
            case "diamond_silver_ring"    -> createDiamondSilverRing(amount);
            case "diamond_golden_ring"    -> createDiamondGoldenRing(amount);
            case "amethyst_silver_ring"   -> createAmethystSilverRing(amount);
            case "amethyst_golden_ring"   -> createAmethystGoldenRing(amount);
            case "onyx_silver_ring"       -> createOnyxSilverRing(amount);
            case "onyx_golden_ring"       -> createOnyxGoldenRing(amount);
            case "emerald_silver_ring"    -> createEmeraldSilverRing(amount);
            case "emerald_golden_ring"    -> createEmeraldGoldenRing(amount);
            case "sapphire_silver_ring"   -> createSapphireSilverRing(amount);
            case "sapphire_golden_ring"   -> createSapphireGoldenRing(amount);
            case "quartz_silver_ring"     -> createQuartzSilverRing(amount);
            case "quartz_golden_ring"     -> createQuartzGoldenRing(amount);
            case "amber_silver_ring"      -> createAmberSilverRing(amount);
            case "amber_golden_ring"      -> createAmberGoldenRing(amount);
            default -> null;
        };
    }

    /** Returns all item IDs (for /pg give tab-completion). */
    public List<String> getRingIds() {
        List<String> ids = new java.util.ArrayList<>();
        ids.add("enchanted_diamond_block");
        ids.add("enchanted_iron_block");
        ids.add("enchanted_gold_block");
        for (RingType t : RingType.values()) ids.add(t.pdcKey);
        return List.copyOf(ids);
    }

    /**
     * Returns the ring_type PDC value of the item, or {@code null} if not a ring/ingredient.
     * Exposed for {@link RingEffects} to use.
     */
    public @Nullable String getRingTypeKey(ItemStack item) {
        if (item == null || !item.hasItemMeta()) return null;
        return item.getItemMeta().getPersistentDataContainer()
            .get(ringTypeKey, PersistentDataType.STRING);
    }

    /**
     * Returns true if the player has a ring of the given type anywhere in their inventory.
     * Exposed for {@link RingEffects} and {@link AuraSkillsHook}.
     */
    public boolean hasRingInInventory(Player player, RingType type) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (type.pdcKey.equals(getRingTypeKey(item))) return true;
        }
        return false;
    }

    // =========================================================================
    // Recipe registration
    // =========================================================================

    private void registerRecipes() {
        ItemStack edb = createEnchantedDiamondBlock();
        ItemStack eib = createEnchantedIronBlock();
        ItemStack egb = createEnchantedGoldBlock();

        RecipeChoice edbC = new RecipeChoice.ExactChoice(edb);
        RecipeChoice eibC = new RecipeChoice.ExactChoice(eib);
        RecipeChoice egbC = new RecipeChoice.ExactChoice(egb);

        // Ingredient blocks
        if (isCraftingEnabled("enchanted_diamond_block"))
            addShapedRecipe("enchanted_diamond_block", edb, "DDD","DDD","DDD", 'D', Material.DIAMOND_BLOCK);
        if (isCraftingEnabled("enchanted_iron_block"))
            addShapedRecipe("enchanted_iron_block",   eib, "III","III","III", 'I', Material.IRON_BLOCK);
        if (isCraftingEnabled("enchanted_gold_block"))
            addShapedRecipe("enchanted_gold_block",   egb, "GGG","GGG","GGG", 'G', Material.GOLD_BLOCK);

        // --- Un-crafting Recipes ---
        addShapelessRecipe("uncraft_enchanted_diamond_block", new ItemStack(Material.DIAMOND_BLOCK, 9), edbC);
        addShapelessRecipe("uncraft_enchanted_iron_block",    new ItemStack(Material.IRON_BLOCK, 9),    eibC);
        addShapelessRecipe("uncraft_enchanted_gold_block",    new ItemStack(Material.GOLD_BLOCK, 9),    egbC);

        // --- Ring Recipes ---

        // Ruby
        if (isCraftingEnabled("ruby_silver_ring"))
            addRingRecipe("ruby_silver_ring", createRubySilverRing(1), edbC, eibC, Material.REDSTONE_BLOCK);
        if (isCraftingEnabled("ruby_golden_ring"))
            addRingRecipe("ruby_golden_ring", createRubyGoldenRing(1), edbC, egbC, Material.REDSTONE_BLOCK);

        // Diamond
        if (isCraftingEnabled("diamond_silver_ring"))
            addRingRecipe("diamond_silver_ring", createDiamondSilverRing(1), edbC, eibC, Material.DIAMOND_BLOCK);
        if (isCraftingEnabled("diamond_golden_ring"))
            addRingRecipe("diamond_golden_ring", createDiamondGoldenRing(1), edbC, egbC, Material.DIAMOND_BLOCK);

        // Amethyst
        if (isCraftingEnabled("amethyst_silver_ring"))
            addRingRecipe("amethyst_silver_ring", createAmethystSilverRing(1), edbC, eibC, Material.AMETHYST_BLOCK);
        if (isCraftingEnabled("amethyst_golden_ring"))
            addRingRecipe("amethyst_golden_ring", createAmethystGoldenRing(1), edbC, egbC, Material.AMETHYST_BLOCK);

        // Onyx
        if (isCraftingEnabled("onyx_silver_ring"))
            addRingRecipe("onyx_silver_ring", createOnyxSilverRing(1), edbC, eibC, Material.COAL_BLOCK);
        if (isCraftingEnabled("onyx_golden_ring"))
            addRingRecipe("onyx_golden_ring", createOnyxGoldenRing(1), edbC, egbC, Material.COAL_BLOCK);

        // Emerald
        if (isCraftingEnabled("emerald_silver_ring"))
            addRingRecipe("emerald_silver_ring", createEmeraldSilverRing(1), edbC, eibC, Material.EMERALD_BLOCK);
        if (isCraftingEnabled("emerald_golden_ring"))
            addRingRecipe("emerald_golden_ring", createEmeraldGoldenRing(1), edbC, egbC, Material.EMERALD_BLOCK);

        // Sapphire
        if (isCraftingEnabled("sapphire_silver_ring"))
            addRingRecipe("sapphire_silver_ring", createSapphireSilverRing(1), edbC, eibC, Material.LAPIS_BLOCK);
        if (isCraftingEnabled("sapphire_golden_ring"))
            addRingRecipe("sapphire_golden_ring", createSapphireGoldenRing(1), edbC, egbC, Material.LAPIS_BLOCK);

        // Quartz
        if (isCraftingEnabled("quartz_silver_ring"))
            addRingRecipe("quartz_silver_ring", createQuartzSilverRing(1), edbC, eibC, Material.QUARTZ_BLOCK);
        if (isCraftingEnabled("quartz_golden_ring"))
            addRingRecipe("quartz_golden_ring", createQuartzGoldenRing(1), edbC, egbC, Material.QUARTZ_BLOCK);

        // Amber
        if (isCraftingEnabled("amber_silver_ring"))
            addRingRecipe("amber_silver_ring", createAmberSilverRing(1), edbC, eibC, Material.RESIN_BLOCK);
        if (isCraftingEnabled("amber_golden_ring"))
            addRingRecipe("amber_golden_ring", createAmberGoldenRing(1), edbC, egbC, Material.RESIN_BLOCK);

        getLogger().info("Registered " + registeredRecipeKeys.size() + " Power Rings recipe(s).");
    }

    /** Helper: 3-row shaped recipe with exactly one material ingredient type. */
    private void addShapedRecipe(String key, ItemStack result,
                                  String r1, String r2, String r3, char ch, Material mat) {
        NamespacedKey nk = new NamespacedKey(this, key);
        ShapedRecipe  sr = new ShapedRecipe(nk, result);
        sr.shape(r1, r2, r3);
        sr.setIngredient(ch, mat);
        getServer().addRecipe(sr);
        registeredRecipeKeys.add(nk);
    }

    /**
     * Registers a ring recipe with corner=EDB, side=sideChoice, center=centerMat.
     * Pattern:
     * <pre>
     *   D S D
     *   S N S
     *   D S D
     * </pre>
     */
    private void addRingRecipe(String key, ItemStack result,
                                RecipeChoice cornerChoice, RecipeChoice sideChoice,
                                Material centerMat) {
        NamespacedKey nk = new NamespacedKey(this, key);
        ShapedRecipe  sr = new ShapedRecipe(nk, result);
        sr.shape("DSD", "SCS", "DSD");
        sr.setIngredient('D', cornerChoice);
        sr.setIngredient('S', sideChoice);
        sr.setIngredient('C', centerMat);
        getServer().addRecipe(sr);
        registeredRecipeKeys.add(nk);
    }

    /** Helper: Shapeless recipe with any number of ingredient choices. */
    private void addShapelessRecipe(String key, ItemStack result, RecipeChoice... ingredients) {
        NamespacedKey    nk = new NamespacedKey(this, key);
        ShapelessRecipe  sr = new ShapelessRecipe(nk, result);
        for (RecipeChoice choice : ingredients) sr.addIngredient(choice);
        getServer().addRecipe(sr);
        registeredRecipeKeys.add(nk);
    }

    // =========================================================================
    // Internal helpers
    // =========================================================================

    /**
     * Creates a glowing ingredient block item with the given display name, lore,
     * and PDC type key.
     */
    private ItemStack makeMeta(ItemStack item, String typeKey,
                                Component name, Component lore) {
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(List.of(lore));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer().set(ringTypeKey, PersistentDataType.STRING, typeKey);
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Creates a ring item using its {@link RingType} metadata.
     * The name is set WITHOUT italic=false (matches anvil-rename format for resource pack selector).
     */
    private ItemStack makeRing(RingType type, int amount, String passiveDesc, String activeDesc) {
        ItemStack item = new ItemStack(type.material, amount);
        ItemMeta  meta = item.getItemMeta();
        // Plain component — no color, default italic — matches resource pack custom_name selector
        meta.displayName(Component.text(type.displayName));
        meta.lore(List.of(
            Component.text(passiveDesc).color(NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
            Component.text(activeDesc).color(NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer().set(ringTypeKey, PersistentDataType.STRING, type.pdcKey);
        item.setItemMeta(meta);
        return item;
    }
}
