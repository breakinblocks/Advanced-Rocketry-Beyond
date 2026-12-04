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

Build a cross of Advanced Machine Structures around the Power Input Plug. Place the controller on the plug, supply FE and set the direction and strength of the pull.

The pull affects entities near the controller. Clear a landing area before testing a sideways or upward pull.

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

North-facing build: **3 × 2 × 3 blocks** (width × height × depth), **6 blocks** in total. The teal outline marks the controller. Gold marks Power Input Plug.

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
