package com.sqc.nuclearsq.progression.client;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.HashMap;
import java.util.Map;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.client.Minecraft;
import com.sqc.nuclearsq.client.compat.GuiGraphics;
import net.minecraft.util.ResourceLocation;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;

public final class MachineThumbs {
    private MachineThumbs() {}

    private static final int BIG = 128, SMALL = 64;
    private static final Map<String, String> NODE_IMAGE = Map.of("fuel_rod_head_sqc", "fuel_rod_assembled_sqc");
    private static final Map<ResourceLocation, Boolean> EXISTS = new HashMap<>();
    private static IResourceManager checkedWith;

    public static ResourceLocation location(String itemId, boolean small) {
        return new ResourceLocation(NuclearSQ.MODID,
                "textures/gui/compendium/machines/" + itemId + (small ? "_small" : "") + ".png");
    }

    public static boolean has(String itemId) {
        return exists(location(itemId, false)) && exists(location(itemId, true));
    }

    private static boolean exists(ResourceLocation rl) {
        IResourceManager rm = Minecraft.getMinecraft().getResourceManager();
        if (rm != checkedWith) {
            EXISTS.clear();
            checkedWith = rm;
        }
        return EXISTS.computeIfAbsent(rl, k -> {
            try (net.minecraft.client.resources.IResource r = rm.getResource(k)) { return true; } catch (java.io.IOException e) { return false; }
        });
    }

    public static void drawStack(GuiGraphics g, ItemStack st, int x, int y) {
        if (st.isEmpty()) return;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(st.getItem());
        if (id.getNamespace().equals(NuclearSQ.MODID) && has(id.getPath())) drawImage(g, id.getPath(), x - 1, y - 1, 18, 1f);
        else g.renderItem(st, x, y);
    }

    public static boolean draw(GuiGraphics g, String itemId, int x, int y, int size, float zoom) {
        String img = NODE_IMAGE.getOrDefault(itemId, itemId);
        if (has(img)) return drawImage(g, img, x, y, size, zoom);
        return drawImage(g, itemId, x, y, size, zoom);
    }

    private static boolean drawImage(GuiGraphics g, String itemId, int x, int y, int size, float zoom) {
        if (has(itemId)) {
            double px = size * zoom * com.sqc.nuclearsq.compat.gui.Window.get().getGuiScale();
            boolean small = px <= (BIG + SMALL) / 2.0;
            int n = small ? SMALL : BIG;
            g.blit(location(itemId, small), x, y, size, size, 0, 0, n, n, n, n);
            return true;
        }
        var it = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(new ResourceLocation(NuclearSQ.MODID, itemId));
        if (it == Items.AIR) return false;
        g.renderItem(new ItemStack(it), x + (size - 16) / 2, y + (size - 16) / 2);
        return true;
    }
}
