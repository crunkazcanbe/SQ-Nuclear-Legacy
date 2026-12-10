package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.block.BlockEntityType;
import net.minecraft.block.Block;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.List;

/** pushes every DeferredRegister entry into the matching 1.12 Forge registry event */
@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class RegistryBridge {
    private RegistryBridge() {}
    private static final List<Item> ITEMS = new ArrayList<>();

    private static List<DeferredHolder<?, ?>> entries(Registries.Key<?> key) {
        List<DeferredHolder<?, ?>> out = new ArrayList<>();
        for (DeferredRegister<?> r : DeferredRegister.ALL) if (r.key == key) out.addAll(r.getEntries());
        return out;
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> e) {
        for (DeferredHolder<?, ?> h : entries(Registries.BLOCK)) {
            Block b = (Block) h.get();
            b.setRegistryName(h.getId());
            b.setTranslationKey(h.getId().getNamespace() + "." + h.getId().getPath());
            e.getRegistry().register(b);
        }
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> e) {
        for (DeferredHolder<?, ?> h : entries(Registries.ITEM)) {
            Item i = (Item) h.get();
            i.setRegistryName(h.getId());
            i.setTranslationKey(h.getId().getNamespace() + "." + h.getId().getPath());
            if (i.getCreativeTab() == null) i.setCreativeTab(NuclearSQ.TAB);
            e.getRegistry().register(i);
            ITEMS.add(i);
        }
        // blocks exist now: tile entity classes can be registered
        for (DeferredHolder<?, ?> h : entries(Registries.BLOCK_ENTITY_TYPE)) {
            BlockEntityType<?> t = (BlockEntityType<?>) h.get();
            try {
                GameRegistry.registerTileEntity(t.teClass(), h.getId());
                com.sqc.nuclearsq.compat.block.TileLoader.TYPES.put(h.getId().toString(), t);
            } catch (RuntimeException ex) {
                NuclearSQ.LOG.error("tile entity {} could not be registered", h.getId(), ex);
            }
        }
    }

    @SubscribeEvent
    public static void sounds(RegistryEvent.Register<SoundEvent> e) {
        for (DeferredHolder<?, ?> h : entries(Registries.SOUND_EVENT)) {
            SoundEvent s = (SoundEvent) h.get();
            s.setRegistryName(h.getId());
            e.getRegistry().register(s);
        }
    }

    @SubscribeEvent
    public static void effects(RegistryEvent.Register<Potion> e) {
        for (DeferredHolder<?, ?> h : entries(Registries.MOB_EFFECT)) {
            Potion p = (Potion) h.get();
            p.setRegistryName(h.getId());
            e.getRegistry().register(p);
        }
    }

    @SideOnly(Side.CLIENT)
    @SubscribeEvent
    public static void models(ModelRegistryEvent e) {
        for (Item i : ITEMS) ModelLoader.setCustomModelResourceLocation(i, 0, new ModelResourceLocation(i.getRegistryName(), "inventory"));
    }

    /** build every holder of a non-Forge registry now, in code order (menu network ids follow construction order: same on both sides) */
    public static void resolveAll(Registries.Key<?> key) { for (DeferredHolder<?, ?> h : entries(key)) h.get(); }

    public static ResourceLocation id(String path) { return new ResourceLocation(NuclearSQ.MODID, path); }
}
