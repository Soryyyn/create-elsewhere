package io.github.soryyyn.elsewhere.registry;

import io.github.soryyyn.elsewhere.CreateElsewhere;
import io.github.soryyyn.elsewhere.depths.Depth;
import java.util.List;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

public final class ElsewhereSounds {
    /** A Sampling Syringe pricking a mob: one sound at one of three pitches. */
    public static final SoundEvent SAMPLING_SYRINGE_SAMPLE = register("item.sampling_syringe.sample");
    /** A full one being emptied into a Cloning Chamber. */
    public static final SoundEvent SAMPLING_SYRINGE_EMPTY = register("item.sampling_syringe.empty");
    /** The Unstable Matter in a Cloning Chamber before its copies come out: as long as it bubbles, 2 seconds. */
    public static final SoundEvent CLONING_CHAMBER_BUBBLE = register("block.cloning_chamber.bubble");
    /** Copies bursting out of a Cloning Chamber. Ringing swells first: the hit comes half a second in. */
    public static final SoundEvent CLONING_CHAMBER_BURST = register("block.cloning_chamber.burst");

    /** A contraption under the pressure of the void: it groans as a whole, then one block creaks and breaks off. */
    public static final SoundEvent CONTRAPTION_GROAN = register("contraption.groan");
    public static final SoundEvent CONTRAPTION_CREAK = register("contraption.creak");
    public static final SoundEvent CONTRAPTION_BREAK = register("contraption.break");
    /** Void Resistance about to run out in the void. */
    public static final SoundEvent VOID_RESISTANCE_CREAK = register("effect.void_resistance.creak");
    /** A comet hitting something, and one that bursts far down in the void. */
    public static final SoundEvent COMET_STRIKE = register("entity.comet.strike");
    public static final SoundEvent COMET_BURST = register("entity.comet.burst");
    /** What one hears of a comet that comes closer. */
    public static final SoundEvent COMET_FALL = register("entity.comet.fall");
    /** As the ice of a Black Frost grows over a mob, and when it breaks. */
    public static final SoundEvent FROST_FREEZES = register("weather.black_frost.freezes");
    public static final SoundEvent FROST_THAWS = register("weather.black_frost.thaws");
    /** The weathers of the End: each is heard coming, then it sounds for as long as it lasts. */
    public static final SoundEvent COMET_SHOWER_NEARS = register("weather.comet_shower.nears");
    public static final SoundEvent PRESSURE_WIND_NEARS = register("weather.pressure_wind.nears");
    public static final SoundEvent BLACK_FROST_NEARS = register("weather.black_frost.nears");
    public static final SoundEvent WEATHER_PRESSURE_WIND = register("weather.pressure_wind");
    /** Before a gust the wind draws its breath, and then it blows. */
    public static final SoundEvent WIND_BREATH = register("weather.pressure_wind.breath");
    public static final SoundEvent WIND_GUST = register("weather.pressure_wind.gust");

    /** A Void Lung that is full, one that is about to implode, and one that implodes. */
    public static final SoundEvent VOID_LUNG_FULL = register("block.void_lung.full");
    public static final SoundEvent VOID_LUNG_HISS = register("block.void_lung.hiss");
    public static final SoundEvent VOID_LUNG_IMPLODE = register("block.void_lung.implode");
    /** An Intake: the air it draws, a click for each step its flaps open, as they slam shut, and something going down. */
    public static final SoundEvent INTAKE_DRAW = register("block.intake.draw");
    public static final SoundEvent INTAKE_CLICK = register("block.intake.click");
    public static final SoundEvent INTAKE_SLAM = register("block.intake.slam");
    public static final SoundEvent INTAKE_SWALLOW = register("block.intake.swallow");
    /**
     * A Voidport: its doors as they shut and as they give way, a package pulled apart and one built again,
     * the thump as it is gone or there, and the doors as they open.
     */
    public static final SoundEvent VOIDPORT_SHUT = register("block.voidport.shut");
    public static final SoundEvent VOIDPORT_STRAIN = register("block.voidport.strain");
    public static final SoundEvent VOIDPORT_PULL = register("block.voidport.pull");
    public static final SoundEvent VOIDPORT_BUILD = register("block.voidport.build");
    public static final SoundEvent VOIDPORT_THUMP = register("block.voidport.thump");
    public static final SoundEvent VOIDPORT_OPEN = register("block.voidport.open");
    /**
     * An Unstable Station: as it wakes, the matter on its way to the train, single specks landing on it, and the train as it goes and as it comes.
     * Who rides in it hears the matter close over them, and open again.
     */
    public static final SoundEvent UNSTABLE_STATION_WAKE = register("block.unstable_station.wake");
    public static final SoundEvent UNSTABLE_STATION_GATHER = register("block.unstable_station.gather");
    public static final SoundEvent UNSTABLE_STATION_PATTER = register("block.unstable_station.patter");
    public static final SoundEvent UNSTABLE_STATION_GO = register("block.unstable_station.go");
    public static final SoundEvent UNSTABLE_STATION_COME = register("block.unstable_station.come");
    public static final SoundEvent UNSTABLE_STATION_CLOSE = register("block.unstable_station.close");
    public static final SoundEvent UNSTABLE_STATION_OPEN = register("block.unstable_station.open");
    /** A Vacuum Canister filled and emptied by hand, or run empty in a Canister Rack, and a Canister Pump that grips one, its strokes, and as it lets go. */
    public static final SoundEvent VACUUM_CANISTER_FILL = register("block.vacuum_canister.fill");
    public static final SoundEvent VACUUM_CANISTER_EMPTY = register("block.vacuum_canister.empty");
    public static final SoundEvent CANISTER_PUMP_GRIP = register("block.canister_pump.grip");
    public static final SoundEvent CANISTER_PUMP_STROKE = register("block.canister_pump.stroke");
    public static final SoundEvent CANISTER_PUMP_RELEASE = register("block.canister_pump.release");

    static {
        for (Depth depth : Depth.values())
            for (String kind : List.of("loop", "additions"))
                register("ambient." + depth.biome.identifier().getPath() + "." + kind);
    }

    private ElsewhereSounds() {
    }

    private static SoundEvent register(String path) {
        Identifier id = CreateElsewhere.asResource(path);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
    }

    public static void register() {
    }
}
