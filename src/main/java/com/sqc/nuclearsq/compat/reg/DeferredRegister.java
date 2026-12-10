package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.NuclearSQ;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

/** NeoForge DeferredRegister on 1.12: entries are lazy holders; ModRegistries pushes blocks/items/sounds into Forge's registry events */
public class DeferredRegister<T> {
    public static final List<DeferredRegister<?>> ALL = new ArrayList<>();
    public final Registries.Key<?> key;
    public final String namespace;
    protected final List<DeferredHolder<T, ? extends T>> entries = new ArrayList<>();

    protected DeferredRegister(Registries.Key<?> key, String ns) { this.key = key; this.namespace = ns; }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static <T> DeferredRegister<T> create(Registries.Key<?> key, String ns) {
        if (key == Registries.BLOCK) return (DeferredRegister) new Blocks(ns);
        if (key == Registries.ITEM) return (DeferredRegister) new Items(ns);
        return new DeferredRegister<>(key, ns);
    }
    public static Blocks createBlocks(String ns) { return new Blocks(ns); }
    public static Items createItems(String ns) { return new Items(ns); }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public <I extends T> DeferredHolder<T, I> register(String name, Supplier<? extends I> sup) {
        DeferredHolder<T, I> h = (DeferredHolder) holder(new ResourceLocation(namespace, name), sup);
        entries.add(h);
        return h;
    }
    public <I extends T> DeferredHolder<T, I> register(String name, Function<ResourceLocation, ? extends I> f) {
        ResourceLocation id = new ResourceLocation(namespace, name);
        return register(name, () -> f.apply(id));
    }
    protected DeferredHolder<T, ?> holder(ResourceLocation id, Supplier<?> sup) {
        @SuppressWarnings("unchecked") Supplier<? extends T> s = (Supplier<? extends T>) sup;
        return new DeferredHolder<>(id, s);
    }

    /** NeoForge: register(modBus). Here it only records the register for ModRegistries' events */
    public void register(Object modBus) { if (!ALL.contains(this)) ALL.add(this); }

    public Collection<DeferredHolder<T, ? extends T>> getEntries() { return entries; }

    public static final class Blocks extends DeferredRegister<Block> {
        Blocks(String ns) { super(Registries.BLOCK, ns); }
        @Override
        protected DeferredHolder<Block, ?> holder(ResourceLocation id, Supplier<?> sup) {
            @SuppressWarnings("unchecked") Supplier<? extends Block> s = (Supplier<? extends Block>) sup;
            return new DeferredBlock<>(id, s);
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <B extends Block> DeferredBlock<B> register(String name, Supplier<? extends B> sup) {
            return (DeferredBlock) super.register(name, sup);
        }
        public <B extends Block> DeferredBlock<B> registerBlock(String name, Function<BlockProps, ? extends B> f, BlockProps p) {
            return register(name, () -> f.apply(p));
        }
        public DeferredBlock<Block> registerSimpleBlock(String name, BlockProps p) {
            return register(name, () -> new com.sqc.nuclearsq.compat.block.SqBlock(p));
        }
    }

    public static final class Items extends DeferredRegister<Item> {
        Items(String ns) { super(Registries.ITEM, ns); }
        @Override
        protected DeferredHolder<Item, ?> holder(ResourceLocation id, Supplier<?> sup) {
            @SuppressWarnings("unchecked") Supplier<? extends Item> s = (Supplier<? extends Item>) sup;
            return new DeferredItem<>(id, s);
        }
        @SuppressWarnings({"unchecked", "rawtypes"})
        public <I extends Item> DeferredItem<I> register(String name, Supplier<? extends I> sup) {
            return (DeferredItem) super.register(name, sup);
        }
        public DeferredItem<Item> registerSimpleItem(String name) { return register(name, () -> new SqItem(new ItemProps())); }
        public DeferredItem<Item> registerSimpleItem(String name, ItemProps p) { return register(name, () -> new SqItem(p)); }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<ItemProps, ? extends I> f, ItemProps p) {
            return register(name, () -> f.apply(p));
        }
        public <I extends Item> DeferredItem<I> registerItem(String name, Function<ItemProps, ? extends I> f) {
            return register(name, () -> f.apply(new ItemProps()));
        }
        public DeferredItem<ItemBlock> registerSimpleBlockItem(String name, Supplier<? extends Block> block) {
            return register(name, () -> new ItemBlock(block.get()));
        }
        public DeferredItem<ItemBlock> registerSimpleBlockItem(String name, Supplier<? extends Block> block, ItemProps p) {
            return register(name, () -> new com.sqc.nuclearsq.compat.item.SqBlockItem(block.get(), p) {
                @Override public net.minecraft.item.EnumRarity getRarity(net.minecraft.item.ItemStack s) { return p.rarity; }
            });
        }
        public DeferredItem<ItemBlock> registerSimpleBlockItem(DeferredBlock<?> block) {
            return registerSimpleBlockItem(block.getId().getPath(), block);
        }
    }
}
