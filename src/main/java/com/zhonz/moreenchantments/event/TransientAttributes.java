package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.CommonConstants;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** 持续生效的装备属性。以当前实例为准，重登后即使装备未变也能恢复瞬时修饰符。 */
public final class TransientAttributes {
    private TransientAttributes() {}

    public static ResourceLocation rl(String path) {
        return ResourceLocation.fromNamespaceAndPath(CommonConstants.MODID, path);
    }

    public static void setTransient(LivingEntity entity, Holder<Attribute> attribute, ResourceLocation id,
                             double amount, AttributeModifier.Operation operation) {
        var instance = entity.getAttribute(attribute);
        if (instance == null) return;
        var current = instance.getModifier(id);
        if (current != null) {
            if (amount != 0 && current.amount() == amount && current.operation() == operation) return;
            instance.removeModifier(id);
        }
        if (amount != 0) instance.addTransientModifier(new AttributeModifier(id, amount, operation));
    }

    public static void addPercentBonus(LivingEntity entity, ResourceLocation id, double percent) {
        setTransient(entity, ZhonzAttributes.BONUS_DAMAGE, id, percent, AttributeModifier.Operation.ADD_VALUE);
    }
}
