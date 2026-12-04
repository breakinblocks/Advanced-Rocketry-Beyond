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

Supply the Fluid Pump with FE to drain connected source blocks into its 16-bucket buffer. It sends fluid to adjacent tanks or machines that can accept it. Run [fluid pipes](cabling.md) for longer routes. Give different fluids their own networks or lock each network to one fluid.

Reserve oxygen for breathing and for engines that need oxidizer. Use hydrogen for fuels and jetpacks. The terraformer takes nitrogen and oxygen. For other gases, send [collection missions](gas_mining.md) to gas giants. You can also process rocket fuel or send enriched lava to a centrifuge.

Tholin has surface lakes of liquid methane. Pump it into a Chemical Reactor to make methane gas, or feed gas into the reactor to refill a liquid tank. On Rime, brine collects in buried pockets under tilted ice slabs.

One bucket holds 1,000 mB. The [Electrolyzer](electrolyzer.md), [Chemical Reactor](chemical_reactor.md), and [Centrifuge](centrifuge.md) recipes give the amount for each batch.

## Crafting

### Liquid Tank

<RecipeFor id="adv_rocketry:liquid_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fluid Pump

<RecipeFor id="adv_rocketry:fluid_pump" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Power and automation](automation.md)
