package com.blockforge.chaoscraft.services.badges;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;

/** The /badges menu: everything there is to earn, and a click to wear one. */
public final class BadgeMenu implements Listener {

    private static final int SIZE = 54;
    private static final int FIRST = 9;
    private static final int PER_PAGE = 36;
    private static final int[] TABS = {2, 3, 4, 5, 6};
    private static final int BACK = 45;
    private static final int WHO = 49;
    private static final int NEXT = 53;
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.US);

    /** One open menu. {@code group} null shows every badge. */
    private static final class View implements InventoryHolder {
        final OfflinePlayer owner;
        final String name;
        Badge.Group group;
        int page;
        final Map<Integer, Badge> shown = new HashMap<>();
        Inventory inventory;

        View(OfflinePlayer owner) {
            this.owner = owner;
            this.name = owner.getName() == null ? "Someone" : owner.getName();
        }

        @Override
        public @NotNull Inventory getInventory() {
            return inventory;
        }
    }

    private final BadgeService badges;

    public BadgeMenu(BadgeService badges) {
        this.badges = badges;
    }

    /** @param owner whose badges to show: only your own can be worn */
    public void open(Player viewer, OfflinePlayer owner) {
        View view = new View(owner);
        String title = owner.getUniqueId().equals(viewer.getUniqueId()) ? "Your badges" : view.name + "'s badges";
        view.inventory = Bukkit.createInventory(view, SIZE, Component.text(title));
        draw(viewer, view);
        viewer.openInventory(view.inventory);
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder(false) instanceof View view)) return;
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player) || event.getClickedInventory() != view.inventory) return;

        int slot = event.getSlot();
        for (int i = 0; i < TABS.length; i++) {
            if (slot == TABS[i]) {
                view.group = i == 0 ? null : Badge.Group.values()[i - 1];
                view.page = 0;
                turned(player, view);
                return;
            }
        }
        if (slot == BACK && view.page > 0) {
            view.page--;
            turned(player, view);
        } else if (slot == NEXT && (view.page + 1) * PER_PAGE < list(view).size()) {
            view.page++;
            turned(player, view);
        } else if (view.shown.get(slot) instanceof Badge badge) {
            wear(player, view, badge);
        }
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder(false) instanceof View) event.setCancelled(true);
    }

    private void turned(Player player, View view) {
        player.playSound(player.getLocation(), Sound.ITEM_BOOK_PAGE_TURN, 0.6f, 1.2f);
        draw(player, view);
    }

    private void wear(Player player, View view, Badge badge) {
        UUID id = player.getUniqueId();
        if (!view.owner.getUniqueId().equals(id) || !badges.store().options().showByName() || !badges.has(id, badge.id())) {
            return;
        }
        boolean off = badge.equals(badges.worn(id));
        badges.wear(player, off ? null : badge);
        player.playSound(player.getLocation(), Sound.ITEM_ARMOR_EQUIP_GOLD, 0.8f, off ? 0.8f : 1.2f);
        draw(player, view);
    }

    // ---- Drawing ----

    private List<Badge> list(View view) {
        return badges.store().all().stream().filter(b -> view.group == null || b.group() == view.group).toList();
    }

    private void draw(Player viewer, View view) {
        Inventory menu = view.inventory;
        menu.clear();
        view.shown.clear();
        ItemStack filler = item(Material.BLACK_STAINED_GLASS_PANE, Component.empty(), List.of());
        filler.editMeta(meta -> meta.setHideTooltip(true));
        for (int slot = 0; slot < SIZE; slot++) {
            if (slot < FIRST || slot >= FIRST + PER_PAGE) menu.setItem(slot, filler);
        }

        Map<Badge, Instant> owned = badges.badges(view.owner.getUniqueId());
        tab(menu, view, 0, null, Material.NETHER_STAR, "All badges", owned);
        tab(menu, view, 1, Badge.Group.MODES, Material.COMPASS, null, owned);
        tab(menu, view, 2, Badge.Group.CHALLENGES, Material.DIAMOND_SWORD, null, owned);
        tab(menu, view, 3, Badge.Group.SPECIAL, Material.NAME_TAG, null, owned);
        tab(menu, view, 4, Badge.Group.LIMITED, Material.CLOCK, null, owned);

        List<Badge> list = list(view);
        view.page = Math.max(0, Math.min(view.page, (list.size() - 1) / PER_PAGE));
        boolean pictures = badges.seesPictures(viewer);
        Badge worn = badges.worn(view.owner.getUniqueId());
        boolean own = view.owner.getUniqueId().equals(viewer.getUniqueId());
        for (int i = 0; i < PER_PAGE && view.page * PER_PAGE + i < list.size(); i++) {
            Badge badge = list.get(view.page * PER_PAGE + i);
            menu.setItem(FIRST + i, badge(view, badge, owned.get(badge), badge.equals(worn), pictures, own));
            view.shown.put(FIRST + i, badge);
        }

        if (view.page > 0) menu.setItem(BACK, item(Material.ARROW, text("Previous page", NamedTextColor.WHITE), List.of()));
        if ((view.page + 1) * PER_PAGE < list.size()) {
            menu.setItem(NEXT, item(Material.ARROW, text("Next page", NamedTextColor.WHITE), List.of()));
        }

        ItemStack head = item(Material.PLAYER_HEAD, text(view.name, NamedTextColor.WHITE), List.of(
                text(owned.size() + " of " + badges.store().all().size() + " badges", NamedTextColor.GRAY),
                worn == null ? text(own ? "Click a badge you have to wear it by your name" : "Not wearing a badge",
                        NamedTextColor.DARK_GRAY)
                        : text("Wearing ", NamedTextColor.GRAY).append(text(worn.name(), worn.textColor()))));
        head.editMeta(SkullMeta.class, meta -> meta.setOwningPlayer(view.owner));
        menu.setItem(WHO, head);
    }

    private void tab(Inventory menu, View view, int at, Badge.Group group, Material material, String name,
                     Map<Badge, Instant> owned) {
        boolean here = view.group == group;
        long all = badges.store().all().stream().filter(b -> group == null || b.group() == group).count();
        long have = owned.keySet().stream().filter(b -> group == null || b.group() == group).count();
        ItemStack item = item(material, text(name == null ? group.label() : name, here ? NamedTextColor.GOLD : NamedTextColor.WHITE),
                List.of(text(have + " of " + all, NamedTextColor.GRAY)));
        item.editMeta(meta -> meta.setEnchantmentGlintOverride(here));
        menu.setItem(TABS[at], item);
    }

    private ItemStack badge(View view, Badge badge, Instant earned, boolean worn, boolean pictures, boolean own) {
        boolean secret = badge.secret() && earned == null;
        Instant now = Instant.now();
        List<Component> lore = new ArrayList<>();
        lore.add(text(badge.rarity().label(), badge.rarity().color()));
        if (secret) {
            lore.add(Component.empty());
            lore.add(text("A secret. You will know when you have it.", NamedTextColor.GRAY));
        } else {
            if (!badge.description().isEmpty()) {
                lore.add(Component.empty());
                lines(badge.description()).forEach(line -> lore.add(text(line, NamedTextColor.GRAY)));
            }
            // Who hands it out says nothing any more to someone who has it, or once it is over
            boolean how = badge.how() != How.GIVEN || earned == null && !badge.over(now);
            if (how || badge.limited()) lore.add(Component.empty());
            if (how) lines(badges.task(badge)).forEach(line -> lore.add(text(line, NamedTextColor.WHITE)));
            if (earned == null && badge.how().tally() != How.Tally.NONE && badge.amount() > 1 && !badge.over(now)) {
                lore.add(bar(badges.progress(view.owner.getUniqueId(), badge), Math.round(badge.amount()), badge.textColor()));
            }
        }
        String timing = badge.timing(now);
        if (!timing.isEmpty()) lore.add(text(timing, badge.over(now) ? NamedTextColor.RED : NamedTextColor.YELLOW));

        lore.add(Component.empty());
        double share = 100 * badges.share(badge);
        lore.add(text(badges.count(badge) == 0 ? "Nobody has it yet" : (share < 1 ? "Less than 1" : Math.round(share))
                + "% of players have it", NamedTextColor.DARK_GRAY));
        if (earned != null) {
            lore.add(text(badges.given(view.owner.getUniqueId(), badge) ? "Earned"
                    : "Earned " + DAY.format(earned.atZone(ZoneId.systemDefault())), NamedTextColor.GREEN));
            if (own && badges.store().options().showByName()) {
                lore.add(text(worn ? "Shown by your name. Click to take it off" : "Click to show it by your name",
                        NamedTextColor.GOLD));
            }
        }

        Component name = secret ? text("???", NamedTextColor.DARK_GRAY)
                : text(badge.name(), earned == null ? NamedTextColor.GRAY : badge.textColor());
        BadgeIcons.Icon icon = badges.icons().get(secret ? "question" : badge.icon());
        ItemStack item;
        if (pictures && (badge.item() == null || secret)) {
            item = item(Material.PAPER, name, lore);
            item.editMeta(meta -> meta.setItemModel(BadgeIcons.model(icon, earned == null ? null : badge.rarity())));
        } else if (earned == null) {
            item = item(Material.GRAY_DYE, name, lore);
        } else {
            item = item(badge.item() != null ? badge.item() : icon.item(), name, lore);
        }
        if (worn) item.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return item;
    }

    private static Component bar(long done, long all, TextColor color) {
        int full = (int) Math.min(20, 20 * done / Math.max(1, all));
        return text("|".repeat(full), color).append(text("|".repeat(20 - full), NamedTextColor.DARK_GRAY))
                .append(text(String.format(Locale.US, " %,d of %,d", done, all), NamedTextColor.GRAY));
    }

    private static ItemStack item(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(name);
        meta.lore(lore);
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        item.setItemMeta(meta);
        return item;
    }

    private static Component text(String text, TextColor color) {
        return Component.text(text, color).decoration(TextDecoration.ITALIC, false);
    }

    /** Breaks a sentence into lines that fit a tooltip. */
    static List<String> lines(String text) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + word.length() >= 38) {
                lines.add(line.toString());
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        lines.add(line.toString());
        return lines;
    }
}
