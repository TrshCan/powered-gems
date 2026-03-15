# Power Rings — Wiki

Welcome to the **Power Rings** plugin wiki. This page covers everything players need to know: crafting, ring effects, and active ability details.

---

## Table of Contents

- [Ingredient Blocks](#ingredient-blocks)
- [Crafting Rings](#crafting-rings)
- [Ring Effects](#ring-effects)
  - [Ruby Rings](#-ruby-rings)
  - [Diamond Rings](#-diamond-rings)
  - [Amethyst Rings](#-amethyst-rings)
  - [Onyx Rings](#-onyx-rings)
  - [Emerald Rings](#-emerald-rings)
  - [Sapphire Rings](#-sapphire-rings)
  - [Quartz Rings](#-quartz-rings)
  - [Amber Rings](#-amber-rings)
- [Priority Rule](#priority-rule)
- [AuraSkills Integration](#auraskills-integration)
- [Commands](#commands)

---

## Ingredient Blocks

Before crafting any ring, you need **ingredient blocks**. Each is made by filling the crafting grid with 9 of the base block:

| Ingredient | Recipe | Used for |
|---|---|---|
| **Enchanted Diamond Block** | 3×3 `Diamond Block` | Corners of all rings |
| **Enchanted Iron Block** | 3×3 `Iron Block` | Sides of **Silver** rings |
| **Enchanted Gold Block** | 3×3 `Gold Block` | Sides of **Golden** rings |

All ingredient blocks glow (enchantment glint) and cannot be placed, crafted with, enchanted, or combined in an anvil.

---

## Crafting Rings

All rings share the same grid structure — only the **center item** and **side ingredient** differ:

```
[ D ] [ S ] [ D ]       D = Enchanted Diamond Block
[ S ] [☆☆] [ S ]       S = Enchanted Iron Block  (Silver rings)
[ D ] [ S ] [ D ]           Enchanted Gold Block (Golden rings)
                        ☆ = Center item (unique per ring family)
```

| Ring Family | Center Item (Silver) | Center Item (Golden) |
|---|---|---|
| Ruby | `Redstone Block` | `Redstone Block` |
| Diamond | `Diamond Block` | `Diamond Block` |
| Amethyst | `Amethyst Block` | `Amethyst Block` |
| Onyx | `Coal Block` | `Coal Block` |
| Emerald | `Emerald Block` | `Emerald Block` |
| Sapphire | `Lapis Block` | `Lapis Block` |
| Quartz | `Quartz Block` | `Quartz Block` |
| Amber | `Resin Block` | `Resin Block` |

> Rings without a crafting recipe can be obtained with `/pg give <player> <ring_id>` (requires `poweredgems.admin`).

---

## Ring Effects

### 🔴 Ruby Rings
*Base item: Redstone*

#### Ruby Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Speed I (always active while in inventory) |
| **Active** | Strength II + Speed II for **30 seconds** |
| **Cooldown** | 60 seconds |

#### Ruby Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Strength I + Speed I |
| **Active** | **Bloodlust** — Strength IV + Speed III for 20 seconds, but drains 0.5 HP (❤ ¼) per second |
| **Cooldown** | 90 seconds |

---

### 💎 Diamond Rings
*Base item: Diamond*

#### Diamond Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Resistance I |
| **Active** | Absorption IV + Resistance II for **20 seconds** |
| **Cooldown** | 60 seconds |

#### Diamond Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Resistance II |
| **Active** | **Invulnerability** — take zero damage from all sources for **6 seconds** |
| **Cooldown** | 2 minutes |

---

### 💜 Amethyst Rings
*Base item: Amethyst Shard*

#### Amethyst Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Night Vision |
| **Active** | Levitation X for **1 second** (brief launch) |
| **Cooldown** | 30 seconds |

#### Amethyst Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Slow Falling |
| **Active** | **Phase Shift** — teleport up to 20 blocks in the direction you are looking |
| **Cooldown** | 30 seconds |

---

### ⚫ Onyx Rings
*Base item: Coal*

#### Onyx Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Haste I |
| **Active** | Fire Resistance for **30 seconds** |
| **Cooldown** | 60 seconds |

#### Onyx Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Fire Resistance |
| **Active** | **Smite** — strikes all hostile mobs within 7 blocks with lightning (passive mobs unaffected) |
| **Cooldown** | 60 seconds |

---

### 🟢 Emerald Rings
*Base item: Emerald*

#### Emerald Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Luck I |
| **Active** | Hero of the Village V for **30 seconds** + Luck V for **2 minutes** |
| **Cooldown** | 5 minutes |

#### Emerald Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Hero of the Village I |
| **Active** | **Greed** — refreshes the nearest Villager's trade stock and applies a 50% discount for 5 seconds |
| **Cooldown** | 10 minutes |

---

### 🔵 Sapphire Rings
*Base item: Lapis Lazuli — requires AuraSkills*

#### Sapphire Silver Ring
| Type | Effect |
|---|---|
| **Passive** | +5% bonus to all AuraSkills XP gained |
| **Active** | +10% additional AuraSkills XP boost for **15 seconds** |
| **Cooldown** | 60 seconds |

#### Sapphire Golden Ring
| Type | Effect |
|---|---|
| **Passive** | +10% bonus to all AuraSkills XP gained |
| **Active** | +20% additional AuraSkills XP boost for **30 seconds** |
| **Cooldown** | 5 minutes |

> If both Silver and Golden Sapphire rings are in your inventory, only the Golden passive applies (+10%), but the active boosts stack independently on top.

---

### ⬜ Quartz Rings
*Base item: Nether Quartz*

#### Quartz Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Speed II ⚠️ + **10% more incoming damage** (trade-off) |
| **Active** | Makes all nearby entities within 10 blocks **glow** for **10 seconds** |
| **Cooldown** | 60 seconds |

#### Quartz Golden Ring
| Type | Effect |
|---|---|
| **Passive** | Invisibility |
| **Active** | **Soul Flare** — launches all entities within 10 blocks away and inflicts Blindness |
| **Cooldown** | 60 seconds |

---

### 🟠 Amber Rings
*Base item: Resin Brick*

#### Amber Silver Ring
| Type | Effect |
|---|---|
| **Passive** | Full Knockback Resistance (via attribute modifier) |
| **Active** | Slowness V to all entities within **5 blocks** for **10 seconds** |
| **Cooldown** | 60 seconds |

#### Amber Golden Ring
| Type | Effect |
|---|---|
| **Passive** | +4 Max HP (+2 hearts, via attribute modifier) |
| **Active** | **Earthquake** — inflicts Slowness 255 on all hostile entities and players within 8 blocks for **5 seconds** |
| **Cooldown** | 60 seconds |

---

## Priority Rule

When a player has both the **Silver** and **Golden** ring of the same family in their inventory:

> ✅ **Golden passive takes priority** — Silver's passive is silently ignored.  
> Both rings' **actives** remain independently usable (separate cooldowns).

Rings of **different families** always stack together with no conflicts.

---

## AuraSkills Integration

The Sapphire rings integrate with [AuraSkills](https://www.spigotmc.org/resources/auraskills.81069/).

**Formula:**
```
Final XP = (Base XP × AuraSkills multipliers) × Ring Multiplier
```

The ring multiplier is applied to the final XP amount **after** all AuraSkills internal multipliers (XP boosts, potions, etc.) have already been applied.

If AuraSkills is not installed, Sapphire rings still work as items but their XP bonus is silently inactive.

---

## Ring Protection

All rings and ingredient blocks are **permanently protected** from vanilla interactions:

| Attempted action | Result |
|---|---|
| Right-clicking a ring on a block | Cancelled (uses active skill instead) |
| Placing rings/ingredients in the world | Blocked |
| Using rings as crafting ingredients | Result cleared |
| Putting rings in an anvil | Result cleared |
| Enchanting rings | Cancelled |

---

## Commands

| Command | Permission | Description |
|---|---|---|
| `/pg give <player> <ring_id> [amount]` | `poweredgems.admin` | Give a ring or ingredient to a player |

**Valid ring IDs:**
```
ruby_silver_ring        ruby_golden_ring
diamond_silver_ring     diamond_golden_ring
amethyst_silver_ring    amethyst_golden_ring
onyx_silver_ring        onyx_golden_ring
emerald_silver_ring     emerald_golden_ring
sapphire_silver_ring    sapphire_golden_ring
quartz_silver_ring      quartz_golden_ring
amber_silver_ring       amber_golden_ring

enchanted_diamond_block
enchanted_iron_block
enchanted_gold_block
```
