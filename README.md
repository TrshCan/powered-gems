# ⚒️ Power Rings

A Paper plugin for Minecraft 1.21.4 that adds **16 craftable rings** with unique passive and active abilities, powered by custom items and PersistentData.

[![Version](https://img.shields.io/badge/version-1.0.2-gold)](https://github.com/Lemoinie/power-rings/releases)
[![Paper](https://img.shields.io/badge/Paper-1.21.4-blue)](https://papermc.io/)

## Features

- 🔶 **8 ring families** × 2 tiers (Silver / Golden) = **16 unique rings**
- ✨ Custom 3D models via included **resource pack**
- ⚡ **Passive effects** applied automatically every 4 seconds
- 🖱️ **Active abilities** triggered by right-clicking your ring (with cooldowns)
- 🔗 Optional **AuraSkills** integration for Sapphire ring XP boosts
- 🛡️ Rings are fully protected — cannot be placed, crafted with, enchanted, or anvil'd

## Installation

1. Drop `power-rings-1.0.2.jar` into your `plugins/` folder
2. Install the **PowerRings resource pack** on your server  
3. (Optional) Install [AuraSkills](https://www.spigotmc.org/resources/auraskills.81069/) for Sapphire ring XP bonuses
4. Restart the server

## Commands & Permissions

| Command | Permission | Description |
|---|---|---|
| `/pg give <player> <ring_id> [amount]` | `poweredgems.admin` | Give a ring to a player |

**Tab-completion** suggests online player names and all valid ring/ingredient IDs.

## Crafting Overview

See the full **[Wiki](../../wiki)** for grid layouts and all ring effects.

**Step 1 — Craft ingredient blocks (3×3 of the base block):**
- `Enchanted Diamond Block` → 9 × Diamond Block
- `Enchanted Iron Block` → 9 × Iron Block  
- `Enchanted Gold Block` → 9 × Gold Block

**Step 2 — Craft rings (corners = Enchanted Diamond Block, sides = Iron/Gold):**
```
Silver rings:  D I D    Golden rings:  D G D
               I ☆ I                   G ☆ G
               D I D                   D G D
D = Enchanted Diamond Block
I = Enchanted Iron Block (Silver)
G = Enchanted Gold Block (Golden)
☆ = Unique center item per ring family
```

## Ring Quick Reference

| Ring | Passive | Active | CD |
|---|---|---|---|
| Ruby Silver | Speed I | Strength II + Speed II (30s) | 60s |
| Ruby Golden | Strength I + Speed I | Bloodlust: Str IV + Spd III (20s, HP drain) | 90s |
| Diamond Silver | Resistance I | Absorption IV + Resistance II (20s) | 60s |
| Diamond Golden | Resistance II | Invulnerability (6s) | 2m |
| Amethyst Silver | Night Vision | Levitation X (1s) | 30s |
| Amethyst Golden | Slow Falling | Phase Shift: teleport 20 blocks | 30s |
| Onyx Silver | Haste I | Fire Resistance (30s) | 60s |
| Onyx Golden | Fire Resistance | Smite on nearby hostile mobs | 60s |
| Emerald Silver | Luck I | Hero of Village V (30s) + Luck V (2m) | 5m |
| Emerald Golden | Hero of Village I | Greed: refresh villager trades (50% off, 5s) | 10m |
| Sapphire Silver | +5% AuraSkills XP | +10% XP boost (15s) | 60s |
| Sapphire Golden | +10% AuraSkills XP | +20% XP boost (30s) | 5m |
| Quartz Silver | Speed II / +10% dmg taken | Glow nearby entities (10s) | 60s |
| Quartz Golden | Invisibility | Soul Flare: knockback + Blindness | 60s |
| Amber Silver | Knockback Resistance | Slowness V area (5 blocks, 10s) | 60s |
| Amber Golden | +4 Max HP | Earthquake: freeze nearby enemies (5s) | 60s |

Full details → **[Wiki](../../wiki)**

## Building from Source

```bash
git clone https://github.com/Lemoinie/power-rings
cd power-rings
./gradlew build
# Output: build/libs/power-rings-1.0.2.jar
```

## License

MIT