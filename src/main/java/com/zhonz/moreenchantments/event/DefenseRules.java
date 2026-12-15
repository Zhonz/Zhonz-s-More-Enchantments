package com.zhonz.moreenchantments.event;

/** 只处理生命、层数和时间边界，不读写实体。 */
public final class DefenseRules {
    private DefenseRules() {}

    public static boolean harvest(float health, float max, float damage, int level) {
        float remaining = health - damage;
        return level > 0 && damage > 0 && remaining > 0 && remaining * 10 <= max * level;
    }

    public static boolean cornered(float health, float maxHealth) {
        return health < maxHealth * 0.25F;
    }

    public static final int HUNT_WINDOW = 100;

    public static int huntStacks(long elapsed, int stacks) {
        if (elapsed < 0) return 0;
        if (elapsed < HUNT_WINDOW) return stacks + 1;
        return (int) Math.max(0, stacks - elapsed / HUNT_WINDOW);
    }

    public static final int SEA_DURATION = 400;

    /** 有刷新时间的标记以该时间为准。旧存档仅有起点，保留原来的 400 刻边界。 */
    public static boolean seaExpired(long start, long until, long now) {
        return until > 0 ? now >= until : now - start > SEA_DURATION;
    }

    public static float seaFactor(long elapsed) {
        if (elapsed < 200) return 1.30F;
        if (elapsed >= 600) return 1.60F;
        return 1.0F + (0.30F + 0.30F * ((elapsed - 200) / 400.0F));
    }
}
