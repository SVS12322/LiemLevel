package vn.liem.liemlevel.listener;

import com.willfp.ecoskills.api.event.PlayerSkillLevelUpEvent;
import com.willfp.ecoskills.api.event.PlayerSkillXPGainEvent;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import vn.liem.liemlevel.LiemLevelPlugin;
import vn.liem.liemlevel.data.PlayerData;

/**
 * Cau noi EcoSkills -> LiemLevel.
 *
 * <p>Nhieu server skyblock dung mine custom nen dao
 * quang KHONG sinh XP orb vanilla -> PlayerExpChangeEvent khong bao gio chay.
 * Nguon XP that su la cac skill cua EcoSkills (vd: khoangsan).</p>
 *
 * <p>Listener nay bat moi lan player nhan XP tu EcoSkills va quy doi thanh XP
 * cua LiemLevel theo he so cau hinh. Bat/tat bang
 * {@code leveling.xp-sources.ecoskills}.</p>
 */
public final class EcoSkillsXpBridge implements Listener {

    private final LiemLevelPlugin plugin;

    public EcoSkillsXpBridge(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onSkillXp(PlayerSkillXPGainEvent event) {
        double gained = event.getGainedXP();
        if (gained <= 0) {
            return;
        }
        Player player = event.getPlayer();
        if (player == null) {
            return;
        }
        String skillId = safeSkillId(event);
        if (!plugin.config().isSkillSourceEnabled(skillId)) {
            return;
        }
        double ratio = plugin.config().skillXpRatio(skillId);
        if (ratio <= 0) {
            return;
        }
        plugin.levelManager().addExp(player, gained * ratio);
    }

    /**
     * Ghi nhan level-up cua EcoSkills de khong bi coi la "level lech".
     * (EcoSkills level la he thong rieng, khong lien quan thanh XP vanilla.)
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onSkillLevelUp(PlayerSkillLevelUpEvent event) {
        if (!plugin.config().debugLogExpGain()) {
            return;
        }
        Player player = event.getPlayer();
        PlayerData data = plugin.levelManager().data(player);
        plugin.getLogger().info("EcoSkills level-up: " + player.getName()
                + " skill=" + safeSkillId(event)
                + " ecoLv=" + event.getLevel()
                + " | LiemLevel lv=" + (data == null ? "?" : data.level()));
    }

    private String safeSkillId(PlayerSkillXPGainEvent event) {
        try {
            return event.getSkill().getId();
        } catch (Throwable t) {
            return "";
        }
    }

    private String safeSkillId(PlayerSkillLevelUpEvent event) {
        try {
            return event.getSkill().getId();
        } catch (Throwable t) {
            return "";
        }
    }
}
