---
navigation:
  title: Cables, pipes, and conduits
  icon: adv_rocketry:energy_cable
  position: 25
  parent: automation.md
item_ids:
  - adv_rocketry:energy_cable
  - adv_rocketry:fluid_pipe
  - adv_rocketry:item_conduit
---

# Cables, pipes, and conduits

Right-click a cable to configure its six faces. **Extract** pulls from the adjacent machine, **Insert** sends to it, and **Disabled** disconnects that face, even from another cable. New faces start on Insert. Set the one touching your source to Extract.

| Network | Rate |
| --- | --- |
| Energy | 5,000 FE/t per machine input and output connection |
| Fluid | 4,000 mB/t per connected network |
| Items | 16 items per second per connected network |

Two energy inputs and two outputs can sustain **10,000 FE/t**. Each output connection tops out at 5,000 FE/t, and a connected machine may accept less. The network checks up to 256 slots or tanks per source attempt and 2,048 per network tick. If it hasn't found a match yet, it resumes where it stopped on the next pass.

**Round robin** sends successive items to different destinations that can accept them. Fill-first fills one destination before moving on. The ghost filter applies to this conduit's machine connections. Click it with an item to match its type and components. You keep the item. Click it with an empty cursor to clear it.

Choose whether extraction ignores the redstone signal, runs while the signal is on, or runs while it's off. Check the source endpoint if connected cables remain idle.

## Side filters and routing

Use the first row to change connection modes, then choose a face with the direction buttons below. Each face has nine ghost entries. Click with an item or filled container, or drag an item or fluid from JEI. You keep what you used. Click an entry with an empty cursor to clear it. The single item slot filters all faces unless you set a filter on an individual face.

**Filter off** lets the shared filter decide what passes. An **Allowlist** passes matching entries and blocks everything when empty. A **Denylist** blocks matching entries. **Exact** checks the type and its components. **Identity** checks only the item or fluid type. To enter a tag, type the slot number and tag, such as `1=c:ingots/iron`, then press **Tag**. Hover over a paper entry to read its tag.

Higher **Priority** destinations receive items first. Anything left over goes to lower priorities. Within a priority group, the source can use legacy order, nearest, furthest, random, or round robin. Distance counts pipe hops. Source-side round robin picks a new preferred destination each operation. The shared item round-robin control distributes individual items.

On the selected face, **Pull** controls when a redstone signal allows extraction. **Push** controls when it allows insertion. **Cap** cycles from one unit per extraction through larger amounts up to the network's normal maximum. **Channel** cycles between uncolored (-1) and 16 dye channels. Two pipes join only when their channels match, so an uncolored pipe can't bridge colors. Click a pipe with a dye to set its channel or use a tagged wrench to toggle the face between disconnected and Insert.

## Retry delays, sensors, and overflow

Turn on **Retry** if empty sources are wasting scans. It's off by default. Each face waits exponentially longer after a failed attempt, up to 80 ticks for items, 20 for fluids, or 4 for energy. Moving anything resets the delay. If you change the configuration or what a connected machine can supply or accept, the source can try again right away. If you just add items to a connected inventory, the source may wait until the next retry. Item pipes normally check once a second.

With **Sensor on**, a successful transfer at this endpoint sends a redstone signal at strength 15 to adjacent blocks for 20 ticks. Keep the signal off the endpoint's own Pull/Push wiring unless you want it to control the next transfer.

Leave **Void off** (the default) to keep undelivered items or fluids. With **VOID ON**, an Insert face deletes matching overflow after trying every eligible receiver. The face's filter and its **Push** setting still apply. Jade shows the channel, priority, last transfer amount, retry state, and disposal setting without scanning inventories.

## Storage and crafting

Open **Storage** on an Item Conduit to browse inventories on eligible Extract faces, 36 entries per page. Search by name or `@mod`. Left-click to withdraw up to a stack or right-click for one. The list refreshes while it's open and checks stock again when you click. It displays counts up to 99 and lists up to 4,096 distinct stacks. A large inventory can take several ticks to scan.

**Deposit held** sends the stack on your cursor through eligible Insert faces. Both ends still check their filters and redstone signal settings. Each open terminal can check 256 inventories per tick for manual transfers, independently of automatic transfers. You keep anything that won't fit, even with voiding enabled.

Place withdrawn ingredients in the crafting grid and take the result with a normal click. Shift-clicking the result is disabled. **Refill grid** pulls more of the exact ingredients you placed, up to a stack per occupied cell. Crafting uses only ingredients you've collected and handles containers like ordinary crafting. Close the terminal to stop scanning and return the grid's contents to your inventory. Anything that doesn't fit drops beside you.

## Fluid locks and buffers

To lock the connected, loaded pipe network to one fluid, sneak and right-click a fluid pipe with a **filled bucket**. You keep the bucket. Any fluid already in the pipes stays there.

With an **empty bucket**, the same action discards all the fluid buffered in the loaded network. Fluid in connected machines stays in their tanks, and the network keeps its lock. To remove the lock, select **Clear fluid lock** in the menu.

If two branches have incompatible locks or fluids in their buffers, the joined network stops transferring. Check both branches before reconnecting them.

Traveling bands show when a transfer succeeds. Undelivered items and fluids stay buffered. A route pauses in unloaded chunks and resumes when they load. Pipes won't load chunks themselves. Split networks larger than **4,096 sections**.

Use a [pipe-sealer frame](habitats.md) where cables cross a pressurized wall.

## Crafting

### Energy Cable

<RecipeFor id="adv_rocketry:energy_cable" fallbackText="No crafting recipe is enabled for this item on this server." />

### Fluid Pipe

<RecipeFor id="adv_rocketry:fluid_pipe" fallbackText="No crafting recipe is enabled for this item on this server." />

### Item Conduit

<RecipeFor id="adv_rocketry:item_conduit" fallbackText="No crafting recipe is enabled for this item on this server." />


[Back to Power and automation](automation.md)
