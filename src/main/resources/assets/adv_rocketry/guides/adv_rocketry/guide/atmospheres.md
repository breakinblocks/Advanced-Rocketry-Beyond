---
navigation:
  title: Atmosphere checks
  icon: adv_rocketry:atm_analyzer
  position: 32
  parent: life_support.md
item_ids:
  - adv_rocketry:atm_analyzer
  - adv_rocketry:atmosphere_detector
---

# Atmosphere checks

Use the Atmosphere Analyzer to check the air you're standing in. It reports the atmosphere class, pressure, and whether you can breathe there. Take a fresh reading when you step outside a sealed room.

Choose an atmosphere class on the Atmosphere Detector. It sends a redstone signal when the air beside it matches. Test it in the room you're monitoring.

By default, you'll need breathable air around a planetary bed. Set up life support first and check whether your server allows respawning on that planet.

Using the analyzer on an uncrewed gas-intake rocket cycles the selected gas for a [gas mission](gas_mining.md).

## Crafting

### Atmosphere Detector

<RecipeFor id="adv_rocketry:atmosphere_detector" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Atmosphere Analyzer

<MachineRecipes item="adv_rocketry:atm_analyzer" kind="processing" />

[Back to Life support](life_support.md)
