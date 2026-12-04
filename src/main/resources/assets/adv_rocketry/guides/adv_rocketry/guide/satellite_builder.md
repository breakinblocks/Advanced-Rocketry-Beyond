---
navigation:
  title: Build and deploy satellites
  icon: adv_rocketry:satellite_builder
  position: 48
  parent: satellites.md
item_ids:
  - adv_rocketry:satellite_builder
  - adv_rocketry:satellite
  - adv_rocketry:satellite_id_chip
  - adv_rocketry:battery
  - adv_rocketry:advanced_battery
  - adv_rocketry:basic_satellite_solar_panel
  - adv_rocketry:large_satellite_solar_panel
  - adv_rocketry:horizon_satellite_module
---

# Build and deploy satellites

Use the Satellite Builder to assemble a payload and program its chip before launch. Fit a Power Input Plug below the builder. Choose the satellite's controller, then insert its compatible power, battery, and data modules along with a blank Satellite ID Chip.

Assembly takes **100 powered ticks at 10 FE/t**. The modules stay in the chassis. A basic battery adds **10,000 FE** to its base storage. An advanced one adds **40,000 FE**.

A basic satellite panel generates **32 energy/tick** and a large one generates **160 energy/tick**. A power satellite uses 1 energy/tick for upkeep. Panels and storage share its six module slots.

## Horizon modules

Horizon modules are the most expensive tier. Assemble a Microwave Transmitter with a blank chip and up to six Horizon modules. Leave solar modules out of that build. A Horizon satellite produces **no energy** and doesn't need a power module for assembly.

Deploy it above a planet in a black-hole system. Put its linked chip in a Black Hole Generator on that planet or on a station orbiting it. Each Horizon module raises output by **15%**. At default settings one module gives **575 FE/t** and six give **950 FE/t**. The generator still burns items and needs its complete frame.

One satellite can boost one generator at a time, even if you copy its chip. Remove the chip or break the old generator before linking a new one. The bonus stops if you recover the satellite, move to a normal-star system, or leave the satellite's orbit.

<RecipeFor id="adv_rocketry:horizon_satellite_module" fallbackText="No crafting recipe is enabled for this item on this server." />

Keep the programmed chip and put the finished Satellite in a rocket's Satellite Hatch for launch. Once deployed, data satellites collect data over time while they have power and room to store it.

To make a backup, put a programmed satellite, station, planet, or ore-scanner identifier in the builder with a matching blank. See [satellite types](satellite_types.md), [microwave power](microwave_receiver.md), or [biome changes](biome_changing.md) for uses of the linked chips.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/satellite_builder.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="0 1 0" max="1 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Satellite Builder</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
</GameScene>

North-facing build: **1 × 2 × 1 blocks** (width × height × depth), **2 blocks** in total. The controller is outlined in teal and the Power Input Plug in gold.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 1 |
| Satellite Builder | 1 |

## Crafting

### Satellite Builder

<RecipeFor id="adv_rocketry:satellite_builder" fallbackText="No crafting recipe is enabled for this item on this server." />

### Satellite

<RecipeFor id="adv_rocketry:satellite" fallbackText="No crafting recipe is enabled for this item on this server." />

### Satellite Id Chip

<RecipeFor id="adv_rocketry:satellite_id_chip" fallbackText="No crafting recipe is enabled for this item on this server." />

### Battery

<RecipeFor id="adv_rocketry:battery" fallbackText="No crafting recipe is enabled for this item on this server." />

### Advanced Battery

<RecipeFor id="adv_rocketry:advanced_battery" fallbackText="No crafting recipe is enabled for this item on this server." />

### Basic Satellite Solar Panel

<RecipeFor id="adv_rocketry:basic_satellite_solar_panel" fallbackText="No crafting recipe is enabled for this item on this server." />

### Large Satellite Solar Panel

<RecipeFor id="adv_rocketry:large_satellite_solar_panel" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Satellites and research](satellites.md)
