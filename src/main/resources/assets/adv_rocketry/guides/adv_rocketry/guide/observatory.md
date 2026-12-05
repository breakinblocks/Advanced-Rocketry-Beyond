---
navigation:
  title: Observatory
  icon: adv_rocketry:observatory
  position: 51
  parent: satellites.md
item_ids:
  - adv_rocketry:observatory
  - adv_rocketry:asteroid_chip
  - adv_rocketry:observatory_auto_programmer
---

# Observatory

Build the Observatory to find asteroids for mining missions. On the ground, the telescope needs a clear view of the sky on a rain-free night to open. In space, it can open at any time. Place the power inputs and Data Buses along the service rim as shown below.

A scan uses 100 distance data. Choose a target, insert a blank Asteroid Chip, and leave the output slot free. While the telescope is open, you can spend **500 FE** to program the chip. Add composition and mass data for a better estimate of the cargo.

Research the chip in the [Astrobody Data Processor](astrobody_data_processor.md) before preparing a mining rocket.

## Automatic mining runs

Put an **Observatory Auto-Programmer** in the Auto slot and select a target. Once a second the Observatory can program a blank asteroid chip in the Chip slot for the usual 500 FE and data cost. Pipes and hoppers can insert blank asteroid chips and take programmed chips from the Out slot.

A mining rocket comes home with a blank chip. A Guidance Access Hatch beside the pad can push that chip into an adjacent pipe or chest. Insert a programmed chip into the hatch to load it straight into the docked rocket. For repeat flights, connect the machines in this order.

1. Send the returned blank chip from the Guidance Access Hatch to the Observatory.
2. Pipe the programmed chip from the Observatory back to the Guidance Access Hatch.
3. A Rocket Item Unloader empties the cargo and a Fueling Station refuels the rocket.
4. Combine the redstone signals for empty cargo, full fuel, and a chip in the Guidance Access Hatch. Send the combined signal to the Monitoring Station in **On** mode. The rocket will launch when the signal switches on.

Some asteroids only show up while you have the right artifact in the Observatory. Leave it in an artifact slot while you search. You keep the artifact. The menu shows all the artifacts it holds plus one empty slot. Scroll when there are more than seven slots.

## Build example

<GameScene zoom="2.40" interactive={true}>
  <ImportStructure src="structures/observatory.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 4 1" max="2 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 4 1" max="4 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 4 1" max="3 5 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Glass</BoxAnnotation>
  <BoxAnnotation min="1 4 2" max="4 5 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 4 3" max="4 5 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 3 1" max="4 4 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 3 2" max="2 4 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="3 3 2" max="4 4 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 3 2" max="3 4 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Glass</BoxAnnotation>
  <BoxAnnotation min="1 3 3" max="4 4 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 2 0" max="4 3 1" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 2 1" max="1 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="4 2 1" max="5 3 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 2 2" max="1 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="4 2 2" max="5 3 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 2 3" max="1 3 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="4 2 3" max="5 3 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="2 2 3" max="3 3 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Glass</BoxAnnotation>
  <BoxAnnotation min="1 2 4" max="4 3 5" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 0" max="2 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="3 1 0" max="4 2 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="2 1 0" max="3 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Observatory</BoxAnnotation>
  <BoxAnnotation min="4 1 1" max="5 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="4 2 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="0 1 2" max="1 2 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="4 1 2" max="5 2 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 1 2" max="4 2 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="0 1 3" max="1 2 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="4 1 3" max="5 2 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 1 3" max="4 2 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Machine Structure</BoxAnnotation>
  <BoxAnnotation min="1 1 4" max="4 2 5" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="4 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="4 0 1" max="5 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="4 1 2" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="0 0 2" max="1 1 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="4 0 2" max="5 1 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 0 2" max="2 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="3 0 2" max="4 1 3" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="2 0 2" max="3 1 3" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="0 0 3" max="1 1 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="4 0 3" max="5 1 4" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
  <BoxAnnotation min="1 0 3" max="4 1 4" color="#91a7b8" thickness="0.75" alwaysOnTop={true}>Structure Tower</BoxAnnotation>
  <BoxAnnotation min="1 0 4" max="4 1 5" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Data Bus</BoxAnnotation>
</GameScene>

North-facing build: **5 × 5 × 5 blocks** (width × height × depth), **73 blocks** in total. The controller is outlined in teal. The gold outlines include the Data Bus and Power Input Plug.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 1 |
| Input Hatch | 2 |
| Output Hatch | 1 |
| Motor | 1 |
| Machine Structure | 37 |
| Data Bus | 19 |
| Observatory | 1 |
| Structure Tower | 8 |
| Glass | 3 |

## Crafting

### Observatory

<RecipeFor id="adv_rocketry:observatory" fallbackText="No crafting recipe is enabled for this item on this server." />

### Asteroid Chip

<RecipeFor id="adv_rocketry:asteroid_chip" fallbackText="No crafting recipe is enabled for this item on this server." />

[Back to Satellites and research](satellites.md)
