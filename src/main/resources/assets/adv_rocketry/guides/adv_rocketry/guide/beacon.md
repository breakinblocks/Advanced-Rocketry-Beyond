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

Beacons are generally not needed if you have a waypoint mod installed. Without one however they can be a nice addition to help you find locations you want to mark. Place a beacon somewhere you'll want to find again on the same planet, such as your landing pad. Put a block of redstone on top of the column to activate it.

Hold a Beacon Finder to see the distance and direction to the nearest beacon, or install it in a compatible helmet for directional markers.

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

The north-facing example is **3 × 5 × 3 blocks** (width × height × depth) and uses **9 blocks**. The teal outline marks the controller.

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
