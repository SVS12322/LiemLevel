package vn.liem.liemlevel.listener;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerExpChangeEvent;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;

/**
 * Bat XP vanilla nhan duoc -> dua vao he thong LiemLevel.
 *
 * <p>{@link PlayerExpChangeEvent} khong the cancel. Ta dat amount = 0 de XP goc
 * khong tich luy, roi tu cong XP vao he thong LiemLevel. Thanh XP hien thi
 * duoc plugin ve lai moi 2 tick tu du lieu cua no, nen khong bao gio lech.</p>
 *
 * <p>XP bi tru (amount &lt; 0: mending, anvil, enchant...) KHONG bi chan o day —
 * de Mending va cac co che hop le van hoat dong. Viec chan tieu XP lam lech cap
 * duoc xu ly rieng o {@link LevelGuardListener} va {@link XpGuardListener};
 * task render se dua thanh XP ve dung du lieu ngay sau do.</p>
 */
public final class ExpListener implements Listener {

    private final LiemLevelPlugin plugin;

    public ExpListener(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onExpChange(PlayerExpChangeEvent event) {
        if (!plugin.config().xpFromVanilla()) {
            return;
        }
        int amount = event.getAmount();
        if (amount <= 0) {
            return; // XP bi tru -> de nguyen cho vanilla/mending
        }

        Player player = event.getPlayer();
        PlayerData data = plugin.levelManager().data(player);

        if (data == null) {
            // du lieu chua nap xong (vua join) -> cho vanilla cong tam,
            // task render se dong bo lai thanh XP theo du lieu that
            return;
        }

        // Chan XP goc tich luy, tu cong vao he thong LiemLevel
        event.setAmount(0);
        plugin.levelManager().addExp(player, amount);
    }
}
