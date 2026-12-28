# Changelog

## - 2026-12-26

### Added
- **Utility Planter Upgrades**: Added the **Silk Harvest Upgrade** (crafted with a Silk Touch Enchanted Book, Feathers, and String) and **Void Overflow Upgrade** for the 4th utility slot in all Planters and the Mega Planter.
- **Soil & Tool Mismatch Indicators**: Added red slot highlighting, `!` warning badges, and hover tooltips in both the Basic Planter and Mega Planter GUIs whenever a plant's soil or tool is incompatible.
- **Advancements**: Added 5 new advancements covering upgrade crafting and usage (`Delicate Touch`, `Bottomless Compost`, `Master Botanist`, `Intact Extraction`, and `Industrial Greenhouse`).
- **JEI Enhancements**:
  - Added clear `Seed`, `Soil`, and `Tool` slot labels, drop chance badges, and exact percentage tooltips on all output slots.
  - Added a dedicated **Silk Harvest** output preview column for ore crops, melons, and saplings.
  - Added JEI Information tabs for all 5 upgrades and Mega Planter multiblock parts.
  - Filtered JEI recipes to only show plants and soils actually enabled in the active modpack.

### Fixed
- Fixed `MegaPlanterBlockEntity` upgrade counting for the 4th utility upgrade slot (`SLOT_UTILITY_UPGRADE`), enabling Silk Harvest and Void Overflow upgrades in the Mega Planter.
- Fixed Gourdanium elemental ores (`Earth`, `Water`, `Fire`, `Air`, `Chaos`, etc.) dropping their respective elements when harvested without a Silk Harvest Upgrade and intact ore blocks with one.
