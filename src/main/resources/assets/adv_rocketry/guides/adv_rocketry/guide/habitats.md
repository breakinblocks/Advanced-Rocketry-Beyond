---
navigation:
  title: Sealed habitats
  icon: adv_rocketry:oxygen_vent
  position: 31
  parent: life_support.md
item_ids:
  - adv_rocketry:oxygen_vent
  - adv_rocketry:carbon_scrubber
  - adv_rocketry:carbon_scrubber_cartridge
  - adv_rocketry:airlock_door
  - adv_rocketry:pipe_sealer
  - adv_rocketry:seal_detector
---

# Sealed habitats

Seal the walls, floor and ceiling, then supply an Oxygen Vent inside with oxygen and FE. Keep your suit on until the vent confirms the room has breathable air.

Check suspect blocks with the Seal Detector. A gap or an open door can break the seal. Fit Airlock Doors at entrances and check the server's room-size limit if the vent still can't seal the room.

Put a Carbon Scrubber and cartridges beside the vent if oxygen is running low. The scrubber reduces oxygen use but draws more power. Your server sets how quickly the cartridges wear out.

Place **four Pipe Sealers around a one-block opening**. An energy cable, fluid pipe or item conduit can pass through the middle. Removing any part of the frame breaks the seal.

Confirm air with the [Atmosphere Analyzer](atmospheres.md). Keep backup oxygen before opening walls or changing pipe routes.

## Finding a leak

If the vent stays idle and shows a room volume of 0, the room has a leak. Here's how to find the gap.

- **Look at the vent.** Jade shows the leak's coordinates under the room volume.
- **Hold a Seal Detector or an Atmosphere Analyzer**, or wear a helmet with the analyzer module. A red marker pulses on the gap and an orange trail of particles runs from the vent to it, out to about 48 blocks.
- **Sneak and use the Seal Detector or Atmosphere Analyzer on the vent.** Chat gives the gap's coordinates and the block there, for example an open Airlock Door, a missing wall block or a pipe without a full Pipe Sealer frame.

Fix the gap and the vent rescans within a second. A large opening, such as a missing wall section, is marked at its edge, so look around the marker for the rest of the hole.

## Crafting

### Oxygen Vent

<RecipeFor id="adv_rocketry:oxygen_vent" fallbackText="No crafting recipe is enabled for this item on this server." />

### Carbon Scrubber

<RecipeFor id="adv_rocketry:carbon_scrubber" fallbackText="No crafting recipe is enabled for this item on this server." />

### Carbon Scrubber Cartridge

<RecipeFor id="adv_rocketry:carbon_scrubber_cartridge" fallbackText="No crafting recipe is enabled for this item on this server." />

### Airlock Door

<RecipeFor id="adv_rocketry:airlock_door" fallbackText="No crafting recipe is enabled for this item on this server." />

### Pipe Sealer

<RecipeFor id="adv_rocketry:pipe_sealer" fallbackText="No crafting recipe is enabled for this item on this server." />

### Seal Detector

<RecipeFor id="adv_rocketry:seal_detector" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Carbon Scrubber Cartridge

<MachineRecipes item="adv_rocketry:carbon_scrubber_cartridge" kind="processing" />

[Back to Life support](life_support.md)
