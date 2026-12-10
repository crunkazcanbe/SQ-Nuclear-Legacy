package com.sqc.nuclearsq.turbine;

import com.sqc.nuclearsq.multiblock.MultiblockStructure;
import com.sqc.nuclearsq.reactor.PartStages;
import com.sqc.nuclearsq.reactor.ReactorProps;
import com.sqc.nuclearsq.registry.ModFluids;
import com.sqc.nuclearsq.registry.MultiblockRegistry;

import net.minecraft.util.math.BlockPos;
import net.minecraft.util.EnumFacing;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.math.MathHelper;
import com.sqc.nuclearsq.compat.menu.MenuProvider;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import com.sqc.nuclearsq.compat.menu.ContainerData;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.block.state.IBlockState;
import com.sqc.nuclearsq.compat.cap.Capabilities;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.FluidTank;
import com.sqc.nuclearsq.compat.geo.GeoBlockEntity;
import com.sqc.nuclearsq.compat.geo.AnimatableInstanceCache;
import com.sqc.nuclearsq.compat.geo.AnimatableManager;
import com.sqc.nuclearsq.compat.geo.AnimationController;
import com.sqc.nuclearsq.compat.geo.RawAnimation;
import com.sqc.nuclearsq.compat.geo.GeckoLibUtil;
import com.sqc.nuclearsq.compat.geo.RenderUtil;

public class TurbineControllerBlockEntity extends com.sqc.nuclearsq.compat.block.SqBlockEntity implements MenuProvider, GeoBlockEntity, com.sqc.nuclearsq.machine.MonitorTerminal {
    /** 1.12 loads tile entities with an empty constructor */
    public TurbineControllerBlockEntity() { this(BlockPos.ORIGIN, null); }

    public static final int TANK = 640000, MAX_MB = 400, FE_PER_MB = 256, SUPER_FE_PER_MB = 384, CAP = 128000000, OUT = 160000;
    public static final int MAX_RPM = 3000, DATA_COUNT = 18;
    public static final int COUPLING_X = 3, COUPLING_Y = 3, COUPLING_Z = 16;
    public static final int WATER_TANK = 160000, WATER_PER_MB = 1, WATER_OUT = 1200;
    public static final double TURBINE_SV_H = com.sqc.nuclearsq.radiation.RadiationValues.TURBINE_SV_H;
    public static final int SPIN_STEPS = 10;

    private static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation RUNNING = RawAnimation.begin().thenLoop("running");
    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);

    private static final class Gen extends EnergyStorage {
        Gen() { super(CAP, 0, OUT); }
        void add(int n) { energy = Math.min(capacity, energy + n); }
        void set(int n) { energy = Math.max(0, Math.min(capacity, n)); }
    }

    public static final com.sqc.nuclearsq.compat.tags.TagKey<net.minecraftforge.fluids.Fluid> TURBINE_STEAM =
            com.sqc.nuclearsq.compat.tags.FluidTags.create(new net.minecraft.util.ResourceLocation("nuclearsq", "turbine_steam"));

    private final FluidTank steam = new com.sqc.nuclearsq.compat.fluid.SqFluidTank(TANK, fs -> TURBINE_STEAM.contains(fs.getFluid())) {
        @Override
        protected void onContentsChanged() { markDirty(); }
    };
    private final Gen energy = new Gen();
    private final FluidTank water = new com.sqc.nuclearsq.compat.fluid.SqFluidTank(WATER_TANK, fs -> fs.getFluid() == ModFluids.EXHAUST_STEAM.source.get()) {
        @Override
        protected void onContentsChanged() { markDirty(); }
    };
    private final IFluidHandler condensateOut = new com.sqc.nuclearsq.compat.fluid.SqFluidHandler() {
        @Override public int getTanks() { return 1; }
        @Override public FluidStack getFluidInTank(int tank) { return water.getFluid(); }
        @Override public int getTankCapacity(int tank) { return WATER_TANK; }
        @Override public boolean isFluidValid(int tank, FluidStack stack) { return false; }
        @Override public int fill(FluidStack resource, boolean action) { return 0; }
        @Override public FluidStack drain(FluidStack resource, boolean action) { return water.drain(resource, action); }
        @Override public FluidStack drain(int maxDrain, boolean action) { return water.drain(maxDrain, action); }
    };
    private boolean formed, running = true;
    private int formedRot = -1;
    private int throttle = 100;
    private int matched, total, ticks, lastFe, lastMb, outputNow;
    private boolean coupled;
    private int lastShaft;
    private float rpm, temp = 25f;
    private int hiddenRot = -1;
    private int spin;
    private double animTime, lastRealTick = -1;

    private final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return switch (i) {
                case 0 -> formed ? 1 : 0;
                case 1 -> running ? 1 : 0;
                case 2 -> throttle;
                case 3 -> Math.round(rpm);
                case 4 -> steam.getFluidAmount() & 0xFFFF;
                case 5 -> steam.getFluidAmount() >>> 16;
                case 6 -> energy.getEnergyStored() & 0xFFFF;
                case 7 -> energy.getEnergyStored() >>> 16;
                case 8 -> lastFe & 0xFFFF;
                case 9 -> lastMb;
                case 10 -> Math.round(temp);
                case 11 -> matched;
                case 12 -> total;
                case 13 -> outputNow & 0xFFFF;
                case 14 -> lastShaft & 0xFFFF;
                case 15 -> lastFe >>> 16;
                case 16 -> outputNow >>> 16;
                case 17 -> lastShaft >>> 16;
                default -> 0;
            };
        }

        @Override
        public void set(int i, int v) {}

        @Override
        public int getCount() { return DATA_COUNT; }
    };

    public TurbineControllerBlockEntity(BlockPos pos, IBlockState state) {
        super(MultiblockRegistry.TURBINE_BE.get(), pos, state);
    }

    public FluidTank steam() { return steam; }

    public int fePerMb() {
        return steam.getFluid() != null && steam.getFluid().getFluid() == ModFluids.SUPERHEATED_STEAM.source.get() ? SUPER_FE_PER_MB : FE_PER_MB;
    }
    private int translator;

    public int translator() { return translator; }

    public void setTranslator(int stage) {
        translator = MathHelper.clamp(stage, 0, PartStages.TRANSLATORS.size());
        markDirty();
    }

    public int maxMb() { return MAX_MB * PartStages.translatorFlowPct(translator) / 100; }

    public int fePerMbPct() { return fePerMb() * PartStages.translatorFePct(translator); }

    public int maxFe() { return maxMb() * fePerMbPct() / 100; }

    public boolean installPart(EntityPlayer player, net.minecraft.util.EnumHand hand) {
        net.minecraft.item.ItemStack held = player.getHeldItem(hand);
        int t = PartStages.translatorStage(held);
        if (t == 0) return false;
        net.minecraft.item.ItemStack back = PartStages.stack(PartStages.TRANSLATORS, translator);
        translator = t;
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
            if (!back.isEmpty()) player.inventory.placeItemBackInInventory(player.world, back);
        }
        markDirty();
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.part_translator", new com.sqc.nuclearsq.compat.gui.SqText.Translatable(held.getTranslationKey() + ".name"),
                PartStages.translatorFePct(t), PartStages.translatorFlowPct(t)), true);
        return true;
    }

    public boolean removePart(EntityPlayer player) {
        if (translator == 0) return false;
        net.minecraft.item.ItemStack back = PartStages.stack(PartStages.TRANSLATORS, translator);
        translator = 0;
        player.inventory.placeItemBackInInventory(player.world, back);
        markDirty();
        player.sendStatusMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("message.nuclearsq.part_removed", new com.sqc.nuclearsq.compat.gui.SqText.Translatable(back.getTranslationKey() + ".name")), true);
        return true;
    }

    public void dropPart() {
        if (translator > 0 && world != null && !world.isRemote) {
            net.minecraft.inventory.InventoryHelper.spawnItemStack(world, pos.getX(), pos.getY(), pos.getZ(),
                    PartStages.stack(PartStages.TRANSLATORS, translator));
            translator = 0;
        }
    }

    public IEnergyStorage energy() { return energy; }
    public IFluidHandler condensateOut() { return condensateOut; }
    public boolean isFormed() { return formed; }
    public int matched() { return matched; }
    public int total() { return total; }
    public int lastFe() { return lastFe; }
    public int lastMb() { return lastMb; }
    public int lastShaft() { return lastShaft; }
    public boolean isCoupled() { return coupled; }

    private BlockPos shaftPos(int dz) {
        return MultiblockStructure.TURBINE.world(pos, formedRot, COUPLING_X, COUPLING_Y, COUPLING_Z + dz);
    }

    @javax.annotation.Nullable
    private ShaftConsumer shaftConsumer() {
        if (!formed || formedRot < 0) return null;
        return world.getTileEntity(shaftPos(coupled ? 1 : 0)) instanceof ShaftConsumer s && (coupled || s.direct()) ? s : null;
    }
    public int energyStored() { return energy.getEnergyStored(); }
    public int formedRot() { return formed ? formedRot : -1; }
    public int spin() { return spin; }
    public int rpm() { return Math.round(rpm); }
    public boolean running() { return running; }
    public int throttle() { return throttle; }

    @Override
    public double[] monitorBox() { return TurbineShapes.MONITOR; }

    @Override
    public int monitorRot() { return formedRot(); }

    @Override
    public void openMonitor(net.minecraft.entity.player.EntityPlayerMP player) { com.sqc.nuclearsq.compat.menu.MenuOpener.open(player, this, pos); }

    private void setPartsHidden(int rot, boolean hidden) {
        if (rot < 0 || world == null) return;
        MultiblockStructure s = MultiblockStructure.TURBINE;
        for (MultiblockStructure.Cell c : s.cells(pos, rot)) {
            IBlockState st = world.getBlockState(c.pos());
            if (c.ok(st) && st.getPropertyKeys().contains(ReactorProps.FORMED) && st.getValue(ReactorProps.FORMED) != hidden) {
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, c.pos(), st.withProperty(ReactorProps.FORMED, hidden), 3);
            }
        }
        IBlockState shell = MultiblockRegistry.TURBINE_SHELL.get().getDefaultState();
        for (int[] cell : TurbineShapes.CELLS) {
            if (s.charAt(cell[0], cell[1], cell[2]) != ' ') continue;
            BlockPos p = s.world(pos, rot, cell[0], cell[1], cell[2]);
            IBlockState st = world.getBlockState(p);
            if (hidden && st.getMaterial().equals(net.minecraft.block.material.Material.AIR)) {
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, shell.withProperty(TurbineShellBlock.SHAPE, cell[3]).withProperty(TurbineShellBlock.ROT, rot), 3);
            } else if (!hidden && com.sqc.nuclearsq.compat.M12.is(st, MultiblockRegistry.TURBINE_SHELL.get())) {
                com.sqc.nuclearsq.compat.block.ExtraStates.set(world, p, net.minecraft.init.Blocks.AIR.getDefaultState(), 3);
            }
        }
    }

    public void unhideParts() {
        setPartsHidden(hiddenRot, false);
        hiddenRot = -1;
    }

    public void setControl(boolean run, int thr) {
        running = run;
        throttle = MathHelper.clamp(thr, 0, 100);
        markDirty();
    }

    public void serverTick() {
        if (world == null) return;
        boolean wasFormed = formed;
        int wasRot = formedRot, wasSpin = spin;
        if (ticks++ % 20 == 0) {
            MultiblockStructure s = MultiblockStructure.TURBINE;
            int rot = formed && formedRot >= 0 ? formedRot : s.bestRot(world, pos);
            matched = s.matched(world, pos, rot);
            if (formed && matched != total) {
                rot = s.bestRot(world, pos);
                matched = s.matched(world, pos, rot);
            }
            if (formedRot >= 0 && rot != formedRot) linkPorts(null);
            formedRot = rot;
            total = s.size;
            formed = matched == total;
            linkPorts(formed ? pos : null);
            if (formed && !wasFormed) for (TurbinePortType t : TurbinePortType.values()) {
                BlockPos p = portPos(t);
                if (p == null) continue;
                com.sqc.nuclearsq.compat.M12.invalidateCapabilities(world, p);
                com.sqc.nuclearsq.compat.M12.updateNeighborsAt(world, p, world.getBlockState(p).getBlock());
            }
            coupled = formed && com.sqc.nuclearsq.compat.M12.is(world.getBlockState(shaftPos(0)), MultiblockRegistry.SHAFT_COUPLING.get());
            int want = formed ? formedRot : -1;
            if (want != hiddenRot) {
                setPartsHidden(hiddenRot, false);
                setPartsHidden(want, true);
                hiddenRot = want;
                markDirty();
            }
        }
        lastFe = 0;
        lastMb = 0;
        lastShaft = 0;
        ShaftConsumer shaft = formed && running ? shaftConsumer() : null;
        BlockPos coupling = shaft == null ? null : shaftPos(coupled ? 0 : -1);
        float speed = rpm / MAX_RPM;
        int ratio = fePerMbPct();
        int demand = shaft == null ? 0 : shaft.acceptShaft(coupling, maxMb() * ratio / 100, speed, true);
        int room = CAP - energy.getEnergyStored();
        if (formed && running && steam.getFluidAmount() > 0 && (room > 0 || demand > 0)) {
            int limit = maxMb() * throttle / 100;
            int mb = Math.min(Math.min(limit, steam.getFluidAmount()), (int) ((room + demand) * 100L / ratio));
            if (mb > 0) {
                FluidStack drained = steam.drain(mb, true);
                int fe = mb * ratio / 100;
                lastShaft = shaft == null ? 0 : shaft.acceptShaft(coupling, Math.min(fe, demand), speed, false);
                int lost = Math.max(0, fe - lastShaft - room);
                int back = Math.min(mb, (int) (lost * 100L / ratio));
                if (back > 0) {
                    steam.fill(com.sqc.nuclearsq.compat.M12.copyWithAmount(drained, back), true);
                    mb -= back;
                    fe = mb * ratio / 100;
                }
                energy.add(fe - lastShaft);
                water.fill(new FluidStack(ModFluids.EXHAUST_STEAM.source.get(), mb * WATER_PER_MB), true);
                lastFe = fe;
                lastMb = mb;
                markDirty();
            }
        }
        if (ticks % 20 == 0 && lastMb > 0 && world instanceof net.minecraft.world.WorldServer sl) {
            com.sqc.nuclearsq.radiation.RadiationManager.emit(sl, pos, TURBINE_SV_H * lastMb / maxMb());
        }
        float load = lastMb / (float) maxMb();
        rpm += ((lastMb > 0 ? 600 + (MAX_RPM - 600) * load : 0) - rpm) * 0.05f;
        temp += ((lastMb > 0 ? 70 + 230 * load : 25) - temp) * 0.02f;
        spin = formed ? Math.round(rpm / MAX_RPM * SPIN_STEPS) : 0;
        if (formed != wasFormed || formedRot != wasRot || spin != wasSpin) {
            world.notifyBlockUpdate(pos, getBlockState(), getBlockState(), 3);
        }
        outputNow = 0;
        if (energy.getEnergyStored() > 0) outputNow = push();
        if (formed && water.getFluidAmount() > 0) pushWater();
        if (ticks % 20 == 0) markDirty();
    }

    private BlockPos portPos(TurbinePortType t) {
        if (formedRot < 0) return null;
        BlockPos p = MultiblockStructure.TURBINE.world(pos, formedRot, t.x, t.y, t.z);
        return com.sqc.nuclearsq.compat.M12.is(world.getBlockState(p), MultiblockRegistry.TURBINE_PORTS.get(t).get()) ? p : null;
    }

    void unlinkPorts() {
        if (world != null && !world.isRemote && formedRot >= 0) linkPorts(null);
    }

    private void linkPorts(BlockPos controller) {
        for (TurbinePortType t : TurbinePortType.values()) {
            BlockPos p = portPos(t);
            if (p != null && world.getTileEntity(p) instanceof TurbinePortBlockEntity be) be.setController(controller);
        }
    }

    private int push() {
        int sent = pushFrom(pos);
        if (formed) {
            BlockPos p = portPos(TurbinePortType.ENERGY);
            if (p != null) sent += pushFrom(p);
        }
        return sent;
    }

    private int pushFrom(BlockPos from) {
        int sent = 0;
        for (EnumFacing d : EnumFacing.values()) {
            IEnergyStorage target = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.EnergyStorage.BLOCK, from.offset(d), d.getOpposite());
            if (target == null || target == energy || !target.canReceive()) continue;
            int offer = energy.extractEnergy(OUT, true);
            if (offer <= 0) break;
            int taken = target.receiveEnergy(offer, false);
            if (taken > 0) {
                energy.extractEnergy(taken, false);
                sent += taken;
            }
        }
        return sent;
    }

    private void pushWater() {
        BlockPos p = portPos(TurbinePortType.WATER);
        if (p == null) return;
        for (EnumFacing d : EnumFacing.values()) {
            IFluidHandler h = com.sqc.nuclearsq.compat.cap.Capabilities.get(world, Capabilities.FluidHandler.BLOCK, p.offset(d), d.getOpposite());
            if (h == null || h == condensateOut || h == steam) continue;
            FluidStack out = water.drain(Math.min(water.getFluidAmount(), WATER_OUT), false);
            if (com.sqc.nuclearsq.compat.M12.isEmpty(out)) break;
            int took = h.fill(out, true);
            if (took > 0) water.drain(took, true);
        }
    }

    @Override
    public ITextComponent getDisplayName() {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("block.nuclearsq.turbine_controller_sqc");
    }

    @Override
    public com.sqc.nuclearsq.compat.menu.SqMenu createMenu(int id, InventoryPlayer inv, EntityPlayer player) {
        return new TurbineMenu(id, inv, pos, data);
    }

    @Override
    protected void saveAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.setInteger("fe", energy.getEnergyStored());
        tag.setBoolean("running", running);
        tag.setInteger("throttle", throttle);
        tag.setInteger("translator", translator);
        tag.setInteger("hiddenRot", hiddenRot);
        steam.writeToNBT(tag);
        tag.setTag("water", water.writeToNBT(new NBTTagCompound()));
    }

    @Override
    protected void loadAdditional(NBTTagCompound tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.hasKey("geo")) {
            NBTTagCompound g = tag.getCompoundTag("geo");
            formed = g.getBoolean("formed");
            formedRot = g.getInteger("rot");
            spin = g.getInteger("spin");
            return;
        }
        hiddenRot = tag.hasKey("hiddenRot") ? tag.getInteger("hiddenRot") : -1;
        energy.set(tag.getInteger("fe"));
        running = !tag.hasKey("running") || tag.getBoolean("running");
        throttle = tag.hasKey("throttle") ? tag.getInteger("throttle") : 100;
        translator = MathHelper.clamp(tag.getInteger("translator"), 0, PartStages.TRANSLATORS.size());
        steam.readFromNBT(tag);
        water.readFromNBT(tag.getCompoundTag("water"));
    }

    @Override
    public NBTTagCompound getUpdateTag(HolderLookup.Provider registries) {
        NBTTagCompound tag = new NBTTagCompound(), g = new NBTTagCompound();
        g.setBoolean("formed", formed);
        g.setInteger("rot", formedRot);
        g.setInteger("spin", spin);
        tag.setTag("geo", g);
        return tag;
    }

    @Override
    public net.minecraft.network.play.server.SPacketUpdateTileEntity getUpdatePacket() {
        return new net.minecraft.network.play.server.SPacketUpdateTileEntity(this.pos, 0, this.getUpdateTag());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "rotor", 10,
                state -> state.setAndContinue(spin > 0 ? RUNNING : IDLE)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() { return geoCache; }

    @Override
    public double getTick(Object object) {
        double real = RenderUtil.getCurrentTick();
        if (lastRealTick >= 0 && real > lastRealTick) {
            animTime += (real - lastRealTick) * (spin > 0 ? 2.0 * spin / SPIN_STEPS : 1.0);
        }
        lastRealTick = real;
        return animTime;
    }
}
