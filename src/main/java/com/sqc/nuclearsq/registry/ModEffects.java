package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.NuclearSQ;

import com.sqc.nuclearsq.compat.reg.Registries;
import net.minecraft.potion.Potion;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredHolder;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

public final class ModEffects {
    private ModEffects() {}

    private static final DeferredRegister<Potion> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, NuclearSQ.MODID);

    public static final DeferredHolder<Potion, Potion> RADIATION_PROTECTION =
            EFFECTS.register("radiation_protection", () -> new Effect("radiation_protection", 0x43E88D));
    public static final DeferredHolder<Potion, Potion> IODINE =
            EFFECTS.register("iodine", () -> new Effect("iodine", 0xE8642C));

    /** beneficial effect with the original's icon (textures/mob_effect/<id>.png) and lang key effect.nuclearsq.<id> */
    public static final class Effect extends Potion {
        private final net.minecraft.util.ResourceLocation icon;
        Effect(String id, int color) {
            super(false, color);
            setBeneficial();
            setPotionName("effect." + NuclearSQ.MODID + "." + id);
            icon = new net.minecraft.util.ResourceLocation(NuclearSQ.MODID, "textures/mob_effect/" + id + ".png");
        }
        @Override public boolean hasStatusIcon() { return false; }
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void renderInventoryEffect(net.minecraft.potion.PotionEffect e, net.minecraft.client.gui.Gui gui, int x, int y, float z) { draw(gui, x + 6, y + 7, 1f); }
        @Override
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        public void renderHUDEffect(net.minecraft.potion.PotionEffect e, net.minecraft.client.gui.Gui gui, int x, int y, float z, float alpha) { draw(gui, x + 3, y + 3, alpha); }
        @net.minecraftforge.fml.relauncher.SideOnly(net.minecraftforge.fml.relauncher.Side.CLIENT)
        private void draw(net.minecraft.client.gui.Gui gui, int x, int y, float alpha) {
            net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(icon);
            net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, alpha);
            net.minecraft.client.gui.Gui.drawModalRectWithCustomSizedTexture(x, y, 0, 0, 18, 18, 18, 18);
        }
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
