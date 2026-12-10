package com.sqc.nuclearsq.compat.dfu;

import com.google.gson.JsonArray;
import com.google.gson.JsonPrimitive;
import io.netty.buffer.ByteBuf;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;

import java.io.IOException;
import java.util.UUID;

/** stand-ins for BlockPos.CODEC / ItemStack.STREAM_CODEC / UUIDUtil.CODEC / ComponentSerialization ... */
public final class McCodecs {
    private McCodecs() {}

    public static final Codec<BlockPos> BLOCK_POS = Codec.of(e -> {
        JsonArray a = e.getAsJsonArray();
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }, p -> { JsonArray a = new JsonArray(); a.add(p.getX()); a.add(p.getY()); a.add(p.getZ()); return a; });
    public static final StreamCodec<ByteBuf, BlockPos> BLOCK_POS_STREAM =
            StreamCodec.of((b, p) -> b.writeLong(p.toLong()), b -> BlockPos.fromLong(b.readLong()));

    public static final Codec<net.minecraft.util.math.Vec3d> VEC3 = Codec.DOUBLE.listOf().xmap(l -> new net.minecraft.util.math.Vec3d(l.get(0), l.get(1), l.get(2)), v -> java.util.List.of(v.x, v.y, v.z));
    public static final Codec<UUID> UUID_CODEC = Codec.STRING.xmap(UUID::fromString, UUID::toString);
    public static final StreamCodec<ByteBuf, UUID> UUID_STREAM = StreamCodec.of((b, u) -> { b.writeLong(u.getMostSignificantBits()); b.writeLong(u.getLeastSignificantBits()); },
            b -> new UUID(b.readLong(), b.readLong()));

    public static final Codec<ResourceLocation> RESOURCE_LOCATION = Codec.STRING.xmap(ResourceLocation::new, ResourceLocation::toString);
    public static final StreamCodec<ByteBuf, ResourceLocation> RESOURCE_LOCATION_STREAM = ByteBufCodecs.STRING_UTF8.map(ResourceLocation::new, ResourceLocation::toString);

    /**
     * item stacks are written as their 1.12 NBT (SNBT string in json). Read also takes the 1.21 recipe forms:
     * {"id": "mod:item", "count": n, "components": {...}} and a bare "mod:item" id (1.21-only vanilla ids mapped to 1.12).
     */
    public static final Codec<ItemStack> ITEM_STACK = Codec.of(McCodecs::readStack, st -> new JsonPrimitive(st.writeToNBT(new NBTTagCompound()).toString()));

    private static ItemStack readStack(com.google.gson.JsonElement e) {
        if (e.isJsonObject()) {
            com.google.gson.JsonObject o = e.getAsJsonObject();
            String id = (o.has("id") ? o.get("id") : o.get("item")).getAsString();
            ItemStack st = com.sqc.nuclearsq.compat.recipe.VanillaRecipes.resultStack(id, o.has("count") ? o.get("count").getAsInt() : 1);
            if (o.has("components")) {   // our own data components live in NBT "sqc" -> name (see compat.item.Components)
                for (var c : o.getAsJsonObject("components").entrySet()) {
                    ResourceLocation key = new ResourceLocation(c.getKey());
                    if (!key.getNamespace().equals("nuclearsq")) continue;   // vanilla components (enchantments ...) have no 1.12 form here
                    NBTTagCompound tag = st.hasTagCompound() ? st.getTagCompound() : new NBTTagCompound();
                    NBTTagCompound root = tag.getCompoundTag("sqc");
                    root.setTag(key.getPath(), NbtOps.INSTANCE.fromJson(c.getValue()));
                    tag.setTag("sqc", root);
                    st.setTagCompound(tag);
                }
            }
            return st;
        }
        String s = e.getAsString();
        if (!s.startsWith("{")) return com.sqc.nuclearsq.compat.recipe.VanillaRecipes.resultStack(s, 1);
        try { return new ItemStack(JsonToNBT.getTagFromJson(s)); } catch (NBTException ex) { throw new IllegalStateException(ex); }
    }
    public static final StreamCodec<ByteBuf, ItemStack> ITEM_STACK_STREAM = StreamCodec.of((b, s) -> ByteBufCodecs.pb(b).writeItemStack(s), b -> {
        try { return ByteBufCodecs.pb(b).readItemStack(); } catch (IOException e) { throw new IllegalStateException(e); }
    });

    public static final StreamCodec<ByteBuf, ITextComponent> TEXT_STREAM = ByteBufCodecs.STRING_UTF8.map(ITextComponent.Serializer::jsonToComponent, ITextComponent.Serializer::componentToJson);
    public static final Codec<ITextComponent> TEXT = Codec.STRING.xmap(ITextComponent.Serializer::jsonToComponent, ITextComponent.Serializer::componentToJson);
}
