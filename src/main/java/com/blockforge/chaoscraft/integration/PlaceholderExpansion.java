package com.blockforge.chaoscraft.integration;

import com.blockforge.chaoscraft.ChaosCraftPlugin;
import com.blockforge.chaoscraft.services.titlescreen.TitleScreenService;
import com.blockforge.chaoscraft.services.titlescreen.TitleScreenSession;
import com.blockforge.chaoscraft.services.titlescreen.PingTrackerService;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.text.NumberFormat;
import java.util.Locale;
import java.util.Optional;

/**
 * PlaceholderAPI expansion for ChaosCraft.
 *
 * Placeholders:
 *   %chaoscraft_timer_hh_mm_ss%
 *   %chaoscraft_timer_mm_ss%
 *   %chaoscraft_timer_m_ss%
 *   %chaoscraft_timer_ss_ms%
 *   %chaoscraft_timer_raw%
 *   %chaoscraft_mode%             - active mode name or "none"
 *   %chaoscraft_mode_active%      - "true" or "false"
 *   %chaoscraft_mode_timer_active% - "true"/"false" — BetterHud visibility
 *   %chaoscraft_mode_timer_flash%  - "true"/"false" — 10-tick alternation when low, permanent at 0:00
 *   %chaoscraft_survived%         - "true"/"false" for the requesting player
 *   %chaoscraft_health_formatted%  - "5,000/5,000" (current/max HP, comma-grouped integers)
 *   %chaoscraft_hunger_formatted%  - "20/20" (food level / 20)
 *   %chaoscraft_armor_formatted%   - "15/20" (armor points / 20)
 *   %chaoscraft_air_formatted%     - "300/300" (air ticks, empty when full at 300)
 *   %chaoscraft_absorption_formatted% - absorption hearts, empty if 0
 *   %chaoscraft_daybreak_prepare_ticks% - ticks left to prepare for Daybreak, 0 once the sun is up
 *   %chaoscraft_daybreak_length%  - how long Daybreak lasts, like 9:30, for startmodetimer
 *   %chaoscraft_daybreak_flash%   - when its timer starts to flash, like 1:00, for startmodetimer
 *   %chaoscraft_daybreak_step%    - how far the sun is across the sky, 0 (sunrise) to 23 (sunset)
 *   %chaoscraft_daybreak_heat%    - how hot the sun has made the player, 0 to 100
 *   %chaoscraft_blood_warning_ticks% - ticks left of the warning before Blood Night, 0 once it has begun
 *   %chaoscraft_blood_length%     - how long Blood Night lasts, like 9:30, for startmodetimer
 *   %chaoscraft_blood_flash%      - when its timer starts to flash, like 1:00, for startmodetimer
 *   %chaoscraft_blood_phase%      - warning, stealth, silence, chase or over, empty when it is not running
 *   %chaoscraft_blood_hud%        - "true" while the player has its screen. What is on it has names of the same kind,
 *                                   which are all in betterhud/bloodnight
 *   %chaoscraft_oblivion_trigger_ticks% - ticks left until Oblivion's song begins, 0 once it has
 *   %chaoscraft_oblivion_length%  - how long that lasts, like 4:07, for startmodetimer
 *   %chaoscraft_oblivion_flash%   - when its timer starts to flash, like 0:10, for startmodetimer
 *   %chaoscraft_oblivion_hud%     - "true" while the player has its screen. What is on it is in betterhud/oblivion
 *   %chaoscraft_hunter_spooky1%   - to spooky7: the words that flash in Armageddon
 *   %chaoscraft_hunter_rng%       - the number its health bar jumps to, 1 to 100
 *   %chaoscraft_hunter_active%    - "true" while the giant of Blood Night is there
 *   %chaoscraft_hunter_killed%    - "true" when the player has killed it, hunter_assisted when they have helped with that
 *   %chaoscraft_hunter_kill_count% - how often, and hunter_assist_count how often they have helped
 *   %chaoscraft_hunter_last_killer% - what they were called then, hunter_last_kill_time when that was (milliseconds since 1970)
 *                                   and hunter_last_session in which night. All three are empty when they never did
 *   %chaoscraft_badge%            - picture of the badge the player wears and a space, empty without one
 *   %chaoscraft_badge_name%       - name of the badge the player wears
 *   %chaoscraft_badges_count%     - how many badges the player has
 *   %chaoscraft_has_badge_<id>%   - "true"/"false"
 */
public class PlaceholderExpansion extends me.clip.placeholderapi.expansion.PlaceholderExpansion {

    private static final NumberFormat COMMA_FORMAT = NumberFormat.getIntegerInstance(Locale.US);
    private final ChaosCraftPlugin plugin;

    public PlaceholderExpansion(ChaosCraftPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "chaoscraft";
    }

    @Override
    public @NotNull String getAuthor() {
        return "BlockForgeStudios";
    }

    @Override
    public @NotNull String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onPlaceholderRequest(Player player, @NotNull String identifier) {
        var timer = plugin.getModeTimer();
        var manager = plugin.getModeManager();

        return switch (identifier.toLowerCase()) {
            // Timer formats
            case "timer_hh_mm_ss" -> timer.formatHhMmSs();
            case "timer_mm_ss" -> timer.formatMmSs();
            case "timer_m_ss" -> {
                // If timer HUD is active with a delay, return blank during delay
                var timerHud = plugin.getModeTimerHud();
                if (timerHud != null && timerHud.isActive() && timerHud.isDelaying()) {
                    yield "";
                }
                yield timer.formatMSs();
            }
            case "timer_ss_ms" -> timer.formatSsMs();
            case "timer_raw" -> timer.formatRaw();

            // Mode info
            case "mode" -> manager.getActiveModeName();
            case "mode_active" -> String.valueOf(manager.isAnyModeActive());

            // Badges
            case "badge" -> player == null || plugin.getBadgeService() == null ? ""
                    : plugin.getBadgeService().wornText(player.getUniqueId());
            case "badge_name" -> {
                var worn = player == null || plugin.getBadgeService() == null ? null
                        : plugin.getBadgeService().worn(player.getUniqueId());
                yield worn == null ? "" : worn.name();
            }
            case "badges_count" -> player == null || plugin.getBadgeService() == null ? "0"
                    : String.valueOf(plugin.getBadgeService().badges(player.getUniqueId()).size());

            // Player survival
            case "survived" -> {
                if (player == null || !manager.isAnyModeActive()) yield "false";
                yield String.valueOf(manager.getActiveMode().hasSurvived(player));
            }

            // Boss state
            case "bluemoon_isinvincible" -> {
                var bmMode = manager.getMode("bluemoon");
                if (bmMode instanceof com.blockforge.chaoscraft.modes.bluemoon.BlueMoonMode bm) {
                    yield String.valueOf(bm.getBossManager().isLaserActive());
                }
                yield "false";
            }
            // Daybreak
            case "daybreak_prepare_ticks", "daybreak_length", "daybreak_flash", "daybreak_step", "daybreak_heat" -> {
                if (!(manager.getMode("daybreak") instanceof com.blockforge.chaoscraft.modes.daybreak.DaybreakMode sun)) {
                    yield "0";
                }
                yield sun.placeholder(player, identifier.toLowerCase().substring("daybreak_".length()));
            }
            // Mode Points
            case "mode_points" -> {
                if (player == null) yield "0";
                var pts = plugin.getModePointsService();
                yield pts != null ? String.valueOf(pts.getPoints(player)) : "0";
            }
            case "mode_points_session" -> {
                var pts = plugin.getModePointsService();
                yield pts != null && pts.isSessionActive() ? "true" : "false";
            }

            // Per-player join ticks (0→20, for BetterHud animation sync)
            case "join_ticks" -> {
                if (player == null) yield "20";
                yield String.valueOf(plugin.getPlayerJoinTicks(player));
            }

            // Mode Timer HUD placeholders
            case "mode_timer_active" -> {
                var hud = plugin.getModeTimerHud();
                var mode = manager.getActiveMode();
                yield String.valueOf(hud != null && hud.isActive() && (mode == null || !mode.hasOwnTimer()));
            }
            case "mode_timer_flash" -> {
                var hud = plugin.getModeTimerHud();
                yield hud != null ? String.valueOf(hud.isFlashing()) : "false";
            }
            // Slide animation now uses join_ticks placeholder instead
            case "mode_color" -> {
                var hud = plugin.getModeTimerHud();
                yield hud != null ? hud.getColor() : "white";
            }
            case "mode_display_name" -> {
                var hud = plugin.getModeTimerHud();
                yield hud != null ? hud.getDisplayName() : "";
            }

            // ── Title Screen placeholders (merged from TitleScreenPlaceholders) ──
            case "loadingstatus" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "";
                Optional<TitleScreenSession> session = tsService.getSession(player.getUniqueId());
                yield session.filter(TitleScreenSession::isLoading)
                        .map(s -> s.getCurrentStage().getDisplayName()).orElse("");
            }
            case "loadingprogress" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "0";
                yield tsService.getSession(player.getUniqueId())
                        .filter(TitleScreenSession::isLoading)
                        .map(s -> String.valueOf(s.getProgress())).orElse("0");
            }
            case "isloading" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "false";
                yield String.valueOf(tsService.getSession(player.getUniqueId())
                        .map(TitleScreenSession::isLoading).orElse(false));
            }
            case "verificationcode" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "";
                yield tsService.getSession(player.getUniqueId())
                        .map(TitleScreenSession::getVerificationCode).orElse("");
            }
            case "awaitingverification" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "false";
                yield String.valueOf(tsService.getSession(player.getUniqueId())
                        .map(TitleScreenSession::isAwaitingVerification).orElse(false));
            }
            case "tickstill20" -> {
                var tsService = plugin.getTitleScreenService();
                if (tsService == null || player == null) yield "0";
                Optional<TitleScreenSession> session = tsService.getSession(player.getUniqueId());
                if (session.isEmpty() || !session.get().isInTitleScreen()) yield "0";
                long currentTick = plugin.getServer().getCurrentTick();
                long ticksSinceJoin = currentTick - session.get().getJoinTick();
                yield String.valueOf(20L - (ticksSinceJoin % 20L));
            }
            case "ping" -> {
                if (player == null) yield "0";
                var tsService = plugin.getTitleScreenService();
                if (tsService == null) yield String.valueOf(player.getPing());
                var pingTracker = tsService.getPingTracker();
                int ping = pingTracker.getPing(player);
                yield ping >= 0 ? String.valueOf(ping) : "0";
            }

            // Player Stats (kills, s-kills, mode survivals)
            case "kills" -> {
                if (player == null) yield "0";
                var stats = plugin.getPlayerStatsService();
                yield stats != null ? String.valueOf(stats.getKills(player.getUniqueId())) : "0";
            }
            case "s_kills" -> {
                if (player == null) yield "0";
                var stats = plugin.getPlayerStatsService();
                yield stats != null ? String.valueOf(stats.getSKills(player.getUniqueId())) : "0";
            }
            case "mode_survivals" -> {
                if (player == null) yield "0";
                var stats = plugin.getPlayerStatsService();
                yield stats != null ? String.valueOf(stats.getModeSurvivals(player.getUniqueId())) : "0";
            }

            // ── Formatted player stat placeholders ──
            case "health_formatted" -> {
                if (player == null) yield "";
                int current = (int) Math.ceil(player.getHealth());
                int max = (int) Math.ceil(player.getMaxHealth());
                yield COMMA_FORMAT.format(current) + "/" + COMMA_FORMAT.format(max);
            }
            case "hunger_formatted" -> {
                if (player == null) yield "";
                yield player.getFoodLevel() + "/20";
            }
            case "armor_formatted" -> {
                if (player == null) yield "";
                var armorAttr = player.getAttribute(org.bukkit.attribute.Attribute.ARMOR);
                int armorPoints = armorAttr != null ? (int) armorAttr.getValue() : 0;
                yield armorPoints + "/20";
            }
            case "air_formatted" -> {
                if (player == null) yield "";
                int air = player.getRemainingAir();
                int maxAir = player.getMaximumAir();
                if (air >= maxAir) yield "";
                yield air + "/" + maxAir;
            }
            case "absorption_formatted" -> {
                if (player == null) yield "";
                int absorption = (int) Math.ceil(player.getAbsorptionAmount());
                yield absorption > 0 ? String.valueOf(absorption) : "";
            }
            case "has_absorption" -> {
                if (player == null) yield "false";
                yield String.valueOf(player.getAbsorptionAmount() > 0);
            }
            case "health_pct" -> {
                if (player == null) yield "0";
                int pct = (int) Math.round((player.getHealth() / player.getMaxHealth()) * 100);
                yield String.valueOf(Math.max(0, Math.min(100, pct)));
            }
            case "hunger_pct" -> {
                if (player == null) yield "0";
                int pct = (int) Math.round((player.getFoodLevel() / 20.0) * 100);
                yield String.valueOf(Math.max(0, Math.min(100, pct)));
            }
            case "has_wither" -> {
                if (player == null) yield "false";
                yield String.valueOf(player.hasPotionEffect(org.bukkit.potion.PotionEffectType.WITHER));
            }
            case "has_poison" -> {
                if (player == null) yield "false";
                yield String.valueOf(player.hasPotionEffect(org.bukkit.potion.PotionEffectType.POISON));
            }
            case "has_regen" -> {
                if (player == null) yield "false";
                yield String.valueOf(player.hasPotionEffect(org.bukkit.potion.PotionEffectType.REGENERATION));
            }
            case "saturation" -> {
                if (player == null) yield "0";
                yield String.valueOf((int) player.getSaturation());
            }
            case "has_saturation" -> {
                if (player == null) yield "false";
                yield String.valueOf(player.getSaturation() > 0);
            }
            case "saturation_pct" -> {
                if (player == null) yield "0";
                // Saturation can be 0-20, same as food
                int pct = (int) Math.round((player.getSaturation() / 20.0) * 100);
                yield String.valueOf(Math.max(0, Math.min(100, pct)));
            }
            case "saturation_formatted" -> {
                if (player == null) yield "";
                int sat = (int) player.getSaturation();
                if (sat <= 0) yield "";
                yield sat + "/20";
            }

            default -> {
                if (identifier.toLowerCase().startsWith("blood_")) {
                    yield manager.getMode("bloodnight") instanceof com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode night
                            ? night.placeholder(player, identifier.toLowerCase().substring("blood_".length())) : "";
                }
                if (identifier.toLowerCase().startsWith("oblivion_")) {
                    yield manager.getMode("oblivion") instanceof com.blockforge.chaoscraft.modes.oblivion.OblivionMode oblivion
                            ? oblivion.placeholder(player, identifier.toLowerCase().substring("oblivion_".length())) : "";
                }
                if (identifier.toLowerCase().startsWith("hunter_")) {
                    String what = identifier.toLowerCase().substring("hunter_".length());
                    String word = plugin.getArmageddonWords().placeholder(what);
                    yield word == null && manager.getMode("bloodnight") instanceof com.blockforge.chaoscraft.modes.bloodnight.BloodNightMode night
                            ? night.hunter(player, what) : word;
                }
                // Does the player have this badge (%chaoscraft_has_badge_<id>%)
                if (identifier.startsWith("has_badge_")) {
                    String badgeId = identifier.substring("has_badge_".length());
                    var badgeSvc = plugin.getBadgeService();
                    if (badgeSvc != null && player != null) {
                        yield String.valueOf(badgeSvc.has(player.getUniqueId(), badgeId));
                    }
                    yield "false";
                }
                yield null;
            }
        };
    }
}
