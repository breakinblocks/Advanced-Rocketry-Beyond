---
navigation:
  title: Fluid storage and pumps
  icon: adv_rocketry:liquid_tank
  position: 26
  parent: automation.md
item_ids:
  - adv_rocketry:liquid_tank
  - adv_rocketry:fluid_pump
  - adv_rocketry:oxygen_bucket
  - adv_rocketry:hydrogen_bucket
  - adv_rocketry:nitrogen_bucket
  - adv_rocketry:helium_bucket
  - adv_rocketry:helium3_bucket
  - adv_rocketry:ammonia_bucket
  - adv_rocketry:methane_bucket
  - adv_rocketry:liquid_methane_bucket
  - adv_rocketry:brine_bucket
  - adv_rocketry:rocket_fuel_bucket
  - adv_rocketry:enriched_lava_bucket
---

# Fluid storage and pumps

Liquid Tanks hold **16,000 mB per block** and share fluid in vertical stacks. Breaking and replacing a tank preserves its contents.

The powered Fluid Pump drains connected source blocks into a 16-bucket buffer and exports to adjacent handlers. Supply FE and somewhere for the fluid to go. Use [fluid pipes](cabling.md) for longer routes and separate or lock networks for different fluids.

Oxygen supports life support and oxidizer systems. Hydrogen supports fuels and jetpacks. Nitrogen and oxygen feed terraforming. Gas giants provide other gases through [collection missions](gas_mining.md). Rocket fuel comes from processing; enriched lava feeds the centrifuge.

Tholin has surface lakes of liquid methane. Pump it into a Chemical Reactor to make methane gas, or feed gas into the reactor to refill a liquid tank. On Rime, brine collects in buried pockets under tilted ice slabs.

One bucket holds 1,000 mB. Check the actual amounts on the [Electrolyzer](electrolyzer.md), [Chemical Reactor](chemical_reactor.md) and [Centrifuge](centrifuge.md) pages.

## Crafting

### Liquid Tank

<RecipeFor id="adv_rocketry:liquid_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fluid Pump

<RecipeFor id="adv_rocketry:fluid_pump" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Power and automation](automation.md)
