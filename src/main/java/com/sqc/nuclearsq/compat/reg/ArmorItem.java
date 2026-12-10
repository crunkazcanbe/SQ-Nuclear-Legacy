package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.compat.block.TooltipContext;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 1.21 ArmorItem on 1.12 ItemArmor, with the same 1.21-name bridges as SqItem */
public class ArmorItem extends ItemArmor {
    public enum Type {
        HELMET(EntityEquipmentSlot.HEAD, 11), CHESTPLATE(EntityEquipmentSlot.CHEST, 16), LEGGINGS(EntityEquipmentSlot.LEGS, 15),
        BOOTS(EntityEquipmentSlot.FEET, 13), BODY(EntityEquipmentSlot.CHEST, 16);
        private final EntityEquipmentSlot slot; private final int unit;
        Type(EntityEquipmentSlot s, int unit) { this.slot = s; this.unit = unit; }
        public EntityEquipmentSlot getSlot() { return slot; }
        public int getDurability(int mul) { return unit * mul; }
        public String getName() { return name().toLowerCase(java.util.Locale.ROOT); }
    }
    private final Type type;
    private final SqArmorMaterial material;

    public ArmorItem(Supplier<? extends SqArmorMaterial> material, Type type, ItemProps p) {
        super(material.get().forge(), 0, type.getSlot());
        this.type = type; this.material = material.get();
        setMaxStackSize(p.stacksTo);
        setMaxDamage(p.durability);
        setCreativeTab(com.sqc.nuclearsq.NuclearSQ.TAB);
    }
    public Type getType() { return type; }
    public EntityEquipmentSlot getEquipmentSlot() { return type.getSlot(); }
    public SqArmorMaterial getMaterialHolder() { return material; }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EntityEquipmentSlot slot, String layerType) {
        if (material.layers().isEmpty()) return null;
        return material.layers().get(0).texture(slot == EntityEquipmentSlot.LEGS).toString();
    }

    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<ITextComponent> tip, ITooltipFlag flag) {}
    @Override
    public void addInformation(ItemStack stack, World world, List<String> tooltip, ITooltipFlag flag) {
        List<ITextComponent> c = new ArrayList<>();
        appendHoverText(stack, new TooltipContext(world), c, flag);
        for (ITextComponent t : c) tooltip.add(t.getFormattedText());
    }
    public ActionResult<ItemStack> use(World world, EntityPlayer player, EnumHand hand) { return super.onItemRightClick(world, player, hand); }
    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) { return use(world, player, hand); }
    public boolean isBarVisible(ItemStack stack) { return super.showDurabilityBar(stack); }
    @Override public boolean showDurabilityBar(ItemStack stack) { return isBarVisible(stack); }
    public int getBarWidth(ItemStack stack) { return Math.round(13.0F - (float) super.getDurabilityForDisplay(stack) * 13.0F); }
    @Override public double getDurabilityForDisplay(ItemStack stack) { return 1.0 - getBarWidth(stack) / 13.0; }
    public int getBarColor(ItemStack stack) { return super.getRGBDurabilityForDisplay(stack); }
    @Override public int getRGBDurabilityForDisplay(ItemStack stack) { return getBarColor(stack); }
}
