package advRocketry.space;

import advRocketry.life.AtmosphereSync;
import advRocketry.life.LifeSupportRegistry;
import advRocketry.life.OxygenBlockEntity;
import advRocketry.life.SealedRooms;
import advRocketry.orbit.Station;
import advRocketry.orbit.StationLogic;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("adv_rocketry")
@PrefixGameTestTemplate(false)
public final class AtmosphereVisualTests {
    @GameTest(template = "empty")
    public static void planetSnapshotContainsOnlyClientData(GameTestHelper helper) {
        Planet planet = GalaxyData.get(helper.getLevel().getServer()).planets.get(1);
        var snapshot = PlanetSnapshot.of(planet);
        var encoded =
                PlanetSnapshot.CODEC.encodeStart(NbtOps.INSTANCE, snapshot).getOrThrow();
        Planet copy = PlanetSnapshot.CODEC
                .parse(NbtOps.INSTANCE, encoded)
                .getOrThrow()
                .planet();
        helper.assertTrue(
                copy.id == planet.id
                        && copy.dimension.equals(planet.dimension)
                        && copy.biomes.equals(planet.biomes)
                        && copy.atmosphere == planet.atmosphere,
                "Client snapshot lost navigation or visual fields");
        helper.assertTrue(
                copy.ores.isEmpty()
                        && copy.spawns.isEmpty()
                        && copy.laserOres.isEmpty()
                        && !encoded.toString().contains("crater_biome_weights"),
                "Snapshot leaked server-only data");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void originalPressureFogAndAltitudeDensityBoundaries(GameTestHelper helper) {
        var vacuum = AtmosphereVisuals.fog(0, false, 100);
        var normal = AtmosphereVisuals.fog(100, false, 100);
        var dense = AtmosphereVisuals.fog(200, false, 100);
        var visor = AtmosphereVisuals.fog(800, true, 100);
        helper.assertTrue(
                Math.abs(vacuum.near() - 150) < .01 && Math.abs(vacuum.far() - 200.2) < .01,
                "Vacuum fog does not use the original extended view distance");
        helper.assertTrue(
                Math.abs(normal.near() - 75) < .01 && dense.near() == -150 && dense.far() == 100,
                "Dense atmosphere did not thicken the foreground fog");
        helper.assertTrue(
                visor.equals(normal) && AtmosphereVisuals.fog(800, false, 100).equals(dense),
                "Atmosphere visor or density cap differs from original fog rules");
        helper.assertTrue(
                AtmosphereVisuals.densityAtHeight(200, 0) == 2
                        && AtmosphereVisuals.densityAtHeight(200, 256) == 2
                        && AtmosphereVisuals.densityAtHeight(200, 356) == 1
                        && AtmosphereVisuals.densityAtHeight(200, 456) == 0
                        && AtmosphereVisuals.densityAtHeight(0, 64) == 0,
                "Sky density does not fade across the original 256-to-456 altitude interval");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void localPressureFollowsActiveVentRoomAndReturnsOutside(GameTestHelper helper) {
        var level = helper.getLevel();
        var planet = GalaxyData.get(level.getServer()).planet(level);
        int pressure = planet.atmosphere;
        var player = FakePlayerFactory.getMinecraft(level);
        BlockPos pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlock(pos, LifeSupportRegistry.VENT.get().defaultBlockState(), 3);
        var vent = (OxygenBlockEntity) level.getBlockEntity(pos);
        try {
            planet.atmosphere = 175;
            vent.setRoom(Set.of(pos.above()));
            vent.active = true;
            SealedRooms.register(vent);
            player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
            helper.assertTrue(AtmosphereSync.pressure(player) == 100, "Active room did not override planet pressure");
            player.setPos(pos.getX() + 2, pos.getY() + 1, pos.getZ());
            helper.assertTrue(AtmosphereSync.pressure(player) == 175, "Room pressure leaked outside its sealed volume");
            player.setPos(pos.getX() + .5, pos.getY() + 1, pos.getZ() + .5);
            vent.active = false;
            helper.assertTrue(AtmosphereSync.pressure(player) == 175, "Unpowered vent retained its pressure override");
        } finally {
            planet.atmosphere = pressure;
            SealedRooms.remove(vent);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stationVisualSnapshotUsesSavedRadiusWithoutPackedInventories(GameTestHelper helper) {
        var galaxy = new GalaxyData();
        Station station = new Station();
        station.deployed = true;
        station.radius = 1024;
        station.orbitPlanet = 1;
        station.x = 0;
        station.z = 0;
        station.structure = new CompoundTag();
        station.fuel = 123;
        station.altitude = 50;
        station.rotationAngle[1] = 30;
        long id = galaxy.newStation(station);
        var snapshot = GalaxySync.stationSnapshot(galaxy).getCompound(Long.toString(id));
        helper.assertTrue(
                !snapshot.contains("structure")
                        && !snapshot.contains("fuel")
                        && snapshot.getFloat("orbital_altitude") == 50
                        && snapshot.getDouble("rotation_angle_y") == 30,
                "Visual packet included packed blocks or lost orbital properties");
        helper.assertTrue(
                StationLogic.at(List.of(Station.load(snapshot)), new BlockPos(500, 120, 0)) != null
                        && StationLogic.at(List.of(Station.load(snapshot)), new BlockPos(1024, 120, 0)) == null,
                "Client and server station bounds do not honor the saved radius");
        snapshot.remove("station_radius");
        helper.assertTrue(
                StationLogic.at(List.of(Station.load(snapshot)), new BlockPos(128, 120, 0)) == null,
                "Old saves lost their 128-block fallback radius");
        snapshot.putInt("station_radius", 1024);
        snapshot.putLong("attached_to", 7);
        helper.assertTrue(
                StationLogic.at(List.of(Station.load(snapshot)), BlockPos.ZERO) == null,
                "Attached station fragments were treated as independent orbital bodies");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void twilightLuminosityAndEclipsesFollowOriginalBoundaries(GameTestHelper helper) {
        Star sol = new Star(0, "Sol", 100, 1, 0, 0, false);
        helper.assertTrue(
                Math.abs(AtmosphereVisuals.perceivedLight(sol, 100) - 1) < .0001
                        && AtmosphereVisuals.perceivedLight(sol, 200) < 1,
                "Stellar distance does not attenuate perceived daylight");
        helper.assertTrue(
                AtmosphereVisuals.surfaceLight(100, 0, .25, false) == .25
                        && AtmosphereVisuals.surfaceLight(100, 0, .25, true) == 1
                        && AtmosphereVisuals.surfaceLight(100, .5f, 1, false) == 0,
                "Night-vision visor, noon or night surface illumination is incorrect");
        Planet moon = new Planet(1, "Luna");
        moon.orbitalDistance = 100;
        double eclipse = AtmosphereVisuals.eclipse(moon, Math.PI, 100);
        helper.assertTrue(
                eclipse > 0
                        && eclipse < .1
                        && AtmosphereVisuals.eclipse(moon, 0, 100) == 1
                        && Math.abs(AtmosphereVisuals.eclipse(moon, -Math.PI, 100) - eclipse) < .0001,
                "Eclipse attenuation did not track conjunction and retrograde angles");
        moon.orbitalPhi = 90;
        helper.assertTrue(
                AtmosphereVisuals.eclipse(moon, Math.PI, 100) == 1,
                "Polar orbit eclipsed a sun outside its orbital plane");
        var dawn = AtmosphereVisuals.twilight(.25f, 1, 1);
        helper.assertTrue(
                dawn != null
                        && dawn[3] > .99
                        && dawn[0] > dawn[1]
                        && AtmosphereVisuals.twilight(0, 1, 1) == null
                        && AtmosphereVisuals.twilight(.25f, 0, 1) == null,
                "Twilight did not require a horizon sun and an atmosphere");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void entryHeatFollowsTheAir(GameTestHelper helper) {
        for (double radii = .7; radii < 1.2; radii += .01)
            helper.assertTrue(AtmosphereVisuals.orbitHeat(0, radii) == 0, "A world without air heats a ship in space");
        for (double height = 0; height < 300; height += 5)
            helper.assertTrue(
                    AtmosphereVisuals.descentHeat(0, height) == 0, "A world without air heats a landing ship");
        for (int pressure : new int[] {10, 100, 200, 800}) {
            float crossing = AtmosphereVisuals.orbitHeat(pressure, Math.sqrt(.5));
            helper.assertTrue(crossing > 0 && crossing <= 1, "Pressure " + pressure + " gives heat " + crossing);
            helper.assertTrue(
                    crossing == AtmosphereVisuals.descentHeat(pressure, 200), "The heat jumps when the ship crosses");
            helper.assertTrue(
                    AtmosphereVisuals.orbitHeat(pressure, 1.1) == 0 && AtmosphereVisuals.descentHeat(pressure, 45) == 0,
                    "The ship is hot in high orbit or at the flip");
            float before = crossing;
            for (int height = 200; height >= 0; height--) {
                float now = AtmosphereVisuals.descentHeat(pressure, height);
                helper.assertTrue(now <= before, "The ship heats up again at " + height);
                before = now;
            }
        }
        helper.assertTrue(
                AtmosphereVisuals.descentHeat(20, 200) < AtmosphereVisuals.descentHeat(100, 200)
                        && AtmosphereVisuals.descentHeat(100, 200) < AtmosphereVisuals.descentHeat(200, 200),
                "Denser air does not heat more");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void engineSoundFollowsTheAir(GameTestHelper helper) {
        var outside = AtmosphereVisuals.engineSound(0, false);
        var aboard = AtmosphereVisuals.engineSound(0, true);
        helper.assertTrue(outside.volume() == 0, "The engine is heard through empty space");
        helper.assertTrue(
                aboard.volume() > .1 && aboard.volume() < .5 && aboard.pitch() < .8,
                "Riders do not hear a low rumble: " + aboard);
        for (boolean rider : new boolean[] {false, true}) {
            for (float density : new float[] {1, 2, 16}) {
                var full = AtmosphereVisuals.engineSound(density, rider);
                helper.assertTrue(
                        Math.abs(full.volume() - 1) < 1e-6 && Math.abs(full.pitch() - 1) < 1e-6,
                        "Normal air changes the engine sound: " + full);
            }
            var before = AtmosphereVisuals.engineSound(0, rider);
            for (float density = .05f; density <= 1; density += .05f) {
                var now = AtmosphereVisuals.engineSound(density, rider);
                helper.assertTrue(
                        now.volume() > before.volume() && now.pitch() > before.pitch(),
                        "Thicker air does not carry more sound at " + density);
                before = now;
            }
        }
        for (double radii = .7; radii < 1.2; radii += .01)
            helper.assertTrue(AtmosphereVisuals.orbitDensity(0, radii) == 0, "A world without air has air in orbit");
        helper.assertTrue(
                AtmosphereVisuals.orbitDensity(150, Math.sqrt(.5)) == 1.5f
                        && AtmosphereVisuals.orbitDensity(150, .9) == 0
                        && AtmosphereVisuals.orbitDensity(150, .8) > AtmosphereVisuals.orbitDensity(150, .85),
                "The air does not thin out with height");
        helper.succeed();
    }
}
