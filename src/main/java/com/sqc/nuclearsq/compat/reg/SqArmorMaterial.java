package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.util.EnumHelper;

import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** 1.21 SqArmorMaterial (record-style constructor) building a 1.12 ItemArmor.ArmorMaterial via EnumHelper; texture = first layer id */
public final class SqArmorMaterial implements Named {
    public static final class Layer {
        final ResourceLocation id;
        public Layer(ResourceLocation id) { this.id = id; }
        public ResourceLocation texture(boolean inner) { return new ResourceLocation(id.getNamespace(), "textures/models/armor/" + id.getPath() + (inner ? "_layer_2" : "_layer_1") + ".png"); }
    }
    private final Map<ArmorItem.Type, Integer> defense; private final int enchant; private final SoundEvent sound;
    private final List<Layer> layers; private final float toughness;
    private ResourceLocation id;
    private ItemArmor.ArmorMaterial forge;

    public SqArmorMaterial(Map<ArmorItem.Type, Integer> defense, int enchant, SoundEvent sound, Supplier<?> repair, List<Layer> layers, float toughness, float knockback) {
        this.defense = defense; this.enchant = enchant; this.sound = sound; this.layers = layers; this.toughness = toughness;
    }
    @Override public void setId(ResourceLocation id) { this.id = id; }
    public List<Layer> layers() { return layers; }
    public int defense(ArmorItem.Type t) { return defense.getOrDefault(t, 0); }

    /** the 1.12 enum constant (durability factor 1: ArmorItem sets max damage from ItemProps) */
    public ItemArmor.ArmorMaterial forge() {
        if (forge == null) {
            String name = NuclearSQ.MODID + "_" + (id != null ? id.getPath() : Integer.toHexString(System.identityHashCode(this)));
            String tex = layers.isEmpty() ? name : layers.get(0).id.toString();
            int[] red = {defense(ArmorItem.Type.BOOTS), defense(ArmorItem.Type.LEGGINGS), defense(ArmorItem.Type.CHESTPLATE), defense(ArmorItem.Type.HELMET)};
            forge = EnumHelper.addArmorMaterial(name, tex, 1, red, enchant, sound, toughness);
        }
        return forge;
    }
    static EntityEquipmentSlot slot(ArmorItem.Type t) { return t.getSlot(); }
}
