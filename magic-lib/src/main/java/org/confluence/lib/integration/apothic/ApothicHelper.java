package org.confluence.lib.integration.apothic;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import org.confluence.lib.ConfluenceMagicLib;
import org.confluence.lib.util.LibUtils;

import java.util.Map;

public class ApothicHelper {
    public static final String ATTRIBUTES_ID = "apothic_attributes";
    public static final boolean LOADED = LibUtils.isModLoaded(ATTRIBUTES_ID);
    public static final Identifier CRIT_CHANCE = Identifier.fromNamespaceAndPath(ATTRIBUTES_ID, "crit_chance");
    public static final Identifier ARROW_VELOCITY = Identifier.fromNamespaceAndPath(ATTRIBUTES_ID, "arrow_velocity");
    public static final Identifier ARROW_DAMAGE = Identifier.fromNamespaceAndPath(ATTRIBUTES_ID, "arrow_damage");
    public static final Identifier DODGE_CHANCE = Identifier.fromNamespaceAndPath(ATTRIBUTES_ID, "dodge_chance");
    public static final Identifier ARMOR_PIERCE = Identifier.fromNamespaceAndPath(ATTRIBUTES_ID, "armor_pierce");

    public static void preset(Map<Holder<Attribute>, Holder<Attribute>> map) {
        if (LOADED) {
            map.put(ConfluenceMagicLib.CRITICAL_CHANCE, BuiltInRegistries.ATTRIBUTE.getHolder(ApothicHelper.CRIT_CHANCE).orElse(null));
            map.put(ConfluenceMagicLib.RANGED_VELOCITY, BuiltInRegistries.ATTRIBUTE.getHolder(ApothicHelper.ARROW_VELOCITY).orElse(null));
            map.put(ConfluenceMagicLib.RANGED_DAMAGE, BuiltInRegistries.ATTRIBUTE.getHolder(ApothicHelper.ARROW_DAMAGE).orElse(null));
            map.put(ConfluenceMagicLib.DODGE_CHANCE, BuiltInRegistries.ATTRIBUTE.getHolder(ApothicHelper.DODGE_CHANCE).orElse(null));
            map.put(ConfluenceMagicLib.ARMOR_PENETRATION, BuiltInRegistries.ATTRIBUTE.getHolder(ApothicHelper.ARMOR_PIERCE).orElse(null));
        }
    }
}
