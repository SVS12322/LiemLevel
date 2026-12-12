package vn.liem.liemlevel.config;

import java.util.List;

/**
 * Mot chi so mua duoc bang diem thuoc tinh.
 *
 * @param id               ID stat trong EcoSkills (ten file .yml)
 * @param cost             so diem cho moi lan mua
 * @param max              gioi han bonus (<= 0 = vo han)
 * @param amountPerPurchase so chi so cong moi lan mua
 * @param icon             material hoac "player_head texture:<base64>"
 * @param displayName      ten hien thi (da co mau)
 * @param lore             lore rieng (rong = dung lore chung trong config)
 */
public record StatDefinition(
        String id,
        int cost,
        int max,
        int amountPerPurchase,
        String icon,
        String displayName,
        List<String> lore
) {
    public int clampAmount(int currentBonus, int requested) {
        int next = currentBonus + requested;
        if (max > 0 && next > max) {
            return Math.max(0, max - currentBonus);
        }
        return requested;
    }

    public boolean isMaxed(int currentBonus) {
        return max > 0 && currentBonus >= max;
    }
}
