package com.zhonz.moreenchantments.command.test;

import com.zhonz.moreenchantments.ZhonzMoreEnchantments;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ZhonzMoreEnchantments.MODID)
@PrefixGameTestTemplate(false)
public final class MainRegression {
    @GameTest(templateNamespace = "minecraft", template = "village/plains/houses/plains_small_house_1")
    public static void mainRegression(GameTestHelper helper) {
        var level = helper.getLevel();
        com.zhonz.moreenchantments.event.EnchantmentScenarios.verify(helper);
        var suites = new java.util.ArrayList<TestKit.Suite>();
        suites.addAll(RuleSuites.all(level));
        suites.addAll(AuditRegressionSuites.all(level));
        var summary = new TestKit.Runner(System.out::println, true).run(suites, "");
        System.out.println("MAIN_REGRESSION " + summary.line());
        helper.assertTrue(summary.green() && summary.pass > 0, summary.line());
        helper.succeed();
    }
}
