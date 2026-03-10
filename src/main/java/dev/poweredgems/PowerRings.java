package dev.poweredgems;

import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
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

        ringTypeKey = new NamespacedKey(this, "ring_type");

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
     * Enchanted Diamond Block — the core corner ingredient for all rings.
     * Gold name, glint override for the glow effect.
     */
    public ItemStack createEnchantedDiamondBlock() {
        ItemStack item = new ItemStack(Material.DIAMOND_BLOCK);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(
            Component.text("Enchanted Diamond Block")
                .color(NamedTextColor.AQUA)
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Core ring ingredient")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "enchanted_diamond_block");
        item.setItemMeta(meta);
        return item;
    }

    /** Enchanted Iron Block — side ingredient for Silver rings. */
    public ItemStack createEnchantedIronBlock() {
        ItemStack item = new ItemStack(Material.IRON_BLOCK);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(
            Component.text("Enchanted Iron Block")
                .color(NamedTextColor.WHITE)
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Core ring ingredient")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "enchanted_iron_block");
        item.setItemMeta(meta);
        return item;
    }

    /** Enchanted Gold Block — side ingredient for Golden rings. */
    public ItemStack createEnchantedGoldBlock() {
        ItemStack item = new ItemStack(Material.GOLD_BLOCK);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(
            Component.text("Enchanted Gold Block")
                .color(NamedTextColor.GOLD)
                .decoration(TextDecoration.ITALIC, false)
        );
        meta.lore(List.of(
            Component.text("Core ring ingredient")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.setEnchantmentGlintOverride(true);
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "enchanted_gold_block");
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Ruby Silver Ring — Speed I passive (no active skill).
     * Name is plain/italic (no color) to match the resource pack custom_name selector.
     */
    public ItemStack createRubySilverRing(int amount) {
        ItemStack item = new ItemStack(Material.REDSTONE, amount);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(Component.text("Ruby Silver Ring"));
        meta.lore(List.of(
            Component.text("Passive: Speed I")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)
        ));
        meta.getPersistentDataContainer()
            .set(ringTypeKey, PersistentDataType.STRING, "ruby_silver_ring");
        item.setItemMeta(meta);
        return item;
    }

    /**
     * Ruby Golden Ring — Speed II passive (active skill to be added).
     * Name is plain/italic (no color) to match the resource pack custom_name selector.
     */
    public ItemStack createRubyGoldenRing(int amount) {
        ItemStack item = new ItemStack(Material.REDSTONE, amount);
        ItemMeta  meta = item.getItemMeta();
        meta.displayName(Component.text("Ruby Golden Ring"));
        meta.lore(List.of(
            Component.text("Passive: Speed II")
                .color(NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false),
            Component.text("Active skill coming soon...")
                .color(NamedTextColor.YELLOW)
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
            case "enchanted_diamond_block" -> { ItemStack s = createEnchantedDiamondBlock(); s.setAmount(amount); yield s; }
            case "enchanted_iron_block"   -> { ItemStack s = createEnchantedIronBlock();   s.setAmount(amount); yield s; }
            case "enchanted_gold_block"   -> { ItemStack s = createEnchantedGoldBlock();   s.setAmount(amount); yield s; }
            default -> null;
        };
    }

    /** Returns all ring/ingredient IDs this plugin provides (for tab-completion). */
    public List<String> getRingIds() {
        return List.of(
            "ruby_silver_ring", "ruby_golden_ring",
            "enchanted_diamond_block", "enchanted_iron_block", "enchanted_gold_block"
        );
    }

    // -------------------------------------------------------------------------
    // Recipe registration
    // -------------------------------------------------------------------------

    private void registerRecipes() {
        ItemStack edb = createEnchantedDiamondBlock();
        ItemStack eib = createEnchantedIronBlock();
        ItemStack egb = createEnchantedGoldBlock();

        RecipeChoice edbChoice = new RecipeChoice.ExactChoice(edb);
        RecipeChoice eibChoice = new RecipeChoice.ExactChoice(eib);
        RecipeChoice egbChoice = new RecipeChoice.ExactChoice(egb);

        // ── Enchanted Diamond Block: 9 × DIAMOND_BLOCK ────────────────────────
        NamespacedKey edbKey = new NamespacedKey(this, "enchanted_diamond_block");
        ShapedRecipe edbRecipe = new ShapedRecipe(edbKey, edb);
        edbRecipe.shape("DDD", "DDD", "DDD");
        edbRecipe.setIngredient('D', Material.DIAMOND_BLOCK);
        getServer().addRecipe(edbRecipe);

        // ── Enchanted Iron Block: 9 × IRON_BLOCK ─────────────────────────────
        NamespacedKey eibKey = new NamespacedKey(this, "enchanted_iron_block");
        ShapedRecipe eibRecipe = new ShapedRecipe(eibKey, eib);
        eibRecipe.shape("III", "III", "III");
        eibRecipe.setIngredient('I', Material.IRON_BLOCK);
        getServer().addRecipe(eibRecipe);

        // ── Enchanted Gold Block: 9 × GOLD_BLOCK ─────────────────────────────
        NamespacedKey egbKey = new NamespacedKey(this, "enchanted_gold_block");
        ShapedRecipe egbRecipe = new ShapedRecipe(egbKey, egb);
        egbRecipe.shape("GGG", "GGG", "GGG");
        egbRecipe.setIngredient('G', Material.GOLD_BLOCK);
        getServer().addRecipe(egbRecipe);

        // ── Ruby Silver Ring: corners=EDB, sides=EIB, center=EMERALD_BLOCK ────
        //   D I D
        //   I N I
        //   D I D
        NamespacedKey silverKey = new NamespacedKey(this, "ruby_silver_ring");
        ShapedRecipe silverRecipe = new ShapedRecipe(silverKey, createRubySilverRing(1));
        silverRecipe.shape("DID", "INI", "DID");
        silverRecipe.setIngredient('D', edbChoice);
        silverRecipe.setIngredient('I', eibChoice);
        silverRecipe.setIngredient('N', Material.EMERALD_BLOCK);
        getServer().addRecipe(silverRecipe);

        // ── Ruby Golden Ring: corners=EDB, sides=EGB, center=GOLDEN_APPLE ─────
        //   D G D
        //   G N G
        //   D G D
        NamespacedKey goldenKey = new NamespacedKey(this, "ruby_golden_ring");
        ShapedRecipe goldenRecipe = new ShapedRecipe(goldenKey, createRubyGoldenRing(1));
        goldenRecipe.shape("DGD", "GNG", "DGD");
        goldenRecipe.setIngredient('D', edbChoice);
        goldenRecipe.setIngredient('G', egbChoice);
        goldenRecipe.setIngredient('N', Material.GOLDEN_APPLE);
        getServer().addRecipe(goldenRecipe);

        getLogger().info("Registered 5 Power Rings recipes.");
    }

    // -------------------------------------------------------------------------
    // Passive effects (every 4 s / 80 ticks)
    // -------------------------------------------------------------------------

    /**
     * Passive ring scan — runs every 4 seconds (80 ticks).
     *
     * <ul>
     *   <li>Ruby Silver Ring → Speed I (if player does NOT also have a Ruby Golden Ring)</li>
     *   <li>Ruby Golden Ring → Speed II (takes priority; Silver is ignored when both present)</li>
     * </ul>
     *
     * Effect duration (200 ticks = 10 s) exceeds the 80-tick interval so it never flickers.
     */
    private void applyPassiveEffects() {
        for (Player player : getServer().getOnlinePlayers()) {
            boolean hasSilver = false, hasGolden = false;

            for (ItemStack item : player.getInventory().getContents()) {
                if (isRingType(item, "ruby_silver_ring")) hasSilver = true;
                if (isRingType(item, "ruby_golden_ring")) hasGolden = true;
                if (hasSilver && hasGolden) break;
            }

            if (hasGolden) {
                // Golden takes priority — Speed II, Silver ignored
                player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SPEED, 200, 1, true, false) // amp 1 = Speed II
                );
            } else if (hasSilver) {
                // Silver only — Speed I
                player.addPotionEffect(
                    new PotionEffect(PotionEffectType.SPEED, 200, 0, true, false) // amp 0 = Speed I
                );
            }
        }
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
