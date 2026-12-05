---
navigation:
  title: Black Hole Generator
  icon: adv_rocketry:black_hole_generator
  position: 45
  parent: stations.md
item_ids:
  - adv_rocketry:black_hole_generator
---

# Black Hole Generator

Build the five-layer generator on a station orbiting a planet in a **black-hole system**. Connect your cables or machines to the Power Output Plugs.

The generator consumes any item you put in its Input Hatch, one at a time. At the default settings, most items last **25 seconds** each. Dirt, cobblestone, stone, and netherrack last just **one tick** each.

A linked **Horizon satellite** lets you run the generator on the planet below as well, provided you're in a black-hole system. Put its chip in the controller. Each Horizon module multiplies the output by **1.15**. At the default settings the generator starts at **500 FE/t**. One module raises it to **575 FE/t**, two to **661 FE/t**, and six to **1,156 FE/t**. A stick will still last 25 seconds with all six modules.

Keep the satellite deployed above the same planet. It can boost one generator at a time. Take its chip out of the old generator before linking another. See [satellite assembly](satellite_builder.md) for the module recipe and launch steps.

If the generator stops, check the orbit, the fuel in the Input Hatch, and whether anything connected to the power outputs can accept FE. The build below shows one arrangement for the item input and power outputs.

## Build example

<GameScene zoom="2.40" interactive={true}>
  <ImportStructure src="structures/black_hole_generator.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 1 0" max="2 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Black Hole Generator</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 2 0" max="2 3 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 2 1" max="2 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 3 1" max="2 4 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 4 1" max="2 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 1 1" max="3 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Output Plug</BoxAnnotation>
  <BoxAnnotation min="1 1 2" max="2 2 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Output Plug</BoxAnnotation>
</GameScene>

North-facing build: **3 × 5 × 3 blocks** (width × height × depth), **10 blocks** in total. The controller is outlined in teal. Gold identifies the Input Hatch and Power Output Plug.

### Example materials

| Component | Count |
| --- | --- |
| Black Hole Generator | 1 |
| Advanced Machine Structure | 6 |
| Power Output Plug | 2 |
| Input Hatch | 1 |

## Crafting

### Black Hole Generator

<RecipeFor id="adv_rocketry:black_hole_generator" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Space stations](stations.md)
