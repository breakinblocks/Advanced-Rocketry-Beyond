// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.level.storage.WorldData;

/** Planet-local day length and weather without changing the overworld clock. */
public final class PlanetLevelData extends DerivedLevelData {
    private final Planet planet;
    private final ServerLevelData base;
    private final Runnable changed;
    private BlockPos spawn = new BlockPos(0, 80, 0);
    private float angle;

    public PlanetLevelData(WorldData world, Planet planet, Runnable changed) {
        super(world, world.overworldData());
        this.planet = planet;
        base = world.overworldData();
        this.changed = changed;
    }

    @Override
    public long getDayTime() {
        return (long) Math.floor(scaledDayTime()) + planet.dayTimeOffset;
    }

    private double scaledDayTime() {
        return (base.getDayTime() + (double) base.getDayTimeFraction()) * 24000d / planet.rotationPeriod;
    }

    // Note for me so I dont forget later.
    // NeoForge sends these alongside the integer day time so clients can advance the same clock.
    // Used to render the smooth sky transition instead of jerky updates
    @Override
    public float getDayTimeFraction() {
        double time = scaledDayTime();
        return (float) (time - Math.floor(time));
    }

    @Override
    public float getDayTimePerTick() {
        float rate = base.getDayTimePerTick();
        if (planet.rotationPeriod == 24000) return rate;
        return (float) ((rate < 0 ? 1 : rate) * 24000d / planet.rotationPeriod);
    }

    @Override
    public void setDayTime(long time) {
        planet.dayTimeOffset = time - (long) Math.floor(scaledDayTime());
        changed.run();
    }

    @Override
    public BlockPos getSpawnPos() {
        return spawn;
    }

    @Override
    public float getSpawnAngle() {
        return angle;
    }

    @Override
    public void setSpawn(BlockPos pos, float angle) {
        spawn = pos;
        this.angle = angle;
    }

    @Override
    public boolean isRaining() {
        return planet.breathable() && super.isRaining();
    }

    @Override
    public boolean isThundering() {
        return planet.atmosphere > 200 && super.isThundering();
    }
}
