---
navigation:
  title: Electric Arc Furnace
  icon: adv_rocketry:electric_arc_furnace
  position: 22
  parent: manufacturing.md
item_ids:
  - adv_rocketry:electric_arc_furnace
---

# Electric Arc Furnace

The Electric Arc Furnace smelts ores and makes alloys. Leave the blast-brick enclosure hollow and place the coils and power inputs where shown. For alloy production, the example uses two input hatches and one output hatch in the flexible bottom positions.

Use the projector's bottom layer to check the [ports](construction.md) before building the walls.

## Build example

<GameScene zoom="2.40" interactive={true}>
  <ImportStructure src="structures/electric_arc_furnace.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 4 1" max="2 5 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="3 4 1" max="4 5 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="2 4 1" max="3 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="1 4 2" max="4 5 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="1 4 3" max="2 5 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="3 4 3" max="4 5 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="2 4 3" max="3 5 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 3 0" max="4 4 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 3 1" max="1 4 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 3 1" max="5 4 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="1 3 1" max="2 4 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Copper Coil</BoxAnnotation>
  <BoxAnnotation min="3 3 1" max="4 4 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Copper Coil</BoxAnnotation>
  <BoxAnnotation min="0 3 2" max="1 4 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 3 2" max="5 4 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 3 3" max="1 4 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 3 3" max="5 4 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="2 3 3" max="3 4 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Copper Coil</BoxAnnotation>
  <BoxAnnotation min="1 3 4" max="4 4 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 2 0" max="5 3 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 2 1" max="1 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 2 1" max="5 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 2 2" max="1 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 2 2" max="5 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 2 3" max="1 3 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 2 3" max="5 3 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 2 4" max="5 3 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 1 0" max="1 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="4 1 0" max="5 2 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="1 1 0" max="2 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="3 1 0" max="4 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="2 1 0" max="3 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Electric Arc Furnace</BoxAnnotation>
  <BoxAnnotation min="4 1 1" max="5 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="4 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="0 1 2" max="5 2 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 1 3" max="5 2 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 1 4" max="5 2 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="5 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="5 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 0 2" max="5 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 0 3" max="5 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
  <BoxAnnotation min="0 0 4" max="5 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Blast Brick</BoxAnnotation>
</GameScene>

North-facing build: **5 × 5 × 5 blocks** (width × height × depth), **90 blocks** in total. The controller is outlined in teal. The Copper Coil and hatches have gold outlines.

### Example materials

| Component | Count |
| --- | --- |
| Blast Brick | 79 |
| Copper Coil | 3 |
| Power Input Plug | 4 |
| Input Hatch | 2 |
| Output Hatch | 1 |
| Electric Arc Furnace | 1 |

## Crafting

### Electric Arc Furnace

<RecipeFor id="adv_rocketry:electric_arc_furnace" fallbackText="No crafting recipe is enabled for this item on this server." />

## Processing recipes

<MachineRecipes machine="electric_arc_furnace" item="adv_rocketry:steel_ingot" kind="processing" />

<MachineRecipes machine="electric_arc_furnace" item="adv_rocketry:titanium_aluminide_ingot" kind="processing" />

[Back to Manufacturing](manufacturing.md)
