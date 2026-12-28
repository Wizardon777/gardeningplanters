# Gardening Planters

**Gardening Planters** adds compact, RF-powered automated farming planters for **Minecraft 26.1.2 (NeoForge)**. Grow vanilla and modded crops, trees, flowers, fungi, aquatic plants, and custom datapack recipes inside a single block!

---

## Features

* **Four Progressive Tiers**:
  * **Basic Planter** (`1.00x` speed, `150,000 RF`, `50 RF/t`)
  * **Hardened Planter** (`1.50x` speed, `300,000 RF`, `90 RF/t`)
  * **Reinforced Planter** (`2.25x` speed, `600,000 RF`, `160 RF/t`)
  * **Resonant Planter** (`3.50x` speed, `1,200,000 RF`, `280 RF/t`)
* **Hopping Variants**: Craft any tier with a Hopper to create a **Hopping Planter** that automatically pushes harvested drops into inventories below.
* **Modular Upgrades (up to 8 per slot)**:
  * **Speed Upgrade**: `+20%` growth speed (`+25%` RF/t) per upgrade.
  * **Yield Upgrade**: `+1` bonus primary drop (`+25%` RF/t) per upgrade.
  * **Energy Efficiency Upgrade**: `-15%` multiplicative RF/t cost per upgrade.
* **Mod & Integration Support**:
  * **JEI**: Displays all valid plant, soil, harvest tool, and output combinations.
  * **Jade**: Live HUD overlay showing RF buffer/drain, active crop & soil, growth %, missing tools, and installed upgrades.
  * **Broad Mod Compatibility**: Supports modded crops, saplings, farmlands, harvest tools, and catalysts automatically.
* **Modpack & Datapack JSON Recipes**: Add custom planter recipes under `data/<namespace>/planter_recipes/<name>.json`:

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
