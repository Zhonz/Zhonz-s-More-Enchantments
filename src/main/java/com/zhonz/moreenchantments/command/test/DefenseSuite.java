package com.zhonz.moreenchantments.command.test;

import com.zhonz.moreenchantments.event.DefenseRules;

/** 同时供离线检查和 /zhonztest all 使用。 */
public final class DefenseSuite {
    private DefenseSuite() {}

    public static TestKit.Suite suite() {
        TestKit.Suite s = new TestKit.Suite("defense", "受击倍率边界");
        s.add("cornered_boundary", "困兽之斗严格低于四分之一", "25% 不生效", c -> {
            c.that(!DefenseRules.cornered(5, 20), "恰好四分之一");
            c.that(DefenseRules.cornered(4.99F, 20), "略低于四分之一");
        });
        s.add("hunt_window", "不停狩连续战斗窗口", "首击计时，脱战每五秒减一层", c -> {
            c.eq("再次攻击", DefenseRules.huntStacks(99, 0), 1);
            c.eq("满五秒", DefenseRules.huntStacks(100, 3), 2);
            c.eq("跨过多个窗口", DefenseRules.huntStacks(299, 4), 2);
            c.eq("下限", DefenseRules.huntStacks(500, 4), 0);
            c.eq("无上限", DefenseRules.huntStacks(1, 100), 101);
        });
        s.add("sea_refresh", "我的海疆刷新只延长失效时间", "从首次命中计时，刷新后能达到 60%", c -> {
            c.that(!DefenseRules.seaExpired(10, 710, 610), "刷新后超过 400 刻仍生效");
            c.that(DefenseRules.seaExpired(10, 710, 710), "恰好到期");
            c.that(!DefenseRules.seaExpired(10, 0, 410), "旧存档末刻");
            c.that(DefenseRules.seaExpired(10, 0, 411), "旧存档过期");
        });
        s.add("sea_ramp", "我的海疆易伤曲线", "10 秒后递增，30 秒封顶", c -> {
            c.eq("首击", DefenseRules.seaFactor(0), 1.30, 1e-6);
            c.eq("10 秒", DefenseRules.seaFactor(200), 1.30, 1e-6);
            c.eq("20 秒", DefenseRules.seaFactor(400), 1.45, 1e-6);
            c.eq("30 秒", DefenseRules.seaFactor(600), 1.60, 1e-6);
            c.eq("封顶", DefenseRules.seaFactor(1200), 1.60, 1e-6);
        });
        s.add("harvest", "收割按实际剩余血量判定", "包含阈值，排除零伤害", c -> {
            for (int level = 1; level <= 3; level++) {
                float damage = 20 - 2 * level;
                c.that(DefenseRules.harvest(20, 20, damage, level), "恰好达到阈值 " + level);
                c.that(!DefenseRules.harvest(20, 20, damage - 0.01F, level), "护甲减伤后高于阈值 " + level);
            }
            c.that(!DefenseRules.harvest(1, 20, 0, 1), "零伤害");
            c.that(!DefenseRules.harvest(1, 20, 2, 1), "保留原有致命伤害");
        });
        return s;
    }
}
