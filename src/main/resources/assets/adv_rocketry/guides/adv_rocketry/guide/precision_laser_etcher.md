---
navigation:
  title: Precision Laser Etcher
  icon: adv_rocketry:precision_laser_etcher
  position: 20
  parent: manufacturing.md
item_ids:
  - adv_rocketry:precision_laser_etcher
---

# Precision Laser Etcher

The Vacuum Laser etches circuit plates. Leave the interior air spaces open. If the recipe lists a reusable lens, put it in the input before you start. You can use it again for the next batch.

Check the laser's position and the [ports](construction.md) one layer at a time with the projector.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/precision_laser_etcher.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="0 2 0" max="3 3 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="1 2 1" max="2 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="0 2 2" max="3 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="2 1 0" max="3 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="0 1 0" max="1 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Vacuum Laser</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 1 2" max="3 2 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="0 1 2" max="1 2 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Precision Laser Etcher</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 2" max="3 1 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="0 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
</GameScene>

North-facing build: **3 × 3 × 3 blocks** (width × height × depth), **22 blocks** in total. The controller is outlined in teal. Gold identifies the Input Hatch, Power Input Plug, Motor, and Output Hatch.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 2 |
| Input Hatch | 1 |
| Output Hatch | 1 |
| Motor | 1 |
| Machine Structure | 6 |
| Precision Laser Etcher | 1 |
| Structure Tower | 2 |
| Vacuum Laser | 1 |
| Prismarine Slab | 7 |

## Crafting

### Precision Laser Etcher

<RecipeFor id="adv_rocketry:precision_laser_etcher" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing recipes

<MachineRecipes machine="precision_laser_etcher" kind="processing" />

[Back to Manufacturing](manufacturing.md)
