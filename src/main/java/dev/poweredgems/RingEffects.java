package dev.poweredgems;

import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.*;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.enchantment.PrepareItemEnchantEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MerchantRecipe;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.List;

/**
 * Handles all ring passive effects (4-second tick) and active effects (right-click).
 *
 * <h3>Passive logic</h3>
 * Rings are grouped by family. If a player has both a Silver and Golden ring of the
 * same family, the Golden passive takes priority and Silver is silently ignored.
 * Rings of different families always stack independently.
 *
 * <h3>Active logic</h3>
 * Each ring has a per-player cooldown stored as a {@code Long} timestamp in the
 * player's PersistentDataContainer under the key {@code ring_cd_<pdcKey>}.
 */
public class RingEffects implements Listener {

    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final PowerRings plugin;

    /** Attribute modifier NamespacedKey for Amber Silver's knockback resistance. */
    private final NamespacedKey kbResKey;
    /** Attribute modifier NamespacedKey for Amber Golden's max health bonus. */
    private final NamespacedKey maxHpKey;
    /** PDC key on player: Diamond Golden invulnerability expiry. */
    private final NamespacedKey invulnKey;
    /** PDC key on player: Bloodlust (Ruby Golden active) expiry. */
    private final NamespacedKey bloodlustKey;

    public RingEffects(PowerRings plugin) {
        this.plugin      = plugin;
        this.kbResKey    = new NamespacedKey(plugin, "amber_silver_kb_res");
        this.maxHpKey    = new NamespacedKey(plugin, "amber_golden_max_hp");
        this.invulnKey   = new NamespacedKey(plugin, "diamond_golden_invuln");
        this.bloodlustKey = new NamespacedKey(plugin, "ruby_golden_bloodlust");
    }

    // =========================================================================
    // Passive effects — called from PowerRings' 4-second repeating task
    // =========================================================================

    public void applyPassiveEffects() {
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            if (plugin.isUsageEnabled(RingType.RUBY_SILVER)   || plugin.isUsageEnabled(RingType.RUBY_GOLDEN))   applyRubyPassive(player);
            if (plugin.isUsageEnabled(RingType.DIAMOND_SILVER) || plugin.isUsageEnabled(RingType.DIAMOND_GOLDEN)) applyDiamondPassive(player);
            if (plugin.isUsageEnabled(RingType.AMETHYST_SILVER)|| plugin.isUsageEnabled(RingType.AMETHYST_GOLDEN))applyAmethystPassive(player);
            if (plugin.isUsageEnabled(RingType.ONYX_SILVER)   || plugin.isUsageEnabled(RingType.ONYX_GOLDEN))   applyOnyxPassive(player);
            if (plugin.isUsageEnabled(RingType.EMERALD_SILVER) || plugin.isUsageEnabled(RingType.EMERALD_GOLDEN)) applyEmeraldPassive(player);
            // Sapphire passive is handled in AuraSkillsHook (XpGainEvent)
            if (plugin.isUsageEnabled(RingType.QUARTZ_SILVER)  || plugin.isUsageEnabled(RingType.QUARTZ_GOLDEN))  applyQuartzPassive(player);
            applyAmberPassive(player); // has internal usage checks per type
        }
    }

    // ── Ruby: Speed I (silver) / Strength I + Speed I (golden) ──────────────
    private void applyRubyPassive(Player p) {
        boolean silver = plugin.isUsageEnabled(RingType.RUBY_SILVER)  && has(p, RingType.RUBY_SILVER);
        boolean golden = plugin.isUsageEnabled(RingType.RUBY_GOLDEN)  && has(p, RingType.RUBY_GOLDEN);
        if (golden) {
            pot(p, PotionEffectType.SPEED, 200, 0);
            pot(p, PotionEffectType.STRENGTH, 200, 0);
        } else if (silver) {
            pot(p, PotionEffectType.SPEED, 200, 0);
        }
    }

    // ── Diamond: Resistance I (silver) / Resistance II (golden) ─────────────
    private void applyDiamondPassive(Player p) {
        boolean silver = plugin.isUsageEnabled(RingType.DIAMOND_SILVER) && has(p, RingType.DIAMOND_SILVER);
        boolean golden = plugin.isUsageEnabled(RingType.DIAMOND_GOLDEN) && has(p, RingType.DIAMOND_GOLDEN);
        if (golden)      pot(p, PotionEffectType.RESISTANCE, 200, 1);
        else if (silver) pot(p, PotionEffectType.RESISTANCE, 200, 0);
    }

    // ── Amethyst: Night Vision (silver) / Slow Falling (golden) ─────────────
    private void applyAmethystPassive(Player p) {
        if (plugin.isUsageEnabled(RingType.AMETHYST_SILVER) && has(p, RingType.AMETHYST_SILVER)) pot(p, PotionEffectType.NIGHT_VISION, 300, 0);
        if (plugin.isUsageEnabled(RingType.AMETHYST_GOLDEN) && has(p, RingType.AMETHYST_GOLDEN)) pot(p, PotionEffectType.SLOW_FALLING, 200, 0);
    }

    // ── Onyx: Haste I (silver) / Fire Resistance (golden) ───────────────────
    private void applyOnyxPassive(Player p) {
        boolean silver = plugin.isUsageEnabled(RingType.ONYX_SILVER) && has(p, RingType.ONYX_SILVER);
        boolean golden = plugin.isUsageEnabled(RingType.ONYX_GOLDEN) && has(p, RingType.ONYX_GOLDEN);
        if (golden)      pot(p, PotionEffectType.FIRE_RESISTANCE, 200, 0);
        else if (silver) pot(p, PotionEffectType.HASTE, 200, 0);
        // Onyx Golden gives Fire Resistance as passive, Onyx Silver gives Haste
    }

    // ── Emerald: Luck I (silver) / Hero of Village I (golden) ───────────────
    private void applyEmeraldPassive(Player p) {
        boolean silver = plugin.isUsageEnabled(RingType.EMERALD_SILVER) && has(p, RingType.EMERALD_SILVER);
        boolean golden = plugin.isUsageEnabled(RingType.EMERALD_GOLDEN) && has(p, RingType.EMERALD_GOLDEN);
        // Different effects — both can coexist (different families conceptually separate)
        if (silver) pot(p, PotionEffectType.LUCK, 200, 0);
        if (golden) pot(p, PotionEffectType.HERO_OF_THE_VILLAGE, 200, 0);
    }

    // ── Quartz: Speed II + 10% damage taken (silver) / Invisibility (golden) ─
    private void applyQuartzPassive(Player p) {
        boolean silver = plugin.isUsageEnabled(RingType.QUARTZ_SILVER) && has(p, RingType.QUARTZ_SILVER);
        boolean golden = plugin.isUsageEnabled(RingType.QUARTZ_GOLDEN) && has(p, RingType.QUARTZ_GOLDEN);
        if (silver) pot(p, PotionEffectType.SPEED, 200, 1); // Speed II
        if (golden) pot(p, PotionEffectType.INVISIBILITY, 200, 0);
        // Quartz Silver's +10% damage-taken debuff is handled in onEntityDamage
    }

    // ── Amber: Knockback Resistance (silver) / +4 max HP (golden) ────────────
    private void applyAmberPassive(Player p) {
        applyKnockbackResistance(p, plugin.isUsageEnabled(RingType.AMBER_SILVER) && has(p, RingType.AMBER_SILVER));
        applyMaxHealthBonus(p,       plugin.isUsageEnabled(RingType.AMBER_GOLDEN) && has(p, RingType.AMBER_GOLDEN));
    }

    // ── Attribute helpers ────────────────────────────────────────────────────

    private void applyKnockbackResistance(Player p, boolean shouldHave) {
        Attribute attrType = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.knockback_resistance"));
        if (attrType == null) return;
        AttributeInstance attr = p.getAttribute(attrType);
        if (attr == null) return;
        boolean has = attr.getModifiers().stream()
                .anyMatch(m -> kbResKey.equals(m.getKey()));
        if (shouldHave && !has) {
            attr.addModifier(new AttributeModifier(kbResKey, 1.0, AttributeModifier.Operation.ADD_NUMBER));
        } else if (!shouldHave && has) {
            attr.getModifiers().stream()
                .filter(m -> kbResKey.equals(m.getKey()))
                .forEach(attr::removeModifier);
        }
    }

    private void applyMaxHealthBonus(Player p, boolean shouldHave) {
        Attribute attrType = Registry.ATTRIBUTE.get(NamespacedKey.minecraft("generic.max_health"));
        if (attrType == null) return;
        AttributeInstance attr = p.getAttribute(attrType);
        if (attr == null) return;
        boolean has = attr.getModifiers().stream()
                .anyMatch(m -> maxHpKey.equals(m.getKey()));
        if (shouldHave && !has) {
            attr.addModifier(new AttributeModifier(maxHpKey, 4.0, AttributeModifier.Operation.ADD_NUMBER));
        } else if (!shouldHave && has) {
            attr.getModifiers().stream()
                .filter(m -> maxHpKey.equals(m.getKey()))
                .forEach(attr::removeModifier);
        }
    }

    // =========================================================================
    // Damage event listeners
    // =========================================================================

    @EventHandler(ignoreCancelled = true)
    public void onEntityDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;

        // Diamond Golden: invulnerability active
        long invuln = player.getPersistentDataContainer()
            .getOrDefault(invulnKey, PersistentDataType.LONG, 0L);
        if (System.currentTimeMillis() < invuln) {
            event.setCancelled(true);
            return;
        }

        // Quartz Silver: +10% incoming damage (only when not also wearing Quartz Golden)
        if (has(player, RingType.QUARTZ_SILVER) && !has(player, RingType.QUARTZ_GOLDEN)) {
            event.setDamage(event.getDamage() * 1.10);
        }

        // Ruby Golden Bloodlust: drain 0.5 HP/tick (handled separately via scheduler)
    }

    // =========================================================================
    // Ring protection — prevent vanilla usage of ring/ingredient items
    // =========================================================================

    /**
     * Cancels ALL vanilla interactions when holding a ring or ingredient block.
     * This prevents REDSTONE-based rings being placed as dust, coal being used, etc.
     * The active skill logic runs after the cancel so our custom handling still fires.
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) return;

        Player    player  = event.getPlayer();
        ItemStack hand    = player.getInventory().getItemInMainHand();
        String    typeKey = plugin.getRingTypeKey(hand);

        // Cancel vanilla usage for ANY ring or ingredient item (block placement,
        // eating, item use, etc.)
        if (typeKey != null) {
            event.setCancelled(true);
        }

        // Only dispatch active skill on right-click
        if (event.getAction() != Action.RIGHT_CLICK_AIR
                && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        if (typeKey == null) return;

        RingType type = RingType.fromKey(typeKey);
        if (type == null) return; // ingredient block — no active skill assigned

        if (!plugin.isUsageEnabled(type)) {
            player.sendMessage(MM.deserialize(
                PowerRings.PREFIX + "<red>That ring's effects are currently disabled."));
            return;
        }

        activateRing(player, type);
    }

    /** Safety net: prevent placing ingredient blocks (DIAMOND_BLOCK etc.) in the world. */
    @EventHandler(ignoreCancelled = true)
    public void onBlockPlace(BlockPlaceEvent event) {
        // Use player's actual hand item — more reliable than event.getItemInHand()
        ItemStack hand = event.getPlayer().getInventory().getItemInMainHand();
        if (plugin.getRingTypeKey(hand) != null) {
            event.setCancelled(true);
        }
    }

    /** Prevents rings/ingredients from being used as crafting table ingredients. */
    @EventHandler
    public void onPrepareItemCraft(PrepareItemCraftEvent event) {
        org.bukkit.inventory.Recipe recipe = event.getRecipe();
        if (recipe instanceof Keyed keyed) {
            if (keyed.getKey().getNamespace().equalsIgnoreCase(plugin.getName())) {
                return;
            }
        }

        // Fallback for custom items not registered via standard Keyed recipes (if any)
        ItemStack result = event.getInventory().getResult();
        if (result != null && plugin.getRingTypeKey(result) != null) {
            return;
        }

        for (ItemStack item : event.getInventory().getMatrix()) {
            if (item != null && plugin.getRingTypeKey(item) != null) {
                event.getInventory().setResult(new ItemStack(Material.AIR));
                return;
            }
        }
    }

    /** Prevents rings/ingredients from being renamed or combined in an anvil. */
    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack left  = event.getInventory().getItem(0);
        ItemStack right = event.getInventory().getItem(1);
        if ((left  != null && plugin.getRingTypeKey(left)  != null)
         || (right != null && plugin.getRingTypeKey(right) != null)) {
            event.setResult(new ItemStack(Material.AIR));
        }
    }

    /** Prevents rings/ingredients from being enchanted at an enchanting table. */
    @EventHandler
    public void onPrepareEnchant(PrepareItemEnchantEvent event) {
        if (plugin.getRingTypeKey(event.getItem()) != null) {
            event.setCancelled(true);
        }
    }

    private void activateRing(Player player, RingType type) {
        String cdKey = "ring_cd_" + type.pdcKey;
        NamespacedKey nsKey = new NamespacedKey(plugin, cdKey);

        int cooldownSecs = getCooldownSecs(type);
        long now         = System.currentTimeMillis();
        long cdUntil     = player.getPersistentDataContainer()
            .getOrDefault(nsKey, PersistentDataType.LONG, 0L);

        if (now < cdUntil) {
            long secsLeft = (long) Math.ceil((cdUntil - now) / 1000.0);
            player.sendMessage(MM.deserialize(
                PowerRings.PREFIX + "<red>You must wait <white>" + secsLeft + "s<red>!"));
            return;
        }

        // Dispatch to ring-specific handler
        boolean activated = switch (type) {
            case RUBY_SILVER     -> activeRubySilver(player);
            case DIAMOND_SILVER  -> activeDiamondSilver(player);
            case AMETHYST_SILVER -> activeAmethystSilver(player);
            case ONYX_SILVER     -> activeOnyxSilver(player);
            case EMERALD_SILVER  -> activeEmeraldSilver(player);
            case SAPPHIRE_SILVER -> activeSapphireSilver(player);
            case QUARTZ_SILVER   -> activeQuartzSilver(player);
            case AMBER_SILVER    -> activeAmberSilver(player);
            case RUBY_GOLDEN     -> activeRubyGolden(player);
            case DIAMOND_GOLDEN  -> activeDiamondGolden(player);
            case AMETHYST_GOLDEN -> activeAmethystGolden(player);
            case ONYX_GOLDEN     -> activeOnyxGolden(player);
            case EMERALD_GOLDEN  -> activeEmeraldGolden(player);
            case SAPPHIRE_GOLDEN -> activeSapphireGolden(player);
            case QUARTZ_GOLDEN   -> activeQuartzGolden(player);
            case AMBER_GOLDEN    -> activeAmberGolden(player);
        };

        if (activated) {
            player.getPersistentDataContainer()
                .set(nsKey, PersistentDataType.LONG, now + (cooldownSecs * 1000L));
        }
    }

    // ── Active implementations ────────────────────────────────────────────────

    // Ruby Silver: Strength II (30s) + Speed II (30s)
    private boolean activeRubySilver(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 600, 1, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,    600, 1, true, true));
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<yellow>Strength II + Speed II for <gold>30s<yellow>!"));
        return true;
    }

    // Diamond Silver: Absorption IV (20s) + Resistance II (20s)
    private boolean activeDiamondSilver(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.ABSORPTION, 400, 3, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.RESISTANCE, 400, 1, true, true));
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<yellow>Absorption IV + Resistance II for <gold>20s<yellow>!"));
        return true;
    }

    // Amethyst Silver: Levitation X (1s)
    private boolean activeAmethystSilver(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.LEVITATION, 20, 9, true, true));
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<light_purple>Phase launched!"));
        return true;
    }

    // Onyx Silver: Fire Resistance (30s)
    private boolean activeOnyxSilver(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.FIRE_RESISTANCE, 600, 0, true, true));
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<gray>Fire Resistance for <gold>30s<gray>!"));
        return true;
    }

    // Emerald Silver: Hero of Village V (30s) + Luck V (2m)
    private boolean activeEmeraldSilver(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.HERO_OF_THE_VILLAGE, 600,  4, true, true));
        p.addPotionEffect(new PotionEffect(PotionEffectType.LUCK,                2400, 4, true, true));
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<green>Hero of the Village V (30s) + Luck V (2m)!"));
        return true;
    }

    // Sapphire Silver: Activate +10% XP boost for 15s
    private boolean activeSapphireSilver(Player p) {
        long until = System.currentTimeMillis() + 15_000L;
        p.getPersistentDataContainer().set(plugin.sapphireSilverBoostKey, PersistentDataType.LONG, until);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<aqua>Skill XP Boost +10% for <gold>15s<aqua>!"));
        return true;
    }

    // Quartz Silver: Glow on nearby entities within 10 blocks (10s)
    private boolean activeQuartzSilver(Player p) {
        Location loc    = p.getLocation();
        int      ticks  = 200; // 10s
        List<Entity> nearby = new ArrayList<>(p.getWorld().getNearbyEntities(loc, 10, 10, 10));
        for (Entity e : nearby) {
            if (e == p) continue;
            e.setGlowing(true);
        }
        // Schedule removal
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            for (Entity e : nearby) {
                if (e.isValid()) e.setGlowing(false);
            }
        }, ticks);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<white>Enemies revealed for <gold>10s<white>!"));
        return true;
    }

    // Amber Silver: Slowness V to all entities within 5 blocks (10s)
    private boolean activeAmberSilver(Player p) {
        for (Entity e : p.getWorld().getNearbyEntities(p.getLocation(), 5, 5, 5)) {
            if (e == p || !(e instanceof LivingEntity living)) continue;
            living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 200, 4, true, true));
        }
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<yellow>Shockwave! Nearby enemies slowed!"));
        return true;
    }

    // Ruby Golden: Bloodlust — Str IV + Spd III for 20s, drain 0.5 HP/s
    private boolean activeRubyGolden(Player p) {
        p.addPotionEffect(new PotionEffect(PotionEffectType.STRENGTH, 400, 3, true, true)); // Str IV
        p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED,    400, 2, true, true)); // Spd III

        long expires = System.currentTimeMillis() + 20_000L;
        p.getPersistentDataContainer().set(bloodlustKey, PersistentDataType.LONG, expires);

        // Drain task: 0.5 HP every second (every 20 ticks)
        new BukkitRunnable() {
            @Override
            public void run() {
                if (!p.isOnline()) { cancel(); return; }
                long ex = p.getPersistentDataContainer()
                    .getOrDefault(bloodlustKey, PersistentDataType.LONG, 0L);
                if (System.currentTimeMillis() >= ex) { cancel(); return; }
                double hp = p.getHealth() - 1.0; // 1.0 = 0.5 hearts = 0.5 HP
                if (hp <= 0) { p.setHealth(0.0); cancel(); return; }
                p.setHealth(hp);
            }
        }.runTaskTimer(plugin, 20L, 20L);

        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<red>BLOODLUST activated! Str IV + Speed III (20s) — draining HP!"));
        return true;
    }

    // Diamond Golden: Invulnerability (6s) — cancels all damage
    private boolean activeDiamondGolden(Player p) {
        long until = System.currentTimeMillis() + 6_000L;
        p.getPersistentDataContainer().set(invulnKey, PersistentDataType.LONG, until);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<aqua>INVULNERABLE for <gold>6s<aqua>!"));
        return true;
    }

    // Amethyst Golden: Phase Shift — teleport to look direction (max 20 blocks)
    private boolean activeAmethystGolden(Player p) {
        RayTraceResult result = p.getWorld().rayTraceBlocks(
            p.getEyeLocation(), p.getEyeLocation().getDirection(), 20.0);
        Location dest;
        if (result != null && result.getHitBlock() != null) {
            // Teleport to the face of the hit block
            dest = result.getHitBlock().getLocation()
                .add(result.getHitBlockFace() != null ? result.getHitBlockFace().getDirection() : new org.bukkit.util.Vector(0, 1, 0));
        } else {
            // No block hit — teleport 20 blocks forward
            dest = p.getEyeLocation().add(p.getEyeLocation().getDirection().multiply(20));
        }
        dest.setYaw(p.getLocation().getYaw());
        dest.setPitch(p.getLocation().getPitch());
        p.teleport(dest);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<light_purple>Phase Shift!"));
        return true;
    }

    // Onyx Golden: Smite — lightning on hostile mobs within 7 blocks (excludes passive mobs)
    private boolean activeOnyxGolden(Player p) {
        int struck = 0;
        for (Entity e : p.getWorld().getNearbyEntities(p.getLocation(), 7, 7, 7)) {
            if (!(e instanceof Monster)) continue; // Only mobs implementing Monster interface
            p.getWorld().strikeLightning(e.getLocation());
            struck++;
        }
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<gray>SMITE! Struck <white>" + struck + "<gray> hostile mob(s) with lightning!"));
        return true;
    }

    // Emerald Golden: Greed — refresh nearest Villager trades + 50% discount for 5s
    private boolean activeEmeraldGolden(Player p) {
        Villager nearest = null;
        double bestDist  = Double.MAX_VALUE;
        for (Entity e : p.getWorld().getNearbyEntities(p.getLocation(), 20, 20, 20)) {
            if (!(e instanceof Villager v)) continue;
            double d = v.getLocation().distanceSquared(p.getLocation());
            if (d < bestDist) { bestDist = d; nearest = v; }
        }
        if (nearest == null) {
            p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<red>No Villager nearby!"));
            return false;
        }

        // Refresh trade uses and apply 50% discount
        final Villager villager = nearest;
        List<MerchantRecipe> original = new ArrayList<>(villager.getRecipes());
        List<MerchantRecipe> discounted = new ArrayList<>();
        for (MerchantRecipe r : original) {
            MerchantRecipe mod = new MerchantRecipe(
                r.getResult(), r.getUses(), Integer.MAX_VALUE,
                r.hasExperienceReward(), r.getVillagerExperience(),
                0.5f, // 50% discount
                r.getDemand(), r.getSpecialPrice());
            for (ItemStack ing : r.getIngredients()) mod.addIngredient(ing);
            discounted.add(mod);
        }
        villager.setRecipes(discounted);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<green>GREED! Villager trades refreshed with 50% discount for <gold>5s<green>!"));

        // Restore original recipes after 5 seconds
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
            if (villager.isValid()) villager.setRecipes(original);
        }, 100L); // 5s = 100 ticks
        return true;
    }

    // Sapphire Golden: Activate +20% XP boost for 30s
    private boolean activeSapphireGolden(Player p) {
        long until = System.currentTimeMillis() + 30_000L;
        p.getPersistentDataContainer().set(plugin.sapphireGoldenBoostKey, PersistentDataType.LONG, until);
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<aqua>Skill XP Boost +20% for <gold>30s<aqua>!"));
        return true;
    }

    // Quartz Golden: Soul Flare — knockback + Blindness (10 blocks)
    private boolean activeQuartzGolden(Player p) {
        Location loc = p.getLocation();
        for (Entity e : p.getWorld().getNearbyEntities(loc, 10, 10, 10)) {
            if (e == p) continue;
            // Knockback away from player
            org.bukkit.util.Vector dir = e.getLocation().toVector()
                .subtract(loc.toVector()).normalize().multiply(2.5).setY(0.4);
            e.setVelocity(dir);
            if (e instanceof LivingEntity living) {
                living.addPotionEffect(new PotionEffect(PotionEffectType.BLINDNESS, 100, 0, true, true));
            }
        }
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<white>SOUL FLARE! Shockwave released!"));
        return true;
    }

    // Amber Golden: Earthquake — Slowness 255 on nearby enemies (5s)
    private boolean activeAmberGolden(Player p) {
        for (Entity e : p.getWorld().getNearbyEntities(p.getLocation(), 8, 8, 8)) {
            if (e == p || !(e instanceof LivingEntity living)) continue;
            if (!(e instanceof Monster) && !(e instanceof Player)) continue;
            living.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 100, 254, true, true));
        }
        p.sendMessage(MM.deserialize(PowerRings.PREFIX + "<yellow>EARTHQUAKE! Nearby enemies frozen for <gold>5s<yellow>!"));
        return true;
    }

    // =========================================================================
    // Cooldown table (seconds)
    // =========================================================================

    private int getCooldownSecs(RingType type) {
        return switch (type) {
            case RUBY_SILVER     -> 60;
            case DIAMOND_SILVER  -> 60;
            case AMETHYST_SILVER -> 30;
            case ONYX_SILVER     -> 60;
            case EMERALD_SILVER  -> 300; // 5 minutes
            case SAPPHIRE_SILVER -> 60;
            case QUARTZ_SILVER   -> 60;
            case AMBER_SILVER    -> 60;
            case RUBY_GOLDEN     -> 90;
            case DIAMOND_GOLDEN  -> 120; // 2 minutes
            case AMETHYST_GOLDEN -> 30;
            case ONYX_GOLDEN     -> 60;
            case EMERALD_GOLDEN  -> 600; // 10 minutes
            case SAPPHIRE_GOLDEN -> 300; // 5 minutes
            case QUARTZ_GOLDEN   -> 60;
            case AMBER_GOLDEN    -> 60;
        };
    }

    // =========================================================================
    // Helpers
    // =========================================================================

    /** Returns true if the player has the given ring type anywhere in their inventory. */
    private boolean has(Player player, RingType type) {
        return plugin.hasRingInInventory(player, type);
    }

    /** Applies a potion effect with ambient=true, particles=false (non-intrusive). */
    private void pot(Player p, PotionEffectType type, int durationTicks, int amplifier) {
        p.addPotionEffect(new PotionEffect(type, durationTicks, amplifier, true, false));
    }
}
