---
navigation:
  title: Research data networks
  icon: adv_rocketry:data_bus
  position: 27
  parent: automation.md
item_ids:
  - adv_rocketry:data_bus
  - adv_rocketry:wireless_transceiver
  - adv_rocketry:item_data_storage
---

# Research data networks

Research machines keep distance, mass, and composition data in separate channels. If one channel is empty, extra data on the others won't fill it.

A Data Bus lets a research machine receive data. If you're carrying data from a terminal to a machine, use an Item Data Storage unit. You can also install one in a satellite to store its readings.

Put a Wireless Transceiver beside each compatible bus or machine and pair the two transceivers with a Linker. They exchange data by type and hold **100 units per channel**. Both ends must be loaded.

Collect data from [satellites](satellite_builder.md), then use it in the [Observatory](observatory.md), the [Astrobody Data Processor](astrobody_data_processor.md), or [warp research](warp_travel.md).

## Crafting

### Data Bus

<RecipeFor id="adv_rocketry:data_bus" fallbackText="No crafting recipe is enabled for this item on this server." />

### Wireless Transceiver

<RecipeFor id="adv_rocketry:wireless_transceiver" fallbackText="No crafting recipe is enabled for this item on this server." />


## Processing Item Data Storage

<MachineRecipes item="adv_rocketry:item_data_storage" kind="processing" />

[Back to Power and automation](automation.md)
