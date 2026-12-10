package com.sqc.nuclearsq.compat;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagLongArray;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.Vec3i;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.Style;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import java.lang.reflect.Field;
import java.util.function.Predicate;

/**
 * 1.21 instance methods that 1.12 classes lack, as static helpers. tools/fix12.py rewrites
 * {@code recv.name(args)} at javac's error positions into {@code M12.name(recv, args)}.
 */
public final class M12 {
    private M12() {}

    // ---- ItemStack / Item ----
    public static boolean is(ItemStack s, Item i) { return !s.isEmpty() && s.getItem() == i; }
    public static boolean is(ItemStack s, Block b) { return !s.isEmpty() && s.getItem() == Item.getItemFromBlock(b); }
    public static boolean is(ItemStack s, java.util.function.Supplier<? extends Item> i) { return is(s, i.get()); }
    public static boolean is(ItemStack s, Predicate<ItemStack> p) { return p.test(s); }
    public static ItemStack copyWithCount(ItemStack s, int n) { ItemStack c = s.copy(); c.setCount(n); return c; }
    public static NBTTagCompound save(ItemStack s, Object... ignored) {
        NBTTagCompound t = ignored.length > 0 && ignored[ignored.length - 1] instanceof NBTTagCompound ? (NBTTagCompound) ignored[ignored.length - 1] : new NBTTagCompound();
        return s.writeToNBT(t);
    }
    public static ItemStack parseOptional(Object provider, NBTTagCompound tag) { return tag == null || tag.isEmpty() ? ItemStack.EMPTY : new ItemStack(tag); }
    public static ItemStack parseOptional(Object provider, NBTBase tag) { return tag instanceof NBTTagCompound ? parseOptional(provider, (NBTTagCompound) tag) : ItemStack.EMPTY; }
    public static Block getBlock(ItemStack s) { return Block.getBlockFromItem(s.getItem()); }
    public static ITextComponent getDescription(Item i) { return new net.minecraft.util.text.TextComponentTranslation(i.getTranslationKey() + ".name"); }

    // ---- IBlockState / Block ----
    public static boolean is(IBlockState s, Block b) { return s.getBlock() == b; }
    public static boolean is(IBlockState s, java.util.function.Supplier<? extends Block> b) { return s.getBlock() == b.get(); }
    public static boolean is(IBlockState s, Predicate<IBlockState> p) { return p.test(s); }
    public static boolean canBeReplaced(IBlockState s, Object... ctx) { return s.getMaterial().isReplaceable(); }
    public static boolean hasBlockEntity(IBlockState s) { return s.getBlock().hasTileEntity(s); }
    public static boolean isSolidRender(IBlockState s, Object... ignored) { return s.isOpaqueCube(); }
    public static void popResource(World w, BlockPos p, ItemStack s) { Block.spawnAsEntity(w, p, s); }
    public static void dropResources(IBlockState s, World w, BlockPos p, Object... ignored) { s.getBlock().dropBlockAsItem(w, p, s, 0); }
    public static void updateNeighborsAt(World w, BlockPos p, Block b) { w.notifyNeighborsOfStateChange(p, b, true); }
    public static void invalidateCapabilities(World w, Object... ignored) {}
    public static int getMinBuildHeight(World w) { return 0; }
    public static int getMaxBuildHeight(World w) { return w.getHeight(); }

    // ---- NBT ----
    public static long[] getLongArray(NBTTagCompound t, String k) {
        NBTBase b = t.getTag(k);
        if (b instanceof NBTTagLongArray) {
            try { return (long[]) LONGS.get(b); } catch (Exception e) { return new long[0]; }
        }
        return new long[0];
    }
    public static void putLongArray(NBTTagCompound t, String k, long[] v) { t.setTag(k, new NBTTagLongArray(v)); }
    private static final Field LONGS = longsField();
    private static Field longsField() {
        for (Field f : NBTTagLongArray.class.getDeclaredFields()) if (f.getType() == long[].class) { f.setAccessible(true); return f; }
        return null;
    }

    // ---- fluids ----
    public static int getSpace(FluidTank t) { return Math.max(0, t.getCapacity() - t.getFluidAmount()); }
    public static boolean isEmpty(FluidTank t) { return t.getFluidAmount() <= 0; }
    public static boolean isEmpty(FluidStack s) { return s == null || s.amount <= 0; }
    public static int getAmount(FluidStack s) { return s == null ? 0 : s.amount; }
    public static FluidStack copyWithAmount(FluidStack s, int n) { if (s == null) return null; FluidStack c = s.copy(); c.amount = n; return c; }
    public static ITextComponent getTextComponent(FluidStack s) { return new TextComponentString(s == null ? "" : s.getLocalizedName()); }
    public static boolean isFluidValid(FluidTank t, FluidStack s) { return t.canFillFluidType(s); }
    public static boolean isFluidValid(FluidTank t, int tank, FluidStack s) { return t.canFillFluidType(s); }
    public static boolean is(FluidStack s, net.minecraftforge.fluids.Fluid f) { return s != null && f != null && s.getFluid() == f; }
    public static boolean is(FluidStack s, com.sqc.nuclearsq.compat.tags.TagKey<net.minecraftforge.fluids.Fluid> t) { return s != null && t.contains(s.getFluid()); }
    public static boolean is(ItemStack s, com.sqc.nuclearsq.compat.tags.TagKey<?> t) { return !s.isEmpty() && t.contains(s); }
    public static boolean is(IBlockState s, com.sqc.nuclearsq.compat.tags.TagKey<?> t) { return t.contains(s.getBlock()); }
    /** ServerLevel.players(): every player of a server world is an EntityPlayerMP */
    @SuppressWarnings("unchecked")
    public static java.util.List<EntityPlayerMP> serverPlayers(World w) { return (java.util.List<EntityPlayerMP>) (java.util.List<?>) w.playerEntities; }
    public static String toShortString(Vec3i p) { return p.getX() + ", " + p.getY() + ", " + p.getZ(); }
    /** 1.21 level.getFluidState(pos).is(FluidTags.WATER) */
    public static boolean isWater(World w, BlockPos p) { IBlockState s = w.getBlockState(p); return s.getMaterial() == net.minecraft.block.material.Material.WATER || waterlogged(s); }
    /** 1.21: a waterlogged block's fluid state is a water source */
    public static boolean waterlogged(IBlockState s) {
        return s.getPropertyKeys().contains(com.sqc.nuclearsq.compat.block.BlockStateProperties.WATERLOGGED) && s.getValue(com.sqc.nuclearsq.compat.block.BlockStateProperties.WATERLOGGED);
    }
    /** ... && fluidState.isSource() */
    public static boolean isWaterSource(World w, BlockPos p) {
        IBlockState s = w.getBlockState(p);
        if (waterlogged(s)) return true;
        return s.getMaterial() == net.minecraft.block.material.Material.WATER && s.getBlock() instanceof net.minecraft.block.BlockLiquid && s.getValue(net.minecraft.block.BlockLiquid.LEVEL) == 0;
    }
    public static FluidStack getFluidInTank(IFluidHandler h, int i) {
        IFluidTankProperties[] p = h.getTankProperties();
        return i < p.length ? p[i].getContents() : null;
    }

    // ---- positions / vectors ----
    public static Vec3d atCenterOf(Vec3i p) { return new Vec3d(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5); }
    public static Vec3d atLowerCornerOf(Vec3i p) { return new Vec3d(p.getX(), p.getY(), p.getZ()); }
    public static long asLong(BlockPos p) { return p.toLong(); }
    public static long asLong(int x, int y, int z) { return new BlockPos(x, y, z).toLong(); }
    public static int distManhattan(Vec3i a, Vec3i b) { return Math.abs(a.getX() - b.getX()) + Math.abs(a.getY() - b.getY()) + Math.abs(a.getZ() - b.getZ()); }
    public static int get(Vec3i p, EnumFacing.Axis a) { return a == EnumFacing.Axis.X ? p.getX() : a == EnumFacing.Axis.Y ? p.getY() : p.getZ(); }
    public static long toLong(ChunkPos c) { return ChunkPos.asLong(c.x, c.z); }
    public static EnumFacing fromAxisAndDirection(EnumFacing.Axis a, EnumFacing.AxisDirection d) { return EnumFacing.getFacingFromAxis(d, a); }
    public static AxisAlignedBB encapsulatingFullBlocks(BlockPos a, BlockPos b) {
        return new AxisAlignedBB(Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1);
    }
    public static net.minecraft.util.Rotation getRotation(Mirror m, EnumFacing f) { return m.toRotation(f); }

    // ---- entities ----
    public static double distanceToSqr(Entity e, Vec3d v) { return e.getDistanceSq(v.x, v.y, v.z); }
    public static double distanceToSqr(Entity e, Entity o) { return e.getDistanceSq(o); }
    public static double distanceToSqr(Entity e, double x, double y, double z) { return e.getDistanceSq(x, y, z); }
    public static Vec3d position(Entity e) { return e.getPositionVector(); }
    public static int countItem(net.minecraft.entity.player.InventoryPlayer inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) { ItemStack s = inv.getStackInSlot(i); if (s.getItem() == item) n += s.getCount(); }
        return n;
    }
    public static boolean hasPermissions(EntityPlayer p, int level) { return p.canUseCommand(level, ""); }
    public static EntityItem drop(EntityPlayer p, ItemStack s, boolean b) { return p.dropItem(s, b); }

    // ---- text ----
    public static ITextComponent append(ITextComponent c, ITextComponent o) { return c.appendSibling(o); }
    public static ITextComponent append(ITextComponent c, String s) { return c.appendText(s); }
    public static ITextComponent withStyle(ITextComponent c, TextFormatting... f) {
        Style st = c.getStyle();
        for (TextFormatting t : f) {
            if (t.isColor()) st.setColor(t);
            else if (t == TextFormatting.BOLD) st.setBold(true);
            else if (t == TextFormatting.ITALIC) st.setItalic(true);
            else if (t == TextFormatting.UNDERLINE) st.setUnderlined(true);
            else if (t == TextFormatting.STRIKETHROUGH) st.setStrikethrough(true);
            else if (t == TextFormatting.OBFUSCATED) st.setObfuscated(true);
            else if (t == TextFormatting.RESET) st = new Style();
        }
        return c.setStyle(st);
    }
    public static ITextComponent withStyle(ITextComponent c, Style s) { return c.setStyle(s); }
    public static ITextComponent withStyle(ITextComponent c, java.util.function.UnaryOperator<Style> f) { return c.setStyle(f.apply(c.getStyle())); }

    // ---- misc ----
    public static SPacketUpdateTileEntity create(TileEntity te) { return new SPacketUpdateTileEntity(te.getPos(), 0, te.getUpdateTag()); }
    public static int countSlots(IInventory inv) { return inv.getSizeInventory(); }

    // ---- F2 additions (explosion/oil) ----
    public static com.sqc.nuclearsq.compat.shape.VoxelShape getCollisionShape(IBlockState s, net.minecraft.world.IBlockAccess w, BlockPos p, Object... ctx) {
        AxisAlignedBB b = s.getCollisionBoundingBox(w, p);
        return b == null || b == Block.NULL_AABB ? com.sqc.nuclearsq.compat.shape.Shapes.empty() : com.sqc.nuclearsq.compat.shape.Shapes.create(b);
    }
    public static void tryClear(TileEntity te) { if (te instanceof IInventory) ((IInventory) te).clear(); }
    /** heightmap WORLD_SURFACE / MOTION_BLOCKING: first free y above the top non-air block */
    public static int surface(World w, int x, int z) { return w.getHeight(x, z); }
    public static int surface(net.minecraft.world.chunk.Chunk c, int x, int z) { return c.getHeightValue(x & 15, z & 15); }
    public static boolean sameFluid(net.minecraftforge.fluids.FluidStack a, net.minecraftforge.fluids.FluidStack b) {
        boolean ea = a == null || a.amount <= 0, eb = b == null || b.amount <= 0;
        return ea || eb ? ea == eb : a.isFluidEqual(b);
    }
    public static int getTanks(net.minecraftforge.fluids.capability.IFluidHandler h) { return h.getTankProperties().length; }
    public static int getTankCapacity(net.minecraftforge.fluids.capability.IFluidHandler h, int i) {
        net.minecraftforge.fluids.capability.IFluidTankProperties[] p = h.getTankProperties(); return i < p.length ? p[i].getCapacity() : 0;
    }
    /** 1.21 state.getShape(level, pos): SqBlocks give their own shape, others their selection box */
    public static com.sqc.nuclearsq.compat.shape.VoxelShape getShape(IBlockState s, net.minecraft.world.IBlockAccess w, BlockPos p, Object... ctx) {
        if (s.getBlock() instanceof com.sqc.nuclearsq.compat.block.SqBlock) return ((com.sqc.nuclearsq.compat.block.SqBlock) s.getBlock()).shapeAt(s, w, p);
        return com.sqc.nuclearsq.compat.shape.Shapes.create(s.getBoundingBox(w, p));
    }
    // BlockPos.getX(long) / getY / getZ (1.21 statics on packed positions)
    public static int posX(long packed) { return BlockPos.fromLong(packed).getX(); }
    public static int posY(long packed) { return BlockPos.fromLong(packed).getY(); }
    public static int posZ(long packed) { return BlockPos.fromLong(packed).getZ(); }
    /** 1.21 new MobEffectInstance(effect, dur, amp, ambient, visible, showIcon) (effect may be a registry holder) */
    public static net.minecraft.potion.PotionEffect effect(Object potion, int dur, int amp, boolean ambient, boolean visible, boolean icon) {
        net.minecraft.potion.Potion p = potion instanceof java.util.function.Supplier ? (net.minecraft.potion.Potion) ((java.util.function.Supplier<?>) potion).get() : (net.minecraft.potion.Potion) potion;
        return new net.minecraft.potion.PotionEffect(p, dur, amp, ambient, visible);
    }
    public static net.minecraft.potion.PotionEffect effect(Object potion, int dur, int amp, boolean ambient, boolean visible) { return effect(potion, dur, amp, ambient, visible, true); }
    public static net.minecraft.potion.PotionEffect effect(Object potion, int dur, int amp) { return effect(potion, dur, amp, false, true, true); }
    public static net.minecraft.potion.PotionEffect effect(Object potion, int dur) { return effect(potion, dur, 0, false, true, true); }
    /** title/subtitle packets (1.21 ClientboundSetTitle*Packet) */
    public static void title(EntityPlayerMP p, int fadeIn, int stay, int fadeOut) { p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(fadeIn, stay, fadeOut)); }
    public static void title(EntityPlayerMP p, ITextComponent t) { p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.TITLE, t)); }
    public static void subtitle(EntityPlayerMP p, ITextComponent t) { p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.SUBTITLE, t)); }
    public static void actionbar(EntityPlayerMP p, ITextComponent t) { p.connection.sendPacket(new net.minecraft.network.play.server.SPacketTitle(net.minecraft.network.play.server.SPacketTitle.Type.ACTIONBAR, t)); }
    public static boolean hasAnyMatching(net.minecraft.entity.player.InventoryPlayer inv, Predicate<ItemStack> p) {
        for (int i = 0; i < inv.getSizeInventory(); i++) if (p.test(inv.getStackInSlot(i))) return true;
        return false;
    }
    /** 1.21 ItemStack.hashItemAndComponents: item + meta + NBT */
    public static int hashItemAndComponents(ItemStack s) {
        return s.isEmpty() ? 0 : java.util.Objects.hash(s.getItem(), s.getMetadata(), s.getTagCompound());
    }
    /** 1.21 ItemUtils.createFilledResult */
    public static ItemStack createFilledResult(ItemStack empty, EntityPlayer p, ItemStack filled) {
        if (p.capabilities.isCreativeMode) {
            if (!p.inventory.hasItemStack(filled)) p.inventory.addItemStackToInventory(filled);
            return empty;
        }
        empty.shrink(1);
        if (empty.isEmpty()) return filled;
        if (!p.inventory.addItemStackToInventory(filled)) p.dropItem(filled, false);
        return empty;
    }
    /** 1.21 CraftingInput.of(w, h, items) as a 1.12 InventoryCrafting (no menu behind it) */
    public static net.minecraft.inventory.InventoryCrafting craftingGrid(int w, int h, java.util.List<ItemStack> items) {
        net.minecraft.inventory.InventoryCrafting inv = new net.minecraft.inventory.InventoryCrafting(new net.minecraft.inventory.Container() {
            @Override public boolean canInteractWith(EntityPlayer p) { return false; }
        }, w, h);
        for (int i = 0; i < Math.min(items.size(), w * h); i++) inv.setInventorySlotContents(i, items.get(i));
        return inv;
    }
    /** 1.21 SimpleContainer.createTag / fromTag (slot index kept) */
    public static net.minecraft.nbt.NBTTagList createTag(IInventory inv) {
        net.minecraft.nbt.NBTTagList l = new net.minecraft.nbt.NBTTagList();
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack st = inv.getStackInSlot(i);
            if (st.isEmpty()) continue;
            NBTTagCompound t = st.writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        return l;
    }
    public static void fromTag(IInventory inv, net.minecraft.nbt.NBTTagList l) {
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int slot = t.hasKey("Slot") ? t.getByte("Slot") & 255 : i;
            if (slot < inv.getSizeInventory()) inv.setInventorySlotContents(slot, new ItemStack(t));
        }
    }
}
