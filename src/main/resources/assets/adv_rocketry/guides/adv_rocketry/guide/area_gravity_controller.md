---
navigation:
  title: Area Gravity Controller
  icon: adv_rocketry:area_gravity_controller
  position: 46
  parent: stations.md
item_ids:
  - adv_rocketry:area_gravity_controller
---

# Area Gravity Controller

The Area Gravity Controller pulls nearby entities in the direction you choose. Build a cross of Advanced Machine Structures around the Power Input Plug. Place the controller on the plug, then supply FE through the plug.

Start with a clear landing area while you adjust the strength, especially if you're pulling things sideways or upward.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/area_gravity_controller.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Area Gravity Controller</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Advanced Machine Structure</BoxAnnotation>
</GameScene>

North-facing build: **3 × 2 × 3 blocks** (width × height × depth), **6 blocks** in total. The controller is outlined in teal and the Power Input Plug in gold.

### Example materials

| Component | Count |
| --- | --- |
| Area Gravity Controller | 1 |
| Advanced Machine Structure | 4 |
| Power Input Plug | 1 |

## Crafting

### Area Gravity Controller

<RecipeFor id="adv_rocketry:area_gravity_controller" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Space stations](stations.md)
