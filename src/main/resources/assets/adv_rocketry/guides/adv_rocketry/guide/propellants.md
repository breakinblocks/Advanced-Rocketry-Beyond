---
navigation:
  title: Engines and propellants
  icon: adv_rocketry:rocket_motor
  position: 35
  parent: rockets.md
item_ids:
  - adv_rocketry:rocket_motor
  - adv_rocketry:advanced_rocket_motor
  - adv_rocketry:bipropellant_rocket_motor
  - adv_rocketry:advanced_bipropellant_rocket_motor
  - adv_rocketry:nuclear_rocket_motor
  - adv_rocketry:fuel_tank
  - adv_rocketry:bipropellant_fuel_tank
  - adv_rocketry:oxidizer_fuel_tank
  - adv_rocketry:nuclear_fuel_tank
  - adv_rocketry:nuclear_core
  - adv_rocketry:fueling_station
---

# Engines and propellants

Match your tanks to your engines. Monopropellant engines burn rocket fuel by default. Bipropellant engines need both fuel and oxidizer. Nuclear engines take their own propellant. Your server can change the fluids each engine accepts and how much fuel they're worth.

Read the scan and fuel display after changing the rocket. Extra tanks carry more but add mass. Extra engines add thrust and use more fuel. Gravity, destination, and server settings also affect how much you'll need.

A Fueling Station supplies a nearby or linked rocket with **10 mB per tick for 30 FE**. It sends a redstone signal when the rocket is full. Supply the station with FE and a compatible fluid. If you're piping different fluids, use separate locked networks. Your server decides whether you can also fuel by hand.

Produce gases in the [Electrolyzer](electrolyzer.md) and fuel in the [Chemical Reactor](chemical_reactor.md). Keep return fuel and life-support oxygen in reserve.

## Crafting

### Rocket Motor

<RecipeFor id="adv_rocketry:rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Advanced Rocket Motor

<RecipeFor id="adv_rocketry:advanced_rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Bipropellant Rocket Motor

<RecipeFor id="adv_rocketry:bipropellant_rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Advanced Bipropellant Rocket Motor

<RecipeFor id="adv_rocketry:advanced_bipropellant_rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Nuclear Rocket Motor

<RecipeFor id="adv_rocketry:nuclear_rocket_motor" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fuel Tank

<RecipeFor id="adv_rocketry:fuel_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Bipropellant Fuel Tank

<RecipeFor id="adv_rocketry:bipropellant_fuel_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Oxidizer Fuel Tank

<RecipeFor id="adv_rocketry:oxidizer_fuel_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Nuclear Fuel Tank

<RecipeFor id="adv_rocketry:nuclear_fuel_tank" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fueling Station

<RecipeFor id="adv_rocketry:fueling_station" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Nuclear Core

<MachineRecipes item="adv_rocketry:nuclear_core" kind="processing" />

[Back to Rockets and travel](rockets.md)
