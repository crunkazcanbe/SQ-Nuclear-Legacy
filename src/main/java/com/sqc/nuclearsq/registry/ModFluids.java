package com.sqc.nuclearsq.registry;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.sqc.nuclearsq.NuclearSQ;

import javax.annotation.Nullable;

import net.minecraft.block.material.Material;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.init.Items;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStackSimple;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredBlock;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

/** the original's fluids as 1.12 Forge fluids (same ids, colours, still/flow textures); liquids get a fluid block + their own bucket */
public final class ModFluids {
    private ModFluids() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NuclearSQ.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);

    public static final List<Entry> ALL = new ArrayList<>();

    public static final class Entry {
        public final String id;
        final int color;
        /** the registered Forge fluid (another mod's fluid of the same name if it was there first) */
        public final Supplier<Fluid> source;
        @Nullable
        DeferredBlock<BlockFluidClassic> block;
        /** the fluid's bucket item (null for gases and sealed fluids) */
        @Nullable
        public DeferredItem<ItemBucket> bucket;

        private final boolean isGas;

        Entry(String id, int color, int temperature, int density, boolean gas, boolean sealed) {
            this.id = id;
            this.color = color;
            this.isGas = gas;
            Fluid f = new Fluid(id, new ResourceLocation(NuclearSQ.MODID, "block/fluid/" + id + "_still"),
                    new ResourceLocation(NuclearSQ.MODID, "block/fluid/" + id + "_flow"), color)
                    .setDensity(density).setTemperature(temperature).setViscosity(1000).setGaseous(gas)
                    .setUnlocalizedName(NuclearSQ.MODID + "." + id);
            FluidRegistry.registerFluid(f);
            this.source = () -> FluidRegistry.getFluid(id);
            if (!gas && !sealed) {
                this.block = BLOCKS.register(id + "_block_sqc", () -> new BlockFluidClassic(source.get(), Material.WATER));
                this.bucket = ITEMS.register(id + "_bucket_sqc", () -> new Bucket(block.get(), id));
            }
            ALL.add(this);
        }

        public boolean gas() {
            return isGas;
        }

        public boolean sealed() {
            return !isGas && bucket == null;
        }
    }

    /** the original's per-fluid bucket item (own texture); places the fluid and exposes 1000 mB to fluid handlers */
    public static final class Bucket extends ItemBucket {
        private final String fluid;
        Bucket(net.minecraft.block.Block b, String fluid) {
            super(b);
            this.fluid = fluid;
            setContainerItem(Items.BUCKET);
            setMaxStackSize(1);
            setCreativeTab(NuclearSQ.TAB);
        }
        @Override
        public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
            FluidHandlerItemStackSimple.SwapEmpty h = new FluidHandlerItemStackSimple.SwapEmpty(stack, new ItemStack(Items.BUCKET), Fluid.BUCKET_VOLUME);
            if (!stack.hasTagCompound() || !stack.getTagCompound().hasKey(FluidHandlerItemStackSimple.FLUID_NBT_KEY)) {
                Fluid f = FluidRegistry.getFluid(fluid);
                if (f != null) h.fill(new FluidStack(f, Fluid.BUCKET_VOLUME), true);
            }
            return h;
        }
    }

    private static Entry liquid(String id, int color, int temperature, int density) {
        return new Entry(id, color, temperature, density, false, false);
    }

    private static Entry sealed(String id, int color, int temperature, int density) {
        return new Entry(id, color, temperature, density, false, true);
    }

    private static Entry gas(String id, int color, int temperature, int density) {
        return new Entry(id, color, temperature, density, true, false);
    }

    public static final Entry COOLANT = liquid("coolant", 0xFF3FB6E8, 300, 1000);
    public static final Entry SODIUM_COOLANT = liquid("sodium_coolant", 0xFFD9D49A, 450, 900);
    public static final Entry CRYO_COOLANT = liquid("cryo_coolant", 0xFF9FE8FF, 120, 1100);
    public static final Entry HOT_COOLANT = liquid("hot_coolant", 0xFFE8742A, 450, 900);
    public static final Entry STEAM = gas("steam", 0xCCE8E8E8, 500, -100);
    public static final Entry CONTAMINATED_STEAM = gas("contaminated_steam", 0xCCB4D48C, 500, -100);
    public static final Entry EXHAUST_STEAM = gas("exhaust_steam", 0xCCB8C4CE, 380, -50);
    public static final Entry FEEDWATER = liquid("feedwater", 0xFF7CC4F0, 300, 1000);
    public static final Entry WET_STEAM = gas("wet_steam", 0xCCB6CBD8, 420, -80);
    public static final Entry SUPERHEATED_STEAM = gas("superheated_steam", 0xCCF2CC9C, 620, -120);
    public static final Entry PREHEATED_FEEDWATER = liquid("preheated_feedwater", 0xFF82D2D8, 400, 980);
    public static final Entry PRIMARY_WATER = sealed("primary_water", 0xFF6A7FE0, 560, 1000);
    public static final Entry HOT_PRIMARY_WATER = sealed("hot_primary_water", 0xFFC85AD2, 600, 950);

    public static final Entry DEUTERIUM = gas("deuterium", 0xCC6FB4F0, 300, -20);
    public static final Entry TRITIUM = gas("tritium", 0xCC7AE08A, 300, -30);
    public static final Entry HELIUM = gas("helium", 0xCCF0E08A, 300, -10);
    public static final Entry HYDROGEN = gas("hydrogen", 0xCCE8F2FF, 300, -20);
    public static final Entry OXYGEN = gas("oxygen", 0xCC9FD8F0, 300, -20);

    public static final Entry SULFURIC_ACID = liquid("sulfuric_acid", 0xFFB4E63A, 300, 1830);
    public static final Entry HYDROFLUORIC_ACID = sealed("hydrofluoric_acid", 0xFFC8F0E0, 293, 1150);
    public static final Entry HEAVY_WATER = sealed("heavy_water", 0xFF9CC4E4, 293, 1105);
    public static final Entry LYE = sealed("lye", 0xFFE8E4C0, 293, 1220);
    public static final Entry NITRIC_ACID = sealed("nitric_acid", 0xFFE8B040, 293, 1510);
    public static final Entry CRUDE_OIL = sealed("crude_oil", 0xFF14101A, 300, 900);
    public static final Entry NAPHTHA = sealed("naphtha", 0xFFE8D27A, 293, 700);
    public static final Entry DIESEL = sealed("diesel", 0xFFB89A3A, 293, 830);
    public static final Entry TAR = sealed("tar", 0xFF1E1812, 330, 1100);
    public static final Entry ETHYLENE = gas("ethylene", 0xCCD8E8F0, 293, -20);
    public static final Entry HLW = sealed("hlw", 0xFF7CFF5A, 350, 1450);

    public static boolean isHotPrimary(net.minecraftforge.fluids.FluidStack fs) {
        return !com.sqc.nuclearsq.compat.M12.isEmpty(fs) && fs.getFluid() == HOT_PRIMARY_WATER.source.get();
    }

    /** client: fluid blocks use forge:fluid models (blockstates <id>_block_sqc), the level property is ignored */
    @net.minecraftforge.fml.common.Mod.EventBusSubscriber(modid = NuclearSQ.MODID, value = net.minecraftforge.fml.relauncher.Side.CLIENT)
    public static final class ClientSetup {
        @net.minecraftforge.fml.common.eventhandler.SubscribeEvent
        public static void onModels(net.minecraftforge.client.event.ModelRegistryEvent event) {
            for (Entry e : ALL) {
                if (e.block == null) continue;
                final net.minecraft.client.renderer.block.model.ModelResourceLocation mrl =
                        new net.minecraft.client.renderer.block.model.ModelResourceLocation(new ResourceLocation(NuclearSQ.MODID, e.id + "_block_sqc"), "normal");
                net.minecraftforge.client.model.ModelLoader.setCustomStateMapper(e.block.get(), new net.minecraft.client.renderer.block.statemap.StateMapperBase() {
                    @Override
                    protected net.minecraft.client.renderer.block.model.ModelResourceLocation getModelResourceLocation(net.minecraft.block.state.IBlockState state) { return mrl; }
                });
            }
        }
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
