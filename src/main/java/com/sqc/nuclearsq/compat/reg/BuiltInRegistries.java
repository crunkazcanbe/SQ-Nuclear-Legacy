package com.sqc.nuclearsq.compat.reg;

import com.sqc.nuclearsq.compat.tags.TagKey;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import java.util.*;
import java.util.function.Function;

/** 1.21 BuiltInRegistries over Forge 1.12 registries (blocks/items/sounds/entities) and FluidRegistry (fluids, keyed ns:name). */
public final class BuiltInRegistries {
    private BuiltInRegistries() {}

    public static class Reg<T> implements Iterable<T> {
        final Function<ResourceLocation, T> byKey; final Function<T, ResourceLocation> key; final java.util.function.Supplier<Collection<T>> all;
        Reg(Function<ResourceLocation, T> byKey, Function<T, ResourceLocation> key, java.util.function.Supplier<Collection<T>> all) { this.byKey = byKey; this.key = key; this.all = all; }
        public ResourceLocation getKey(T t) { return t == null ? null : key.apply(t); }
        /** registry name <-> value */
        public com.sqc.nuclearsq.compat.dfu.Codec<T> byNameCodec() {
            return com.sqc.nuclearsq.compat.dfu.Codec.STRING.xmap(s -> { T v = get(new ResourceLocation(s)); if (v == null) throw new IllegalStateException("unknown id " + s); return v; }, v -> String.valueOf(getKey(v)));
        }
        public T get(ResourceLocation id) { return id == null ? null : byKey.apply(id); }
        public T getValue(ResourceLocation id) { return get(id); }
        public Optional<T> getOptional(ResourceLocation id) { return Optional.ofNullable(get(id)); }
        public boolean containsKey(ResourceLocation id) { return get(id) != null; }
        public Set<ResourceLocation> keySet() { Set<ResourceLocation> s = new LinkedHashSet<>(); for (T t : all.get()) s.add(getKey(t)); return s; }
        public Set<Map.Entry<ResourceKey<T>, T>> entrySet() {
            Set<Map.Entry<ResourceKey<T>, T>> s = new LinkedHashSet<>();
            for (T t : all.get()) s.add(new AbstractMap.SimpleImmutableEntry<>(ResourceKey.create(this, getKey(t)), t));
            return s;
        }
        public Collection<T> stream0() { return all.get(); }
        public java.util.stream.Stream<T> stream() { return all.get().stream(); }
        public int getId(T t) { int i = 0; for (T x : sorted()) { if (x == t) return i; i++; } return -1; }
        public T byId(int id) { List<T> l = sorted(); return id >= 0 && id < l.size() ? l.get(id) : null; }
        private List<T> sorted() { List<T> l = new ArrayList<>(all.get()); l.sort(Comparator.comparing(x -> String.valueOf(getKey(x)))); return l; }
        @Override public Iterator<T> iterator() { return all.get().iterator(); }
        /** items/blocks in a tag */
        @SuppressWarnings("unchecked")
        public Optional<List<T>> getTag(TagKey<T> tag) {
            List<T> out = new ArrayList<>();
            for (T t : all.get()) if (tag.contains(t)) out.add(t);
            return out.isEmpty() ? Optional.empty() : Optional.of(out);
        }
    }

    private static <T extends IForgeRegistryEntry<T>> Reg<T> forge(IForgeRegistry<T> r) {
        return new Reg<>(r::getValue, IForgeRegistryEntry::getRegistryName, r::getValuesCollection);
    }

    public static final Reg<Block> BLOCK = forge(ForgeRegistries.BLOCKS);
    public static final Reg<Item> ITEM = forge(ForgeRegistries.ITEMS);
    public static final Reg<SoundEvent> SOUND_EVENT = forge(ForgeRegistries.SOUND_EVENTS);
    public static final Reg<EntityEntry> ENTITY_TYPE = forge(ForgeRegistries.ENTITIES);
    public static final Reg<net.minecraft.potion.Potion> MOB_EFFECT = forge(ForgeRegistries.POTIONS);
    public static final Reg<net.minecraft.enchantment.Enchantment> ENCHANTMENT = forge(ForgeRegistries.ENCHANTMENTS);
    public static final Reg<net.minecraft.world.biome.Biome> BIOME = forge(ForgeRegistries.BIOMES);
    public static final Reg<Fluid> FLUID = new Reg<>(id -> FluidRegistry.getFluid(id.getPath()), BuiltInRegistries::fluidKey, () -> FluidRegistry.getRegisteredFluids().values());

    /** water/lava -> minecraft:, our fluids -> nuclearsq:, others -> the registering mod */
    public static ResourceLocation fluidKey(Fluid f) {
        String n = f.getName();
        if (f == FluidRegistry.WATER || f == FluidRegistry.LAVA) return new ResourceLocation("minecraft", n);
        String owner = FluidRegistry.getDefaultFluidName(f);
        String ns = owner != null && owner.contains(":") ? owner.substring(0, owner.indexOf(':')) : "minecraft";
        return new ResourceLocation(ns, n);
    }

    public static ResourceLocation key(ItemStack s) { return ITEM.getKey(s.getItem()); }
}
