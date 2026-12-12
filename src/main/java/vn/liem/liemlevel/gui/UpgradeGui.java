package vn.liem.liemlevel.gui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.config.StatDefinition;
import vn.liem.liemlevel.data.PlayerData;
import vn.liem.liemlevel.level.LevelManager;
import vn.liem.liemlevel.util.ItemBuilder;
import vn.liem.liemlevel.util.Text;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Menu /ll - hien cap, diem, va tung chi so EcoSkills de nang.
 *
 * <p>Dung MOT listener duy nhat (dang ky 1 lan luc enable), giu map
 * player -> holder dang mo. Khong dang ky/huy listener moi lan mo GUI,
 * nen khong ro ri listener.</p>
 */
public final class UpgradeGui implements InventoryHolder {

    private final LiemLevelPlugin plugin;
    private final Player player;
    private final Inventory inventory;
    private final Map<Integer, String> slotToStat = new HashMap<>();

    private UpgradeGui(LiemLevelPlugin plugin, Player player) {
        this.plugin = plugin;
        this.player = player;
        this.inventory = Bukkit.createInventory(this, plugin.config().guiRows() * 9,
                Text.color(title(player)));
        build();
    }

    /** Mo GUI cho player. */
    public static void open(LiemLevelPlugin plugin, Player player) {
        UpgradeGui gui = new UpgradeGui(plugin, player);
        plugin.guiManager().register(gui);
        player.openInventory(gui.inventory);
    }

    private String title(Player player) {
        PlayerData data = plugin.levelManager().data(player);
        int level = data == null ? 0 : data.level();
        return plugin.config().guiTitle().replace("%level%", String.valueOf(level));
    }

    public Player player() {
        return player;
    }

    public String statAt(int slot) {
        return slotToStat.get(slot);
    }

    public void refresh() {
        build();
    }

    private void build() {
        inventory.clear();
        slotToStat.clear();

        PlayerData data = plugin.levelManager().data(player);

        List<Integer> slots = new ArrayList<>(plugin.config().statSlots());
        int index = 0;
        for (StatDefinition def : plugin.config().stats().values()) {
            int slot = index < slots.size() ? slots.get(index) : autoSlot(index);
            if (!isValidSlot(slot)) {
                slot = autoSlot(index);
            }
            if (!isValidSlot(slot)) {
                index++;
                continue;
            }
            inventory.setItem(slot, buildStatIcon(def, data));
            slotToStat.put(slot, def.id());
            index++;
        }

        int infoSlot = plugin.config().infoSlot();
        if (isValidSlot(infoSlot)) {
            inventory.setItem(infoSlot, buildInfoIcon(data));
        }

        int closeSlot = plugin.config().closeSlot();
        if (isValidSlot(closeSlot)) {
            inventory.setItem(closeSlot, ItemBuilder.build(
                    plugin.config().closeIcon(),
                    Text.color("&c&l✖ Đóng"),
                    Text.color(List.of("&7Bấm để đóng menu."))));
        }
    }

    private int autoSlot(int index) {
        int[] preferred = {
                10, 11, 12, 13, 14, 15, 16,
                19, 20, 21, 22, 23, 24, 25,
                28, 29, 30, 31, 32, 33, 34,
                37, 38, 39, 40, 41, 42, 43
        };
        return index < preferred.length ? preferred[index] : -1;
    }

    private boolean isValidSlot(int slot) {
        return slot >= 0 && slot < inventory.getSize();
    }

    private ItemStack buildStatIcon(StatDefinition def, PlayerData data) {
        int bonus = data == null ? 0 : data.bonus(def.id());
        int points = data == null ? 0 : data.points();

        String name = Text.color(def.displayName());
        List<String> loreRaw = def.lore().isEmpty() ? plugin.config().statLore() : def.lore();
        int bulk = plugin.config().pointsPerBulk();

        List<String> lore = new ArrayList<>();
        for (String line : loreRaw) {
            lore.add(Text.color(line
                    .replace("%name%", def.displayName())
                    .replace("%cost%", String.valueOf(def.cost()))
                    .replace("%bonus%", String.valueOf(bonus))
                    .replace("%max%", def.max() > 0 ? String.valueOf(def.max()) : "∞")
                    .replace("%points%", String.valueOf(points))
                    .replace("%amount%", String.valueOf(def.amountPerPurchase()))
                    .replace("%amount_bulk%", String.valueOf(def.amountPerPurchase() * bulk))
                    .replace("%bulk%", String.valueOf(bulk))));
        }
        if (def.isMaxed(bonus)) {
            lore.add(Text.color("&c&lĐÃ ĐẠT GIỚI HẠN"));
        }
        return ItemBuilder.build(def.icon(), name, lore);
    }

    private ItemStack buildInfoIcon(PlayerData data) {
        int level = data == null ? 0 : data.level();
        double xp = data == null ? 0 : data.xp();
        int points = data == null ? 0 : data.points();
        double required = plugin.expFormula().requiredFor(level);
        int maxLevel = plugin.config().maxLevel();

        List<String> lore = new ArrayList<>();
        for (String line : plugin.config().infoLore()) {
            lore.add(Text.color(line
                    .replace("%level%", String.valueOf(level))
                    .replace("%xp%", format(xp))
                    .replace("%xp_required%", format(required))
                    .replace("%points%", String.valueOf(points))
                    .replace("%max_level%", maxLevel > 0 ? String.valueOf(maxLevel) : "∞")
                    .replace("%points_per_level%", String.valueOf(plugin.config().pointsPerLevel()))));
        }
        return ItemBuilder.build(plugin.config().infoIcon(),
                Text.color("&#0EFFFF&l✦ &fLiemLevel &8| &eCấp " + level), lore);
    }

    private static String format(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }

    // ======================================================================
    //  Manager + listener dung chung (1 lan dang ky)
    // ======================================================================

    /** Giu cac GUI dang mo va xu ly su kien cho tat ca. */
    public static final class Manager implements Listener {

        private final LiemLevelPlugin plugin;
        private final Map<UUID, UpgradeGui> open = new ConcurrentHashMap<>();

        public Manager(LiemLevelPlugin plugin) {
            this.plugin = plugin;
        }

        void register(UpgradeGui gui) {
            open.put(gui.player.getUniqueId(), gui);
        }

        private UpgradeGui get(InventoryHolder holder) {
            return holder instanceof UpgradeGui gui ? gui : null;
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onClick(InventoryClickEvent event) {
            UpgradeGui gui = get(event.getInventory().getHolder());
            if (gui == null) {
                return;
            }
            event.setCancelled(true);
            if (!(event.getWhoClicked() instanceof Player clicker) || !clicker.equals(gui.player)) {
                return;
            }
            int slot = event.getRawSlot();
            if (slot < 0 || slot >= gui.inventory.getSize()) {
                return;
            }
            if (slot == plugin.config().closeSlot()) {
                gui.player.closeInventory();
                return;
            }
            String statId = gui.statAt(slot);
            if (statId == null) {
                return;
            }
            StatDefinition def = plugin.config().stat(statId);
            if (def == null) {
                return;
            }

            int multiplier = event.isRightClick() ? plugin.config().pointsPerBulk() : 1;
            LevelManager.PurchaseResult result = plugin.levelManager().purchase(gui.player, def, multiplier);
            feedback(gui.player, def, result);
            gui.refresh();
        }

        @EventHandler(priority = EventPriority.HIGH)
        public void onDrag(InventoryDragEvent event) {
            if (get(event.getInventory().getHolder()) != null) {
                event.setCancelled(true);
            }
        }

        @EventHandler
        public void onClose(InventoryCloseEvent event) {
            if (get(event.getInventory().getHolder()) instanceof UpgradeGui gui) {
                open.remove(gui.player.getUniqueId());
            }
        }

        private void feedback(Player player, StatDefinition def, LevelManager.PurchaseResult result) {
            String prefix = plugin.config().prefix();
            switch (result.result()) {
                case SUCCESS -> {
                    player.sendMessage(Text.color(plugin.config().message("upgrade-success")
                            .replace("%prefix%", prefix)
                            .replace("%stat%", def.displayName())
                            .replace("%amount%", String.valueOf(result.value()))
                            .replace("%cost%", String.valueOf(result.cost()))));
                    player.playSound(player.getLocation(), org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.6f, 1.4f);
                }
                case NOT_ENOUGH_POINTS -> {
                    PlayerData d = plugin.levelManager().data(player);
                    player.sendMessage(Text.color(plugin.config().message("not-enough-points")
                            .replace("%prefix%", prefix)
                            .replace("%cost%", String.valueOf(result.cost()))
                            .replace("%points%", String.valueOf(d == null ? 0 : d.points()))));
                    player.playSound(player.getLocation(), org.bukkit.Sound.BLOCK_NOTE_BLOCK_BASS, 0.6f, 0.8f);
                }
                case MAXED -> player.sendMessage(Text.color(plugin.config().message("stat-maxed")
                        .replace("%prefix%", prefix)
                        .replace("%stat%", def.displayName())
                        .replace("%max%", String.valueOf(def.max()))));
                case UNKNOWN_STAT -> player.sendMessage(Text.color(plugin.config().message("stat-unknown")
                        .replace("%prefix%", prefix)
                        .replace("%stat%", def.id())));
                case NO_HOOK -> player.sendMessage(Text.color(plugin.config().message("ecohook-missing")
                        .replace("%prefix%", prefix)));
                case LOADING -> player.sendMessage(Text.color("&eĐang tải dữ liệu, thử lại sau 1 giây..."));
                default -> {
                }
            }
        }
    }
}
