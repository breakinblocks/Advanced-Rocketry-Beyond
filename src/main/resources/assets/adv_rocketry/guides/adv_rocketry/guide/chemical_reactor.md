---
navigation:
  title: Chemical Reactor
  icon: adv_rocketry:chemical_reactor
  position: 17
  parent: manufacturing.md
item_ids:
  - adv_rocketry:chemical_reactor
---

# Chemical Reactor

The Chemical Reactor makes fuels, chemicals, and advanced materials from items and fluids. Pipe each fluid into a separate Fluid Input Hatch and leave room in every output. The reactor also applies **Airtight Seal** to ordinary armor. See [Armor sealing](armor_sealing.md).

Pump liquid methane from Tholin into a Fluid Input Hatch to make methane gas. To condense the gas for storage, start with an empty reactor and pipe methane gas into its Fluid Input Hatch. Either recipe sends 1,000 mB per batch to a Fluid Output Hatch. Keep the input tank separate from the output tank.

Use the projector to check which [ports](construction.md) go in each layer.

## Build example

<GameScene zoom="3.20" interactive={true}>
  <ImportStructure src="structures/chemical_reactor.nbt" />
  <IsometricCamera yaw="225" pitch="30" />
  <BoxAnnotation min="1 1 0" max="2 2 1" color="#50d8c2" thickness="0.75" alwaysOnTop={true}>Chemical Reactor</BoxAnnotation>
  <BoxAnnotation min="0 1 1" max="1 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Input Hatch</BoxAnnotation>
  <BoxAnnotation min="2 1 1" max="3 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Input Hatch</BoxAnnotation>
  <BoxAnnotation min="1 1 1" max="2 2 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Input Hatch</BoxAnnotation>
  <BoxAnnotation min="0 0 0" max="1 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="2 0 0" max="3 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Power Input Plug</BoxAnnotation>
  <BoxAnnotation min="1 0 0" max="2 1 1" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Motor</BoxAnnotation>
  <BoxAnnotation min="0 0 1" max="1 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Output Hatch</BoxAnnotation>
  <BoxAnnotation min="2 0 1" max="3 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Fluid Output Hatch</BoxAnnotation>
  <BoxAnnotation min="1 0 1" max="2 1 2" color="#f0bd66" thickness="0.75" alwaysOnTop={true}>Output Hatch</BoxAnnotation>
</GameScene>

North-facing build: **3 × 2 × 2 blocks** (width × height × depth), **10 blocks** in total. The controller is outlined in teal. Look for the gold fluid hatches when connecting your tanks.

### Example materials

| Component | Count |
| --- | --- |
| Power Input Plug | 2 |
| Fluid Input Hatch | 2 |
| Fluid Output Hatch | 2 |
| Input Hatch | 1 |
| Output Hatch | 1 |
| Motor | 1 |
| Chemical Reactor | 1 |

## Crafting

### Chemical Reactor

<RecipeFor id="adv_rocketry:chemical_reactor" fallbackText="No crafting recipe is enabled for this item on this server." />

## Rocket fuel

By default, a batch takes 10 mB each of hydrogen and oxygen and produces 20 mB of rocket fuel. In JEI, open the Chemical Reactor category to check the amounts for your server or find its other reactions.

[Back to Manufacturing](manufacturing.md)
