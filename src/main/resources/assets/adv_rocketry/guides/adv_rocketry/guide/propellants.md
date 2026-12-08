---
navigation:
  title: Engines and propellants
  icon: adv_rocketry:rocket_motor
  position: 35
  parent: rockets.md
item_ids:
  - adv_rocketry:rocket_motor
  - adv_rocketry:advanced_rocket_motor
  - adv_rocketry:nuclear_rocket_motor
  - adv_rocketry:fuel_tank
  - adv_rocketry:nuclear_fuel_tank
  - adv_rocketry:nuclear_core
  - adv_rocketry:fueling_station
---

# Engines and propellants

Use Fuel Tanks with Rocket Motors and Advanced Rocket Motors. Both burn Rocket Fuel by default.

Use Nuclear Fuel Tanks and a Nuclear Core with Nuclear Rocket Motors. Hydrogen provides 35 thrust per motor by default. A datapack can change which fluids the motor accepts, how long each fluid lasts, and how much thrust it provides. Check the motor's uses in JEI for your server's values. An empty rocket's scan estimates the best available fuel. Pre-fill a tank before scanning to check a specific fluid.

Read the scan and fuel display after changing the rocket. Extra tanks carry more but add mass. Extra engines add thrust and use more fuel. Gravity, destination, and server settings also affect how much you'll need.

Connect a Fueling Station to FE and pump in the fluid your rocket needs. The station transfers up to **10 mB per tick** to a nearby or linked rocket and spends **30 FE** each time it moves fuel. By default it sends a redstone signal when a rocket tank for that fluid is full. Keep different fluids in separate locked pipe networks. Some servers also allow fueling by hand.

Produce gases in the [Electrolyzer](electrolyzer.md) and fuel in the [Chemical Reactor](chemical_reactor.md). Keep return fuel and life-support oxygen in reserve.

## Crafting

### Rocket Motor

<RecipeFor id="adv_rocketry:rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fuel Tank

<RecipeFor id="adv_rocketry:fuel_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fueling Station

<RecipeFor id="adv_rocketry:fueling_station" fallbackText="No crafting recipe is enabled for this item on this server." />

[Back to Rockets and travel](rockets.md)
