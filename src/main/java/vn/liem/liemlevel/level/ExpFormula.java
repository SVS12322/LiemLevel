package vn.liem.liemlevel.level;

import vn.liem.liemlevel.config.PluginConfig;

/**
 * Tinh XP can de len cap theo cong thuc trong config.
 * Moi level co 1 nguong rieng, tinh tu cap hien tai -> cap ke tiep.
 *
 * <p>Tach tham so ra khoi PluginConfig de co the test/doc lap.</p>
 */
public final class ExpFormula {

    private final PluginConfig.Formula formula;
    private final double base;
    private final double factor;
    private final double exponent;
    private final int maxLevel;

    public ExpFormula(PluginConfig config) {
        this(config.formula(), config.base(), config.factor(), config.exponent(), config.maxLevel());
    }

    public ExpFormula(PluginConfig.Formula formula, double base, double factor, double exponent, int maxLevel) {
        this.formula = formula;
        this.base = base;
        this.factor = factor;
        this.exponent = exponent;
        this.maxLevel = maxLevel;
    }

    /**
     * XP can co de tu {@code level} len {@code level + 1}.
     */
    public double requiredFor(int level) {
        int lvl = Math.max(0, level);
        return switch (formula) {
            case LINEAR -> base + factor * lvl;
            case EXPONENTIAL -> base * Math.pow(factor, lvl);
            case QUADRATIC -> base + factor * Math.pow(lvl, exponent);
        };
    }

    /** Tong XP tich luy tu level 0 den level hien tai. */
    public double cumulativeTo(int level) {
        double sum = 0;
        for (int i = 0; i < level; i++) {
            sum += requiredFor(i);
        }
        return sum;
    }

    /** Da dat cap toi da chua (maxLevel <= 0 => khong gioi han). */
    public boolean atMaxLevel(int level) {
        return maxLevel > 0 && level >= maxLevel;
    }
}
