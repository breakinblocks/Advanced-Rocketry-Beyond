---
navigation:
  title: Crystallizer
  icon: adv_rocketry:crystallizer
  position: 15
  parent: manufacturing.md
item_ids:
  - adv_rocketry:crystallizer
---

# Crystallizer

Silicon boules and other crystals grow in the Crystallizer's upper bath. Build the bath from quartz crucibles, supply the recipe's items and fluids, and fit hatches for its outputs. Cut finished boules into wafers in the Cutting Machine.

Check each bath layer with the projector and connect the [ports](construction.md) to the matching supplies.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/crystallizer.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="0 1 0" max="3 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Quartz Crucible</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="3 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Quartz Crucible</BoxAnnotation>
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Crystallizer</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Input Hatch</BoxAnnotation>
</GameScene>

North-facing build: **3 × 2 × 2 blocks** (width × height × depth), **12 blocks** in total. The controller is outlined in teal. Gold identifies the Output Hatch, Input Hatch, Fluid Output Hatch, Power Input Plug, and Fluid Input Hatch.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 1 |
| Fluid Input Hatch | 1 |
| Fluid Output Hatch | 1 |
| Input Hatch | 1 |
| Output Hatch | 1 |
| Crystallizer | 1 |
| Quartz Crucible | 6 |

## Crafting

### Crystallizer

<RecipeFor id="adv_rocketry:crystallizer" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing recipes

<MachineRecipes machine="crystallizer" kind="processing" />

[Back to Manufacturing](manufacturing.md)
