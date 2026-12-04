---
navigation:
  title: Microwave power
  icon: adv_rocketry:microwave_receiver
  position: 50
  parent: satellites.md
item_ids:
  - adv_rocketry:microwave_receiver
  - adv_rocketry:microwave_transmitter
---

# Microwave power

Fit a satellite with a Microwave Transmitter, power modules, and storage. Keep the programmed chip when you deploy it.

Build a **5×5 panel layout** with standalone Solar Panels. Solar Array Panels won't work here. Put the satellite's chip in the receiver to draw from its stored energy and supply FE to adjacent machines.

If output drops, check the chip's link and how much power the satellite has stored. Your server's settings also affect output.

## Build example

<GameScene zoom="2.40" interactive={true}>
  <ImportStructure src="structures/microwave_receiver.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="2 0 2" max="3 1 3" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Microwave Receiver</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="4 0 0" max="5 1 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="0 0 4" max="1 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="4 0 4" max="5 1 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="4 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="3 0 2" max="4 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
  <BoxAnnotation min="1 0 3" max="4 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Solar Panel</BoxAnnotation>
</GameScene>

North-facing build: **5 × 1 × 5 blocks** (width × height × depth), **13 blocks** in total. Find the controller by its teal outline.

### Example materials

| Component | Count |
| --- | --- |
| Microwave Receiver | 1 |
| Solar Panel | 12 |

## Crafting

### Microwave Receiver

<RecipeFor id="adv_rocketry:microwave_receiver" fallbackText="No crafting recipe is enabled for this item on this server." />

### Microwave Transmitter

<RecipeFor id="adv_rocketry:microwave_transmitter" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Satellites and research](satellites.md)
