package dev.poweredgems;

import org.bukkit.Material;

/**
 * Central registry of all 16 Power Rings.
 * Each constant encodes the PDC type key, display name, and base material
 * required to match the resource pack's custom_name model selector.
 */
public enum RingType {

    // ── Silver rings ─────────────────────────────────────────────────────────
    RUBY_SILVER       ("ruby_silver_ring",       "Ruby Silver Ring",       Material.REDSTONE,      "ruby"),
    DIAMOND_SILVER    ("diamond_silver_ring",    "Diamond Silver Ring",    Material.DIAMOND,       "diamond"),
    AMETHYST_SILVER   ("amethyst_silver_ring",   "Amethyst Silver Ring",  Material.AMETHYST_SHARD,"amethyst"),
    ONYX_SILVER       ("onyx_silver_ring",       "Onyx Silver Ring",       Material.COAL,          "onyx"),
    EMERALD_SILVER    ("emerald_silver_ring",    "Emerald Silver Ring",    Material.EMERALD,       "emerald"),
    SAPPHIRE_SILVER   ("sapphire_silver_ring",   "Sapphire Silver Ring",  Material.LAPIS_LAZULI,  "sapphire"),
    QUARTZ_SILVER     ("quartz_silver_ring",     "Quartz Silver Ring",     Material.QUARTZ,        "quartz"),
    AMBER_SILVER      ("amber_silver_ring",      "Amber Silver Ring",      Material.RESIN_BRICK,   "amber"),

    // ── Golden rings ──────────────────────────────────────────────────────────
    RUBY_GOLDEN       ("ruby_golden_ring",       "Ruby Golden Ring",       Material.REDSTONE,      "ruby"),
    DIAMOND_GOLDEN    ("diamond_golden_ring",    "Diamond Golden Ring",    Material.DIAMOND,       "diamond"),
    AMETHYST_GOLDEN   ("amethyst_golden_ring",   "Amethyst Golden Ring",  Material.AMETHYST_SHARD,"amethyst"),
    ONYX_GOLDEN       ("onyx_golden_ring",       "Onyx Golden Ring",       Material.COAL,          "onyx"),
    EMERALD_GOLDEN    ("emerald_golden_ring",    "Emerald Golden Ring",    Material.EMERALD,       "emerald"),
    SAPPHIRE_GOLDEN   ("sapphire_golden_ring",   "Sapphire Golden Ring",  Material.LAPIS_LAZULI,  "sapphire"),
    QUARTZ_GOLDEN     ("quartz_golden_ring",     "Quartz Golden Ring",     Material.QUARTZ,        "quartz"),
    AMBER_GOLDEN      ("amber_golden_ring",      "Amber Golden Ring",      Material.RESIN_BRICK,   "amber");

    // ─────────────────────────────────────────────────────────────────────────

    /** Value stored in the item's PersistentDataContainer under {@code ring_type}. */
    public final String pdcKey;
    /**
     * Exact display name used in {@code meta.displayName()}.
     * Must match the resource pack {@code custom_name} selector exactly (no color, default italic).
     */
    public final String displayName;
    /** Bukkit material for the base ItemStack. */
    public final Material material;
    /** Ring family name (e.g. "ruby", "diamond") — shared between Silver and Golden of the same type. */
    public final String family;

    RingType(String pdcKey, String displayName, Material material, String family) {
        this.pdcKey      = pdcKey;
        this.displayName = displayName;
        this.material    = material;
        this.family      = family;
    }

    /** Returns whether this is a Golden-tier ring. */
    public boolean isGolden() {
        return pdcKey.endsWith("_golden_ring");
    }

    /** Returns the complementary tier for this ring family (Golden → Silver, Silver → Golden). */
    public RingType complement() {
        if (isGolden()) {
            for (RingType t : values()) {
                if (t.family.equals(family) && !t.isGolden()) return t;
            }
        } else {
            for (RingType t : values()) {
                if (t.family.equals(family) && t.isGolden()) return t;
            }
        }
        return this;
    }

    /** Looks up a RingType by its PDC key string, or null if not found. */
    public static RingType fromKey(String key) {
        for (RingType t : values()) {
            if (t.pdcKey.equals(key)) return t;
        }
        return null;
    }
}
