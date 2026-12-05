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

On a station orbiting a **black hole**, build the five-layer generator, load items into the Input Hatch, and connect consumers to the power outputs.

A linked **Horizon satellite** lets you run the generator on the planet below as well, provided you're in a black-hole system. Put its chip in the controller. Each Horizon module adds **15%** to output, up to **+90%** with six. At the defaults, six modules raise output from **500 FE/t** to **950 FE/t**. Each item burns for the same length of time.

Keep the satellite deployed above the same planet. It can boost one generator at a time. Take its chip out of the old generator before linking another. See [satellite assembly](satellite_builder.md) for the module recipe and launch steps.

Without a boost, burning items in the correct orbit produces **500 FE/t** by default. If it stops, check the orbit, the item input, and whether the power outputs have somewhere to send energy. The example uses the flexible positions for item input and energy output.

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
