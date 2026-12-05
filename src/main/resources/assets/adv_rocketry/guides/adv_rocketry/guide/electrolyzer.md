---
navigation:
  title: Electrolyzer
  icon: adv_rocketry:electrolyzer
  position: 16
  parent: manufacturing.md
item_ids:
  - adv_rocketry:electrolyzer
---

# Electrolyzer

Run water through the Electrolyzer for hydrogen and oxygen. If you're making hydrogen for fuel, keep room for the oxygen too. A full oxygen hatch will stop hydrogen production. You can save that oxygen for life support.

Use the projector to place the [ports](construction.md) and pipe each gas to its own storage.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/electrolyzer.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="2 1 1" max="3 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Copper Coil</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Output Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Electrolyzer</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Input Hatch</BoxAnnotation>
</GameScene>

North-facing build: **3 × 2 × 2 blocks** (width × height × depth), **9 blocks** in total. The controller is outlined in teal. Find the Fluid Output Hatches in gold before routing each gas to its tank.

### Example materials

| Component | Count |
| --- | --- |
| Copper Coil | 1 |
| Power Input Plug | 2 |
| Fluid Input Hatch | 1 |
| Fluid Output Hatch | 2 |
| Machine Structure | 2 |
| Electrolyzer | 1 |

## Crafting

### Electrolyzer

<RecipeFor id="adv_rocketry:electrolyzer" fallbackText="No crafting recipe is enabled for this item on this server." />

## Processing recipes

<MachineRecipes machine="electrolyzer" kind="processing" />

[Back to Manufacturing](manufacturing.md)
