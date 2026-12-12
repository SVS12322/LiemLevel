package vn.liem.liemlevel.hook;

import com.willfp.ecoskills.api.EcoSkillsAPI;
import com.willfp.ecoskills.api.modifiers.ModifierOperation;
import com.willfp.ecoskills.api.modifiers.StatModifier;
import com.willfp.ecoskills.stats.Stat;
import com.willfp.ecoskills.stats.Stats;
import com.willfp.libreforge.HolderProviderKt;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import vn.liem.liemlevel.LiemLevelPlugin;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.UUID;

/**
 * Cau noi duy nhat toi EcoSkills.
 *
 * <p>Chi so LiemLevel cong vao duoi dang {@link StatModifier} (bonus rieng,
 * giong cach EcoPets cong khi trang bi pet) - KHONG dung setBaseStatLevel,
 * nen khong ghi de chi so goc cua nguoi choi.</p>
 *
 * <p>Moi (player, stat) chi co dung 1 UUID modifier co dinh, sinh tu
 * uuid nguoi choi + ten stat. Nho vay add lai nhieu lan khong bi cong don,
 * va remove la chinh xac tuyet doi.</p>
 */
public final class EcoSkillsHook {

    private static final String NAMESPACE = "liemlevel:";

    private final LiemLevelPlugin plugin;
    private boolean available;

    public EcoSkillsHook(LiemLevelPlugin plugin) {
        this.plugin = plugin;
    }

    /** Kiem tra EcoSkills co mat khong (khong throw neu thieu). */
    public boolean init() {
        if (Bukkit.getPluginManager().getPlugin("EcoSkills") == null) {
            available = false;
            return false;
        }
        try {
            // cham vao 1 class cua EcoSkills de chac chan no da load xong
            Class.forName("com.willfp.ecoskills.stats.Stats");
            available = true;
        } catch (Throwable t) {
            available = false;
            plugin.getLogger().warning("EcoSkills co mat nhung khong load duoc API: " + t.getMessage());
        }
        return available;
    }

    public boolean available() {
        return available;
    }

    /** UUID co dinh cho 1 cap (player, statId). */
    public UUID modifierId(UUID playerId, String statId) {
        String key = NAMESPACE + playerId + ":" + statId.toLowerCase();
        return UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8));
    }

    /** Tim Stat theo id. Tra ve null neu EcoSkills khong co stat do. */
    public Stat stat(String id) {
        if (!available) {
            return null;
        }
        try {
            Object found = Stats.INSTANCE.getByID(id.toLowerCase());
            return found instanceof Stat stat ? stat : null;
        } catch (Throwable t) {
            return null;
        }
    }

    public boolean hasStat(String id) {
        return stat(id) != null;
    }

    /** Ten hien thi cua stat trong EcoSkills (da co mau). */
    public String displayName(String id) {
        Stat stat = stat(id);
        if (stat == null) {
            return id;
        }
        try {
            return stat.getName();
        } catch (Throwable t) {
            return id;
        }
    }

    /**
     * Ap (hoac cap nhat) bonus modifier cho 1 chi so.
     *
     * @param amount tong bonus muon co; <= 0 se go bo modifier
     */
    public void apply(Player player, String statId, double amount) {
        if (!available) {
            return;
        }
        Stat stat = stat(statId);
        if (stat == null) {
            return;
        }
        UUID id = modifierId(player.getUniqueId(), statId);
        try {
            // go ban cu truoc (neu co) de tranh trung UUID
            EcoSkillsAPI.removeStatModifier(player, id);
            if (amount > 0) {
                StatModifier modifier = new StatModifier(id, stat, amount, ModifierOperation.ADD);
                EcoSkillsAPI.addStatModifier(player, modifier);
            }
            refreshEffects(player);
        } catch (Throwable t) {
            plugin.getLogger().warning("Loi ap bonus " + statId + " cho " + player.getName() + ": " + t.getMessage());
        }
    }

    /** Go bonus cua 1 chi so. */
    public void remove(Player player, String statId) {
        if (!available) {
            return;
        }
        try {
            EcoSkillsAPI.removeStatModifier(player, modifierId(player.getUniqueId(), statId));
        } catch (Throwable ignored) {
            // khong co modifier -> khong lam gi
        }
    }

    /** Go toan bo modifier do LiemLevel tao ra cho player. */
    public void removeAll(Player player, Collection<String> knownStats) {
        if (!available) {
            return;
        }
        try {
            for (String statId : knownStats) {
                EcoSkillsAPI.removeStatModifier(player, modifierId(player.getUniqueId(), statId));
            }
            refreshEffects(player);
        } catch (Throwable t) {
            plugin.getLogger().warning("Loi go bonus cho " + player.getName() + ": " + t.getMessage());
        }
    }

    /** Doc lai gia tri bonus ma LiemLevel dang giu tren player (0 neu khong co). */
    public double currentBonus(Player player, String statId) {
        if (!available) {
            return 0;
        }
        try {
            StatModifier modifier = EcoSkillsAPI.getStatModifier(player, modifierId(player.getUniqueId(), statId));
            return modifier == null ? 0 : modifier.getModifier();
        } catch (Throwable t) {
            return 0;
        }
    }

    /**
     * Bao libreforge tinh lai effect/holder cua player. Can goi sau moi lan
     * them/bot modifier de chi so (mau, sat thuong...) cap nhat ngay.
     */
    public void refreshEffects(Player player) {
        if (!available) {
            return;
        }
        try {
            HolderProviderKt.refreshHolders(player);
            HolderProviderKt.updateEffects(player);
        } catch (Throwable t) {
            plugin.getLogger().fine("Khong refresh duoc holder: " + t.getMessage());
        }
    }
}
