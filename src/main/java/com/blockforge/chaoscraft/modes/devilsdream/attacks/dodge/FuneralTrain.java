package com.blockforge.chaoscraft.modes.devilsdream.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * A nightmare funeral runs on five rails. Three at a time are taken: hearses and their engine are too
 * tall to clear, but a line of lone coffins can be jumped. Change rails before they arrive.
 */
final class FuneralTrain extends DreamScript {
    private static final int TRACKS = 5;
    private static final float GAP = 2.2f;
    private static final float START = 10.5f;
    private static final int ENGINE = 0, HEARSE = 1, COFFIN = 2;

    private record Car(int type, float back, int place) {
        float half() {
            return type == ENGINE ? 1.3f : type == HEARSE ? 1.1f : 0.7f;
        }
    }

    private Bone rails;
    private final Bone[] lamps = new Bone[TRACKS * 2];
    private Bone[][] engines, hearses, coffins;
    private int waves, first, period;
    private int[][] track, way;
    private Car[][][] trains;

    @Override
    protected void build() {
        waves = Math.round(stage.option("trains"));
        first = stage.warn();
        period = Math.max(52, ticks(58)) + rest();
        track = new int[waves][3];
        way = new int[waves][3];
        trains = new Car[waves][3][];
        for (int w = 0; w < waves; w++) {
            List<Integer> free = new ArrayList<>(List.of(0, 1, 2, 3, 4));
            for (int i = 0; i < 3; i++) {
                // The very first funeral comes down the middle rail, where you are standing
                int pick = w == 0 && i == 0 ? 2 : free.get(stage.random.nextInt(free.size()));
                free.remove(Integer.valueOf(pick));
                track[w][i] = pick;
                way[w][i] = stage.random.nextBoolean() ? 1 : -1;
                // Coffins are far enough apart to land between one and the next
                float apart = Math.max(6, speed() * 16);
                trains[w][i] = i == 2
                        ? new Car[]{new Car(COFFIN, 0, 0), new Car(COFFIN, apart, 1), new Car(COFFIN, apart * 2, 2)}
                        : new Car[]{new Car(ENGINE, 0, 0), new Car(HEARSE, 2.7f, 0), new Car(HEARSE, 5.2f, 1)};
            }
        }
        rails = bone();
        for (int k = 0; k < TRACKS; k++) {
            float z = trackZ(k);
            Dream.box(rails, "iron_block", 0, 0.08f, z - 0.55f, 20, 0.08f, 0.14f);
            Dream.box(rails, "iron_block", 0, 0.08f, z + 0.55f, 20, 0.08f, 0.14f);
            for (int i = 0; i < 9; i++) Dream.box(rails, "dark_oak_planks", -9 + i * 2.25f, 0.03f, z, 0.45f, 0.05f, 1.7f);
        }
        for (int i = 0; i < lamps.length; i++) {
            lamps[i] = bone();
            Dream.box(lamps[i], "polished_blackstone", 0, 0.7f, 0, 0.22f, 1.4f, 0.22f);
            Dream.box(lamps[i], "redstone_block", 0, 1.65f, 0, 0.55f, 0.55f, 0.55f);
        }
        engines = new Bone[4][1];
        hearses = new Bone[4][2];
        coffins = new Bone[2][3];
        for (Bone[] set : engines) set[0] = engine();
        for (Bone[] set : hearses) for (int i = 0; i < set.length; i++) set[i] = hearse();
        for (Bone[] set : coffins) for (int i = 0; i < set.length; i++) set[i] = coffin();
        hold(Fence.box(0, 0, 8, 5.2f));
    }

    private Bone engine() {
        Bone b = bone();
        Dream.box(b, "blackstone", 0.2f, 1.1f, 0, 2.3f, 1.4f, 1.5f);
        Dream.box(b, "polished_blackstone_bricks", -0.8f, 2.1f, 0, 0.9f, 0.8f, 1.7f);
        Dream.box(b, "netherite_block", 0.7f, 2.2f, 0, 0.45f, 0.9f, 0.45f);
        Dream.box(b, "bone_block", 1.45f, 1.2f, 0, 0.3f, 1.0f, 1.1f);
        Dream.box(b, "shroomlight", 1.62f, 1.4f, -0.28f, 0.06f, 0.25f, 0.25f);
        Dream.box(b, "shroomlight", 1.62f, 1.4f, 0.28f, 0.06f, 0.25f, 0.25f);
        for (int x = -1; x <= 1; x++) Dream.box(b, "iron_block", x * 0.85f, 0.35f, 0, 0.55f, 0.55f, 1.8f);
        return b;
    }

    private Bone hearse() {
        Bone b = bone();
        Dream.box(b, "dark_oak_planks", 0, 0.75f, 0, 2.2f, 0.4f, 1.5f);
        Dream.box(b, "black_stained_glass", 0, 1.5f, 0, 1.9f, 1.1f, 1.3f);
        Dream.box(b, "black_wool", 0, 2.2f, 0, 2.2f, 0.3f, 1.55f);
        Dream.box(b, "crimson_planks", 0, 1.25f, 0, 1.4f, 0.5f, 0.7f);
        for (int x = -1; x <= 1; x += 2) {
            Dream.box(b, "purple_wool", x * 0.9f, 2.55f, 0, 0.25f, 0.5f, 0.25f);
            Dream.box(b, "iron_block", x * 0.75f, 0.35f, 0, 0.55f, 0.55f, 1.75f);
        }
        return b;
    }

    private Bone coffin() {
        Bone b = bone();
        Dream.box(b, "spruce_planks", 0, 0.3f, 0, 1.4f, 0.4f, 0.9f);
        Dream.box(b, "dark_oak_planks", 0.1f, 0.52f, 0, 1.0f, 0.1f, 0.65f);
        Dream.box(b, "gold_block", 0.15f, 0.58f, 0, 0.6f, 0.05f, 0.1f);
        Dream.box(b, "gold_block", 0.28f, 0.58f, 0, 0.1f, 0.05f, 0.36f);
        for (int x = -1; x <= 1; x += 2) Dream.box(b, "iron_block", x * 0.45f, 0.08f, 0, 0.28f, 0.18f, 1.1f);
        return b;
    }

    /** Swaps one of a wave's rails for the one nearest you, if none of them is it already. */
    private void aim(int w) {
        int yours = Math.max(0, Math.min(TRACKS - 1, Math.round(stage.target.pos.z / GAP) + 2));
        for (int i = 0; i < 3; i++) if (track[w][i] == yours) return;
        track[w][stage.random.nextInt(3)] = yours;
        replan();
    }

    private static float trackZ(int k) {
        return (k - 2) * GAP;
    }

    private int waveAt(int w) {
        return first + w * period;
    }

    private float speed() {
        return 0.46f * stage.speed();
    }

    /** The middle of a car along x. */
    private float carX(int w, int i, Car car, int t) {
        float run = (t - waveAt(w)) * speed() - car.back();
        return way[w][i] * (-START + run);
    }

    @Override
    public int duration() {
        return waveAt(waves - 1) + (int) Math.ceil((2 * START + Math.max(6, speed() * 16) * 2 + 2) / speed()) + 6;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>(18);
        for (int w = 0; w < waves; w++) {
            if (t < waveAt(w)) continue;
            for (int i = 0; i < 3; i++) {
                for (Car car : trains[w][i]) {
                    float x = carX(w, i, car, t);
                    if (Math.abs(x) > START) continue;
                    hits.add(new Hit.Rect(x, trackZ(track[w][i]), car.half(), car.type() == COFFIN ? 0.95f : 1.0f, 0, 0,
                            car.type() == COFFIN ? 0.55f : 2.6f));
                }
            }
        }
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / 16f);
        put(f, rails, 0, -0.2f * (1 - rise), 0);
        for (Bone[] set : engines) hide(f, set);
        for (Bone[] set : hearses) hide(f, set);
        for (Bone[] set : coffins) hide(f, set);
        for (Bone lamp : lamps) f.bone(lamp).hide();
        // Every funeral after the first is booked on the rail you are on when its lamps light
        for (int w = 1; w < waves; w++) if (t == Math.max(1, waveAt(w) - lead())) aim(w);
        for (int w = 0; w < waves; w++) {
            int into = t - waveAt(w);
            if (into < -lead()) continue;
            for (int i = 0; i < 3; i++) {
                float z = trackZ(track[w][i]);
                if (into < 4) {
                    Frame.State lamp = put(f, lamps[track[w][i] * 2 + (way[w][i] > 0 ? 0 : 1)], -way[w][i] * 8.8f, 0, z);
                    lamp.visible = t % 8 < 5;
                    if (into == -lead()) f.sound("block.bell.use", -way[w][i] * 8, 1.5f, z, 2, 0.6f + i * 0.2f);
                }
                if (into < 0) continue;
                for (Car car : trains[w][i]) {
                    float x = carX(w, i, car, t);
                    Bone bone = car.type() == ENGINE ? engines[(w * 2 + i) % 4][0]
                            : car.type() == HEARSE ? hearses[(w * 2 + i) % 4][car.place()]
                            : coffins[w % 2][car.place()];
                    if (Math.abs(x) > START) continue;
                    Frame.State state = put(f, bone, x, car.type() == COFFIN ? 0 : sin(t * 0.8) * 0.05f, z);
                    state.visible = true;
                    if (way[w][i] < 0) state.rotY(PI);
                    if (t % 6 == 0 && car.type() == ENGINE) {
                        f.particle("LARGE_SMOKE", x, 2.9f, z, 6, 0.3f);
                        f.sound("block.piston.extend", x, 0.5f, z, 2, 0.5f);
                    }
                    if (t % 8 == 0 && car.type() == COFFIN) f.sound("block.wood.step", x, 0.3f, z, 2, 0.5f);
                }
            }
            if (into == 0) f.sound("entity.ghast.warn", 0, 3, 0, 3, 0.5f);
        }
        if (t == 4) f.notice("Watch the lamps: change rails, and jump the loose coffins", 0xD8C8A0);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return steer(t, me, "Change rails");
    }

    @Override
    public int immunityTicks() {
        return 14;
    }
}
