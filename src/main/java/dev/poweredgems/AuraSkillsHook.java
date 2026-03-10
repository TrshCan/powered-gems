package dev.poweredgems;

import dev.aurelium.auraskills.api.event.skill.XpGainEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.persistence.PersistentDataType;

/**
 * Optional AuraSkills integration.
 * Registered only when AuraSkills is detected on the server.
 *
 * <h3>Sapphire Ring XP Boost</h3>
 * <ul>
 *   <li>Sapphire Silver (passive): × 1.05</li>
 *   <li>Sapphire Golden (passive): × 1.10 (overrides Silver if both present)</li>
 *   <li>Sapphire Silver (active boost, 15 s): × 1.10 additional on top of passive</li>
 *   <li>Sapphire Golden (active boost, 30 s): × 1.20 additional on top of passive</li>
 * </ul>
 *
 * The formula per the user's request:
 *   {@code finalXp = (baseXp * auraSkillsMultipliers) * ringMultiplier}
 * Since {@link XpGainEvent#getAmount()} already includes AuraSkills internal multipliers,
 * we simply multiply that amount by the ring's bonus factor.
 */
public class AuraSkillsHook implements Listener {

    private final PowerRings plugin;

    public AuraSkillsHook(PowerRings plugin) {
        this.plugin = plugin;
    }

    /**
     * Intercepts XP gain and applies Sapphire ring multiplier.
     * Runs at HIGHEST priority so other plugins run first and our multiplier
     * is applied to the final amount.
     */
    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onXpGain(XpGainEvent event) {
        if (!(event.getPlayer() instanceof Player player)) return;

        double multiplier = getXpMultiplier(player);
        if (multiplier == 1.0) return;

        event.setAmount(event.getAmount() * multiplier);
    }

    /**
     * Calculates the total XP multiplier for the player's Sapphire rings.
     * Golden passive takes priority over Silver passive; active boosts stack on top.
     */
    private double getXpMultiplier(Player player) {
        boolean hasSilver = plugin.hasRingInInventory(player, RingType.SAPPHIRE_SILVER);
        boolean hasGolden = plugin.hasRingInInventory(player, RingType.SAPPHIRE_GOLDEN);

        double passiveMultiplier = 1.0;
        if (hasGolden)       passiveMultiplier = 1.10; // 10% (Golden takes priority)
        else if (hasSilver)  passiveMultiplier = 1.05; // 5%

        // Check if an active XP boost is running
        double activeMultiplier = 1.0;
        long now = System.currentTimeMillis();

        if (hasGolden) {
            long boostUntil = player.getPersistentDataContainer()
                .getOrDefault(plugin.sapphireGoldenBoostKey, PersistentDataType.LONG, 0L);
            if (now < boostUntil) activeMultiplier = 1.20; // active: ×1.20 additional
        } else if (hasSilver) {
            long boostUntil = player.getPersistentDataContainer()
                .getOrDefault(plugin.sapphireSilverBoostKey, PersistentDataType.LONG, 0L);
            if (now < boostUntil) activeMultiplier = 1.10; // active: ×1.10 additional
        }

        return passiveMultiplier * activeMultiplier;
    }
}
