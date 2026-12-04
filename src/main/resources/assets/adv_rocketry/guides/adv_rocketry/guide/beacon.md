---
navigation:
  title: Beacons and finding locations
  icon: adv_rocketry:beacon
  position: 58
  parent: worlds.md
item_ids:
  - adv_rocketry:beacon
  - adv_rocketry:beacon_finder
---

# Beacons and finding locations

Cap the beacon column with a redstone block to mark this spot on the planet.

Hold a Beacon Finder to see the distance and direction to the nearest beacon. In a compatible helmet it shows directional markers. It can only find a landing pad if there's a beacon there, so mark your base before you leave the rocket.

## Build example

<GameScene zoom="2.40" interactive={true}>
  <ImportStructure src="structures/beacon.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Beacon</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="3 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 2 1" max="2 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 3 1" max="2 4 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 4 1" max="2 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Redstone Block</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
</GameScene>

North-facing build: **3 × 5 × 3 blocks** (width × height × depth), **9 blocks** in total. Find the controller by its teal outline.

### Example materials

| Component | Count |
| --- | --- |
| Beacon | 1 |
| Machine Structure | 7 |
| Redstone Block | 1 |

## Crafting

### Beacon

<RecipeFor id="adv_rocketry:beacon" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Beacon Finder

<MachineRecipes item="adv_rocketry:beacon_finder" kind="processing" />

[Back to Planets and equipment](worlds.md)
