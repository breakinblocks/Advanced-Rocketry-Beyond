---
navigation:
  title: Precision Assembler
  icon: adv_rocketry:precision_assembler
  position: 19
  parent: manufacturing.md
item_ids:
  - adv_rocketry:precision_assembler
---

# Precision Assembler

Feed the parts for a circuit or precision component into the item inputs. The example has two item inputs, one item output, and a power input. If a recipe needs more inventory space, the flexible positions in the lower casing accept additional service ports.

Use the projector to find the permitted [ports](construction.md) on the lower layer.

## Build example

<GameScene zoom="3.00" interactive={true}>
  <ImportStructure src="structures/precision_assembler.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="0 2 0" max="4 3 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 2 1" max="4 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 2 2" max="4 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 1 0" max="1 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 1 0" max="4 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 0" max="3 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Glass</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 1 1" max="4 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 1 2" max="4 2 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 0 0" max="4 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Precision Assembler</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="3 0 1" max="4 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="3 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Copper Coil</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 0 2" max="1 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 0 2" max="4 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="3 1 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
</GameScene>

North-facing build: **4 × 3 × 3 blocks** (width × height × depth), **34 blocks** in total. The controller is outlined in teal. The item hatches and the Power Input Plug are outlined in gold.

### Example materials

| Component | Count |
| --- | --- |
| Copper Coil | 2 |
| Power Input Plug | 1 |
| Input Hatch | 2 |
| Output Hatch | 1 |
| Motor | 2 |
| Machine Structure | 23 |
| Precision Assembler | 1 |
| Glass | 2 |

## Crafting

### Precision Assembler

<RecipeFor id="adv_rocketry:precision_assembler" fallbackText="No crafting recipe is enabled for this item on this server." />

## Processing recipes

<MachineRecipes machine="precision_assembler" item="adv_rocketry:tracking_circuit" kind="processing" />

<MachineRecipes machine="precision_assembler" item="adv_rocketry:atm_analyzer" kind="processing" />

[Back to Manufacturing](manufacturing.md)
