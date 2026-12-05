---
navigation:
  title: Cutting Machine
  icon: adv_rocketry:cutting_machine
  position: 18
  parent: manufacturing.md
item_ids:
  - adv_rocketry:cutting_machine
---

# Cutting Machine

Use the Cutting Machine to slice silicon boules into wafers or cut wood. Build the saw blade assembly into the frame. If the recipe calls for a reusable ingredient, put it in the input with the material you want to cut. Your server may disable vanilla wood recipes.

Use the projector to line up the saw assembly and [ports](construction.md).

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/cutting_machine.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Cutting Machine</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Saw Blade Assembly</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
</GameScene>

North-facing build: **3 × 1 × 2 blocks** (width × height × depth), **6 blocks** in total. The controller is outlined in teal. The gold outlines show where the motor and item hatches sit beside the saw.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 1 |
| Input Hatch | 1 |
| Output Hatch | 1 |
| Motor | 1 |
| Cutting Machine | 1 |
| Saw Blade Assembly | 1 |

## Crafting

### Cutting Machine

<RecipeFor id="adv_rocketry:cutting_machine" fallbackText="No crafting recipe is enabled for this item on this server." />

## Processing recipes

<MachineRecipes machine="cutting_machine" item="adv_rocketry:silicon_wafer" kind="processing" />

<MachineRecipes machine="cutting_machine" item="adv_rocketry:alien_planks" kind="processing" />

[Back to Manufacturing](manufacturing.md)
