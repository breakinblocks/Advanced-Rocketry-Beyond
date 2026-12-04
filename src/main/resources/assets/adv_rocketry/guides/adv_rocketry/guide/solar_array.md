---
navigation:
  title: Solar power
  icon: adv_rocketry:solar_panel
  position: 24
  parent: automation.md
item_ids:
  - adv_rocketry:solar_panel
  - adv_rocketry:solar_array
  - adv_rocketry:solar_array_panel
---

# Solar power

A standalone Solar Panel's output depends on the local atmosphere and the planet's distance from its star. The same panel can give a different reading on another planet.

Build the Solar Array with a Power Output Plug on each side of its controller. Behind it, add rows of **three Solar Array Panels**. The example shows three rows. You can extend it to **21 panel rows**, or **22 blocks overall** including the controller row. The rows take Solar Array Panels. Standalone Solar Panels won't fit.

Run power from the output plugs to your machines. If generation is low, check the controller and make sure the panels have a clear view of the sky.

## Build example

<GameScene zoom="3.00" interactive={true}>
  <ImportStructure src="structures/solar_array.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Solar Array</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Output Plug</BoxAnnotation>
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Output Plug</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="3 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Array Panel</BoxAnnotation>
  <BoxAnnotation min="0 0 2" max="3 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Array Panel</BoxAnnotation>
  <BoxAnnotation min="0 0 3" max="3 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Array Panel</BoxAnnotation>
</GameScene>

North-facing build: **3 × 1 × 4 blocks** (width × height × depth), **12 blocks** in total. The controller is outlined in teal and the Power Output Plug in gold.

### Example materials

| Component | Count |
| --- | --- |
| Power Output Plug | 2 |
| Solar Array | 1 |
| Solar Array Panel | 9 |

## Crafting

### Solar Panel

<RecipeFor id="adv_rocketry:solar_panel" fallbackText="No crafting recipe is enabled for this item on this server." />

### Solar Array

<RecipeFor id="adv_rocketry:solar_array" fallbackText="No crafting recipe is enabled for this item on this server." />

### Solar Array Panel

<RecipeFor id="adv_rocketry:solar_array_panel" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Power and automation](automation.md)
