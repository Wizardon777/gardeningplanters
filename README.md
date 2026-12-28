# Gardening Planters

![Minecraft](https://img.shields.io/badge/Minecraft-26.1.2-4c9a2a?style=flat-square&logo=minecraft&logoColor=white)
![NeoForge](https://img.shields.io/badge/NeoForge-26.1.2.130-d97724?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-blue?style=flat-square)
[![CurseForge](https://img.shields.io/curseforge/dt/1882693?style=flat-square&logo=curseforge&label=CurseForge&color=f16436)](https://www.curseforge.com/minecraft/mc-mods/gardening-planters)
[![GitHub Release](https://img.shields.io/github/v/release/Wizardon777/gardeningplanters?style=flat-square&logo=github&label=Release)](https://https://github.com)

**Gardening Planters** adds compact, RF-powered automated farming planters for **Minecraft 26.1.2 (NeoForge)**. Grow vanilla and modded crops, trees, flowers, fungi, aquatic plants, and custom datapack recipes inside a single block!

![Gardening Planters](https://media.forgecdn.net/attachments/2425/453/2026-12-17_22-47-01-png.png)

## Features

### Four Progressive Planter Tiers

* **Basic Planter** — 1.00x speed | 150,000 RF buffer | 50 RF/t
* **Hardened Planter** — 1.50x speed | 300,000 RF buffer | 90 RF/t
* **Reinforced Planter** — 2.25x speed | 600,000 RF buffer | 160 RF/t
* **Resonant Planter** — 3.50x speed | 1,200,000 RF buffer | 280 RF/t

### Hopping Variants

Craft any planter tier with a **Hopper** to create a **Hopping Planter** that automatically pushes harvested drops into chests, barrels, or pipes directly underneath.

### 3×3×2 Mega Planter Multiblock

Scale up to industrial farming with the **Mega Planter** — a 3×3×2 multiblock structure capable of growing up to **27 crops simultaneously** at **10.50x speed** with a **10,000,000 RF** internal buffer (160 RF/t per active crop, fully configurable):

* **Bottom Layer (3×3)**: **7× Mega Planter Base**, **1× Planter Power Hatch** (accepts RF energy), and **1× Planter Output Hatch** (auto-exports harvested drops to adjacent inventories/pipes).
* **Top Layer (3×3)**: **9× Glass** (automatically forms into a seamless connected glass dome once assembled).

### Modular Upgrades (up to 8 per standard slot + 1 Utility slot)

* **Speed Upgrade** — +20% growth speed (+25% RF/t) per upgrade.
* **Yield Upgrade** — +1 bonus primary drop (+25% RF/t) per upgrade.
* **Energy Efficiency Upgrade** — -15% multiplicative RF/t cost per upgrade.
* **Silk Harvest Upgrade** *(Utility Slot)* — Harvests intact blocks, raw ore blocks, melon blocks, and leaves instead of breaking them with the tool.
* **Void Overflow Upgrade** *(Utility Slot)* — Automatically discards excess drops when output slots are full so production never stalls.

### Mod & Integration Support

* **JEI** — Displays all valid plant, soil, harvest tool, normal output, and **Silk Harvest** output combinations with exact drop percentages, information pages for all upgrades, and a dedicated **Mega Planter Multiblock** 3D assembly preview and bill of materials.
* **Jade** — Live HUD overlay showing RF buffer/drain, active crop & soil, growth %, missing tools, and installed upgrades — including unified multiblock telemetry anywhere on a formed Mega Planter.
* **Broad Mod Compatibility** — Automatically supports modded crops, saplings, farmlands, harvest tools, and catalysts.

### Modpack & Datapack JSON Recipes

Modpack authors can add custom planter recipes under `data/<namespace>/planter_recipes/<name>.json` (supporting item IDs, `#item_tags`, custom `growth_ticks`, optional `tool`, and weighted chance outputs):

<details>
<summary>Example JSON Recipe</summary>

```json
{
  "plant": "minecraft:chorus_flower",
  "soil": "minecraft:end_stone",
  "tool": "minecraft:iron_hoe",
  "growth_ticks": 1200,
  "outputs": [
    { "item": "minecraft:chorus_fruit", "count": 3, "chance": 1.0 },
    { "item": "minecraft:chorus_flower", "count": 1, "chance": 0.35 }
  ]
}
```

</details>
