package com.blockforge.chaoscraft.modes.bloodnight;

import com.blockforge.chaoscraft.api.dodge.ModelHost;
import com.blockforge.chaoscraft.modes.bloodnight.BloodConfig.Text;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Cue;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Move;
import com.blockforge.chaoscraft.modes.bloodnight.GiantMoves.Pose;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Level;

/** Shows staff the giant in front of them, with or without a night: everything it can do, or only one thing. */
final class GiantPreview extends BukkitRunnable {
    /** So far in front of them it stands, in blocks, and so far up and down it looks for the ground. */
    private static final int AHEAD = 16, UP = 6, DOWN = 16;
    /** What goes on and on is shown for so many seconds. After what it does only once it waits for a moment. */
    private static final double SHOWN = 4, WAITS = 0.6;
    /** Who looks at one right now. */
    private static final Map<UUID, GiantPreview> SHOWING = new HashMap<>();

    private final BloodNightMode mode;
    private final Player player;
    private final List<Move> moves;
    private final ModelHost model;
    private final Glow glow;
    private final Location at;
    private final double size;
    private final Neck neck;
    /** When the server stops in the middle of it. */
    private final Runnable vanish;
    private int next;
    private double since, lasts;

    private GiantPreview(BloodNightMode mode, Player player, List<Move> moves, Location at) throws ReflectiveOperationException {
        this.mode = mode;
        this.player = player;
        this.moves = moves;
        this.at = at;
        this.size = mode.config().number(BloodSetting.GIANT_SIZE);
        this.neck = new Neck(at.getYaw());
        this.model = ModelHost.spawn(at, GiantMoves.MODEL, (float) size, mode.config().whole(BloodSetting.SEEN_FROM));
        this.glow = new Glow(model, mode.config());
        this.vanish = model::remove;
    }

    /** Everything it can do, by name. */
    static List<String> names() {
        return List.copyOf(GiantMoves.readAll().keySet());
    }

    /**
     * @param name what to show of it, or null for everything it can do, one after the other
     * @return why it cannot be shown, or null
     */
    static String begin(BloodNightMode mode, Player player, String name) {
        Map<String, Move> all = GiantMoves.readAll();
        if (name != null && !all.containsKey(name)) return "It can do this: " + String.join(", ", all.keySet());
        if (!ModelHost.canShow(GiantMoves.MODEL)) return "ModelEngine does not have the model " + GiantMoves.MODEL + ".";
        GiantPreview last = SHOWING.get(player.getUniqueId());
        if (last != null) last.stop();
        try {
            GiantPreview preview = new GiantPreview(mode, player, name == null ? List.copyOf(all.values()) : List.of(all.get(name)), place(player));
            SHOWING.put(player.getUniqueId(), preview);
            mode.plugin().getModeManager().getPendingCleanups().add(preview.vanish);
            preview.runTaskTimer(mode.plugin(), 0L, 1L);
            return null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            mode.plugin().getLogger().log(Level.WARNING, "[Blood Night] The giant cannot be shown", e);
            return "It cannot be shown. The console says why.";
        }
    }

    /** On the ground in front of them, with its face to them. */
    private static Location place(Player player) {
        Location at = player.getLocation();
        double yaw = Math.toRadians(at.getYaw());
        at.add(-Math.sin(yaw) * AHEAD, 0, Math.cos(yaw) * AHEAD);
        Block block = at.clone().add(0, UP, 0).getBlock();
        for (int i = 0; i < UP + DOWN && block.isPassable(); i++) block = block.getRelative(0, -1, 0);
        if (!block.isPassable()) at.setY(block.getY() + 1);
        at.setYaw(at.getYaw() + 180);
        at.setPitch(0);
        return at;
    }

    @Override
    public void run() {
        if (!player.isOnline() || !player.getWorld().equals(at.getWorld()) || since >= lasts && next == moves.size()) {
            stop();
            return;
        }
        try {
            if (since >= lasts) {
                Move move = moves.get(next++);
                since = 0;
                lasts = move.loops() ? Math.max(SHOWN, move.length()) : move.length() + WAITS;
                Pose pose = Pose.of(move);
                model.play(move.name(), pose == null ? GiantMoves.FADE : pose.fade(), 1);
                player.sendActionBar(Component.text(move.name(), NamedTextColor.RED));
            }
            Move move = moves.get(next - 1);
            double part = move.loops() ? since % move.length() : since;
            for (Cue cue : move.between(part, part + 0.05)) heard(cue);
            neck.turn(at.getYaw(), Giant.on(at, size, 0, Giant.EYES, 0), player.getEyeLocation(), looks(move));
            model.to(at, neck.yaw(), neck.pitch());
            glow.tick(at);
            since += 0.05;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            mode.plugin().getLogger().log(Level.WARNING, "[Blood Night] The giant can no longer be shown", e);
            stop();
        }
    }

    private static double looks(Move move) {
        Pose pose = Pose.of(move);
        return pose == null ? 0 : pose.looks;
    }

    private void heard(Cue cue) {
        Text text = Giant.SCREAMS.contains(cue.name()) ? Text.NATURAL_SCREAM : Giant.SOUNDS.get(cue.name());
        if (text == null) return;
        for (Noise noise : Noise.of(mode.config().text(text))) noise.play(List.of(player), Giant.on(at, size, cue.right(), cue.up(), cue.ahead()), 0);
    }

    private void stop() {
        cancel();
        SHOWING.remove(player.getUniqueId(), this);
        mode.plugin().getModeManager().getPendingCleanups().remove(vanish);
        vanish.run();
    }
}
