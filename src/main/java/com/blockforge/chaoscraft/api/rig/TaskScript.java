package com.blockforge.chaoscraft.api.rig;

/**
 * An attack beaten by getting a job done before time runs out. It arrives, gives the players a while,
 * then either fizzles or goes off over the whole floor it holds them to. {@link Tasks} has ready-made
 * pieces for the usual jobs. A subclass builds in {@link #make}, poses in {@link #look}, follows the
 * job in {@link #work} and says in {@link #done} when it is finished.
 */
public abstract class TaskScript extends DodgeScript {
    private static final int BLAST_TICKS = 6;
    private static final int AFTERMATH = 30;

    private int doneAt = -1;
    /** The tick being played, for use in {@link #onStrike}. */
    protected int now;

    @Override
    protected final void build() {
        rail(yard());
        make();
    }

    /** Builds the bones. */
    protected abstract void make();

    /** Ticks players get for the job once the warning is over, at normal speed. Be generous. */
    protected abstract int window();

    /** What to do, in a few words. Shown to the players as it starts. */
    protected abstract String task();

    /** Poses everything. Every tick, before and after the job. */
    protected abstract void look(int t, Frame f);

    /** Follows the job: what has been picked up, who stands where. Every tick until done or out of time. */
    protected void work(int t, Frame f) {}

    /** Whether the job is done. */
    protected abstract boolean done();

    /** Radius of the floor the players are held in. The failure covers all of it. */
    protected float yardRadius() {
        return 12;
    }

    /** The sound and sparkle of having made it. */
    protected void succeed(Frame f) {
        f.sound("block.beacon.deactivate", 0, 2, 0, 3f, 1.4f);
        f.sound("entity.player.levelup", 0, 2, 0, 2f, 1.3f);
        f.particle("TOTEM_OF_UNDYING", 0, 2, 0, 60, 1.2f);
    }

    /** The sight and sound of failing. */
    protected void blast(Frame f) {
        f.sound("entity.generic.explode", 0, 1, 0, 4f, 0.6f);
        f.sound("entity.warden.sonic_boom", 0, 1, 0, 2f, 0.8f);
        f.particle("EXPLOSION_EMITTER", 0, 1, 0, 3, 1f);
        float ring = yardRadius() * 0.6f;
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            f.particle("EXPLOSION", sin(a) * ring, 1, cos(a) * ring, 2, 0.8f);
        }
    }

    /** The tick on which time is up. */
    public final int deadline() {
        return stage.warn() + Math.max(20, Math.round(window() / stage.speed()));
    }

    public final boolean succeeded() {
        return doneAt >= 0;
    }

    /** The tick the job was finished, or -1. */
    public final int succeededAt() {
        return doneAt;
    }

    /** 0 as the job starts, 1 as time runs out. */
    protected final float urgency() {
        return clamp01((now - stage.warn()) / (float) Math.max(1, deadline() - stage.warn()));
    }

    /** A place on a circle round the middle, for things that must not start under anyone's feet. */
    protected static float[] around(int index, int of, float radius, float turn) {
        double a = turn + Math.PI * 2 * index / Math.max(1, of);
        return new float[]{sin(a) * radius, cos(a) * radius};
    }

    private Fence yard() {
        return Fence.circle(0, 0, yardRadius());
    }

    @Override
    public Fence fence(int t) {
        return doneAt >= 0 || t >= deadline() + BLAST_TICKS ? null : yard();
    }

    @Override
    public final int duration() {
        return deadline() + AFTERMATH;
    }

    @Override
    protected final void frame(int t, Frame f) {
        now = t;
        if (t == 2) f.notice(task(), 0xFFD84A);
        if (doneAt < 0 && t >= 2 && t < deadline()) {
            work(t, f);
            if (done()) {
                doneAt = t;
                succeed(f);
            }
        }
        look(t, f);
        if (doneAt >= 0) return;
        if (t < deadline()) {
            countdown(t, f);
        } else if (t < deadline() + BLAST_TICKS) {
            if (t == deadline()) blast(f);
            f.hit(new Hit.Circle(0, 0, yardRadius() + 1, -1, 30));
        }
    }

    /** A ring of red sparks closing in, and a tick that quickens. */
    private void countdown(int t, Frame f) {
        int left = deadline() - t;
        if (t >= stage.warn() && t % 5 == 0) {
            float radius = lerp(yardRadius(), 1.5f, urgency());
            int dots = Math.min(60, Math.max(12, Math.round(radius * 5)));
            for (int i = 0; i < dots; i++) {
                double a = Math.PI * 2 * i / dots;
                f.dust(0xFF5533, sin(a) * radius, 0.15f, cos(a) * radius, 1, 0, 1.1f);
            }
        }
        if (left <= 100 && left % (left <= 40 ? 5 : 20) == 0) {
            f.sound("block.note_block.hat", 0, 1, 0, 3f, 1.1f + (100 - left) / 120f);
        }
    }
}
