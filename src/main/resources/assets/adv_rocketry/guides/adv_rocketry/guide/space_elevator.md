---
navigation:
  title: Space Elevator
  icon: adv_rocketry:space_elevator
  position: 43
  parent: stations.md
item_ids:
  - adv_rocketry:space_elevator
  - adv_rocketry:elevator_chip
---

# Space Elevator

A Space Elevator carries a capsule between a planet and a station orbiting it. Build an elevator at each end and pair their controllers with a Linker.

Before linking the elevators, use the [station controllers](station_controls.md) to set an altitude from **177 to 181**. Stop rotation on all three axes and bring both X and Z within **10.8 degrees** of level. The station must be unanchored.

Linking the elevators anchors the station. Supply FE through the frame's plugs. A capsule trip costs **50,000 FE**. Use the elevator controls to travel in the capsule. Before warping or changing orbit, sneak and use the Linker on the controller to release the anchor.

## Build example

<GameScene zoom="1.20" interactive={true}>
  <ImportStructure src="structures/space_elevator.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="3 0 0" max="4 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="5 0 0" max="6 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="4 0 0" max="5 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Space Elevator</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Steel Block</BoxAnnotation>
  <BoxAnnotation min="8 0 1" max="9 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Steel Block</BoxAnnotation>
  <BoxAnnotation min="3 0 1" max="6 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="7 0 2" max="8 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 0 2" max="7 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="1 0 3" max="2 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="3 0 3" max="6 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="7 0 3" max="8 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="2 0 3" max="3 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="6 0 3" max="7 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 0 4" max="3 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="6 0 4" max="9 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="3 0 4" max="6 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 0 5" max="3 1 6" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="6 0 5" max="9 1 6" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="3 0 5" max="4 1 6" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="5 0 5" max="6 1 6" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="4 0 5" max="5 1 6" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="0 0 6" max="3 1 7" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="6 0 6" max="9 1 7" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="3 0 6" max="6 1 7" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 7" max="2 1 8" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="3 0 7" max="6 1 8" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="7 0 7" max="8 1 8" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="2 0 7" max="3 1 8" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="6 0 7" max="7 1 8" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 8" max="2 1 9" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="7 0 8" max="8 1 9" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 0 8" max="7 1 9" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
  <BoxAnnotation min="0 0 9" max="1 1 10" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Steel Block</BoxAnnotation>
  <BoxAnnotation min="8 0 9" max="9 1 10" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Steel Block</BoxAnnotation>
  <BoxAnnotation min="3 0 9" max="6 1 10" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Prismarine Slab</BoxAnnotation>
</GameScene>

North-facing build: **9 × 1 × 10 blocks** (width × height × depth), **68 blocks** in total. The controller is outlined in teal. Gold identifies the Power Input Plug and Motor.

### Example materials

| Component | Count |
| --- | --- |
| Advanced Machine Structure | 16 |
| Power Input Plug | 2 |
| Motor | 1 |
| Space Elevator | 1 |
| Steel Block | 4 |
| Prismarine Slab | 44 |

## Crafting

### Space Elevator

<RecipeFor id="adv_rocketry:space_elevator" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Elevator Chip

<MachineRecipes item="adv_rocketry:elevator_chip" kind="processing" />

[Back to Space stations](stations.md)
