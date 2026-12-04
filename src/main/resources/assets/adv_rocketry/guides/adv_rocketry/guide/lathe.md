---
navigation:
  title: Lathe
  icon: adv_rocketry:lathe
  position: 13
  parent: manufacturing.md
item_ids:
  - adv_rocketry:lathe
---

# Lathe

Feed metal ingots into the lathe's item input and leave space in the output for the rods. Make iron rods for tools or steel rods when a machine calls for them.

Check the [ports](construction.md) with the projector as you place the lathe's layers.

## Build example

<GameScene zoom="3.00" interactive={true}>
  <ImportStructure src="structures/lathe.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="3 1 0" max="4 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Lathe</BoxAnnotation>
  <BoxAnnotation min="2 1 0" max="3 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="0 1 0" max="1 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="3 0 0" max="4 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="3 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
</GameScene>

North-facing build: **4 × 2 × 1 blocks** (width × height × depth), **7 blocks** in total. The controller is outlined in teal. Look for the Motor and Output Hatch in gold.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 1 |
| Input Hatch | 1 |
| Output Hatch | 1 |
| Motor | 1 |
| Machine Structure | 2 |
| Lathe | 1 |

## Crafting

### Lathe

<RecipeFor id="adv_rocketry:lathe" fallbackText="No crafting recipe is enabled for this item on this server." />

## Processing recipes

<MachineRecipes machine="lathe" item="adv_rocketry:iron_rod" kind="processing" />

<MachineRecipes machine="lathe" item="adv_rocketry:steel_rod" kind="processing" />

[Back to Manufacturing](manufacturing.md)
