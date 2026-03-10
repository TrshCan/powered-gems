package dev.poweredgems;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.jetbrains.annotations.Nullable;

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
public final class PowerRings extends JavaPlugin {

    static final MiniMessage MM     = MiniMessage.miniMessage();
    static final String      PREFIX = "<gold>Power Rings <gray>» <white>";

    /** PDC key stamped onto ring and ingredient ItemStacks. */
    NamespacedKey ringTypeKey;
    /** PDC key on Player: Sapphire Silver active XP boost expiry (ms timestamp). */
    NamespacedKey sapphireSilverBoostKey;
    /** PDC key on Player: Sapphire Golden active XP boost expiry (ms timestamp). */
    NamespacedKey sapphireGoldenBoostKey;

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

        ringTypeKey              = new NamespacedKey(this, "ring_type");
        sapphireSilverBoostKey   = new NamespacedKey(this, "sapphire_silver_boost");
        sapphireGoldenBoostKey   = new NamespacedKey(this, "sapphire_golden_boost");

        ringEffects = new RingEffects(this);
        getServer().getPluginManager().registerEvents(ringEffects, this);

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

        // ── Enchanted Diamond Block: 9 × DIAMOND_BLOCK ────────────────────────
        addShapedRecipe("enchanted_diamond_block", edb, "DDD","DDD","DDD",
            'D', Material.DIAMOND_BLOCK);

        // ── Enchanted Iron Block: 9 × IRON_BLOCK ──────────────────────────────
        addShapedRecipe("enchanted_iron_block", eib, "III","III","III",
            'I', Material.IRON_BLOCK);

        // ── Enchanted Gold Block: 9 × GOLD_BLOCK ──────────────────────────────
        addShapedRecipe("enchanted_gold_block", egb, "GGG","GGG","GGG",
            'G', Material.GOLD_BLOCK);

        // ── Ruby rings ──────────────────────────────────────────────────────────
        //   D I D / I N I / D I D  (Silver)   D G D / G N G / D G D  (Golden)
        addRingRecipe("ruby_silver_ring", createRubySilverRing(1), edbC, eibC, Material.EMERALD_BLOCK);
        addRingRecipe("ruby_golden_ring", createRubyGoldenRing(1), edbC, egbC, Material.GOLDEN_APPLE);

        getLogger().info("Registered 5 Power Rings recipes. (14 more rings need recipes — use /pg give for now)");
    }

    /** Helper: 3-row shaped recipe with exactly one material ingredient type. */
    private void addShapedRecipe(String key, ItemStack result,
                                  String r1, String r2, String r3, char ch, Material mat) {
        NamespacedKey nk = new NamespacedKey(this, key);
        ShapedRecipe  sr = new ShapedRecipe(nk, result);
        sr.shape(r1, r2, r3);
        sr.setIngredient(ch, mat);
        getServer().addRecipe(sr);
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
