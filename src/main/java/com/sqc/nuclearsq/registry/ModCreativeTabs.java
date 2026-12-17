package com.sqc.nuclearsq.registry;

import com.sqc.nuclearsq.progression.ProgressionBookItem;

import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.NonNullList;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.compat.reg.DeferredItem;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;

/** the original's single "SQ Nuclear" creative tab with its grouped layout, as a 1.12 CreativeTabs (NuclearSQ.TAB) */
public final class ModCreativeTabs {
    private ModCreativeTabs() {}

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NuclearSQ.MODID);

    public static final DeferredItem<Item> SPACER = ITEMS.registerSimpleItem("spacer_sqc");
    private static final DeferredItem<Item> H_MANUFACTURING = ITEMS.registerSimpleItem("header_manufacturing_sqc");
    private static final DeferredItem<Item> H_CHEMISTRY = ITEMS.registerSimpleItem("header_chemistry_sqc");
    private static final DeferredItem<Item> H_ROBOTICS = ITEMS.registerSimpleItem("header_robotics_sqc");
    private static final DeferredItem<Item> H_COMPUTING = ITEMS.registerSimpleItem("header_computing_sqc");
    private static final DeferredItem<Item> H_ENERGY = ITEMS.registerSimpleItem("header_energy_sqc");
    private static final DeferredItem<Item> H_REACTOR = ITEMS.registerSimpleItem("header_reactor_sqc");
    private static final DeferredItem<Item> H_PROTECTION = ITEMS.registerSimpleItem("header_protection_sqc");
    private static final DeferredItem<Item> H_WEAPONS = ITEMS.registerSimpleItem("header_weapons_sqc");

    public static final DeferredItem<Item> PROGRESSION_BOOK = ITEMS.register("progression_book_sqc",
            () -> new ProgressionBookItem(new com.sqc.nuclearsq.compat.reg.ItemProps().stacksTo(1)));

    /** 1.21 Out over the 1.12 item list */
    private static final class Out {
        final NonNullList<ItemStack> list;
        Out(NonNullList<ItemStack> l) { list = l; }
        void accept(Object o) {
            ItemStack st = o instanceof ItemStack ? (ItemStack) o : o instanceof Block ? new ItemStack((Block) o) : o instanceof Item ? new ItemStack((Item) o) : ItemStack.EMPTY;
            if (!st.isEmpty()) list.add(st);
        }
    }

    private static int count;
    private static int spacerId;

    private static void pad(Out out, String group) {
        ItemStack st = new ItemStack(SPACER.get());
        final int n = spacerId++;
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("n", n);
        if (group != null) tag.setString("g", group);
        st.setTagCompound(tag);
        out.accept(st);
    }

    private static Object b(String id) { return CatalogRegistry.BLOCK_ITEM_MAP.get(id).get(); }
    private static Object i(String id) { return CatalogRegistry.ITEM_MAP.get(id).get(); }
    private static Object kit(String id) { return com.sqc.nuclearsq.kit.KitRegistry.KITS.get(id).get(); }

    private static void section(Out out, DeferredItem<Item> header, Object... items) {
        while (count % 9 != 0) { pad(out, null); count++; }
        String group = header.getId().getPath().replace("header_", "").replace("_sqc", "");
        out.accept(header.get()); count++;
        while (count % 9 != 0) { pad(out, group); count++; }
        for (Object it : items) { out.accept(it); count++; }
    }

    private static void row(Out out) {
        while (count % 9 != 0) { pad(out, null); count++; }
    }

    private static void groups(Out out, DeferredItem<Item> header, java.util.List<java.util.List<Object>> groups) {
        section(out, header);
        for (java.util.List<Object> g : groups) {
            row(out);
            for (Object it : g) { out.accept(it); count++; }
        }
    }

    /** NuclearSQ.TAB: label "nuclearsq.main" -> lang key itemGroup.nuclearsq.main */
    public static final class MainTab extends CreativeTabs {
        public MainTab() { super("nuclearsq.main"); }
        @Override public ItemStack createIcon() { return new ItemStack(ReactorRegistry.FUEL_ROD_BLOCK_ITEM.get()); }
        @Override public void displayAllRelevantItems(NonNullList<ItemStack> list) { fill(new Out(list)); }
        /** 1.21 CreativeModeTab.getDisplayItems(): the tab's full ordered list (headers + spacers included) */
        public java.util.List<ItemStack> getDisplayItems() { NonNullList<ItemStack> l = NonNullList.create(); displayAllRelevantItems(l); return l; }
        public void buildContents(Object params) {}
    }

    public static final java.util.function.Supplier<MainTab> TAB = () -> (MainTab) NuclearSQ.TAB;

    private static void fill(Out out) {
                count = 0;
                spacerId = 0;
                java.util.List<Object> assembly = new java.util.ArrayList<>(java.util.List.of(PROGRESSION_BOOK.get(),
                        com.sqc.nuclearsq.transport.TransportRegistry.WRENCH.get(), com.sqc.nuclearsq.transport.TransportRegistry.PIPE_FILTER.get(),
                        kit("small_parts_assembler"), AssemblyRegistry.ASSEMBLER_ITEM.get(), kit("equipment_assembler"), kit("heavy_assembler"),
                        kit("component_assembler"), kit("particle_assembler")));
                assembly.addAll(com.sqc.nuclearsq.particle.ParticleRegistry.UPGRADES.values().stream().map(d -> (Object) d.get()).collect(java.util.stream.Collectors.toList()));
                assembly.addAll(com.sqc.nuclearsq.particle.ParticleRegistry.CARDS.stream().map(d -> (Object) d.get()).collect(java.util.stream.Collectors.toList()));
                java.util.List<Object> metal = new java.util.ArrayList<>(java.util.List.of(kit("ore_mill"), kit("hammer_mill"), kit("plate_mill"), kit("foundry")));
                metal.addAll(ResourceRegistry.tabItems());
                metal.addAll(FusionRegistry.tabItems());
                metal.addAll(java.util.List.of(ReactorRegistry.IRON_DUST.get(), ReactorRegistry.GOLD_DUST.get(), ReactorRegistry.COPPER_DUST.get(),
                        i("zirconium_dust_sqc"), i("zirconium_ingot_sqc"), i("coke_sqc")));
                java.util.List<Object> plant = new java.util.ArrayList<>();
                plant.add(MultiblockRegistry.TURBINE_CONTROLLER_ITEM.get());
                for (com.sqc.nuclearsq.machine.big.BigMachine m : com.sqc.nuclearsq.machine.big.BigMachine.values()) {
                    if (m == com.sqc.nuclearsq.machine.big.BigMachine.REACTOR_ASSEMBLER || m == com.sqc.nuclearsq.machine.big.BigMachine.COAL_GENERATOR
                            || m == com.sqc.nuclearsq.machine.big.BigMachine.SMALL_PARTS_ASSEMBLER
                            || m == com.sqc.nuclearsq.machine.big.BigMachine.MICRO_ASSEMBLER
                            || m == com.sqc.nuclearsq.machine.big.BigMachine.EQUIPMENT_ASSEMBLER
                            || m == com.sqc.nuclearsq.machine.big.BigMachine.EXO_STATION) continue;
                    plant.add(BigMachineRegistry.CONTROLLER_ITEMS.get(m).get());
                }
                BigMachineRegistry.PORT_ITEMS.values().forEach(it -> plant.add(it.get()));
                java.util.List<Object> chest = new java.util.ArrayList<>(); // LATER(stage3): future chest + upgrades
                chest.addAll(java.util.List.of(TestSourceRegistry.ENERGY_SOURCE_ITEM.get(), TestSourceRegistry.FLUID_SOURCE_ITEM.get()));
                groups(out, H_MANUFACTURING, java.util.List.of(assembly, metal,
                        com.sqc.nuclearsq.module.ModuleRegistry.ITEM.values().stream().map(d -> (Object) d.get()).collect(java.util.stream.Collectors.toList()),
                        java.util.List.of(i("zircaloy_sheet_sqc"), i("steel_sheet_sqc"), i("iron_plate_sqc"), i("copper_plate_sqc"), i("gold_plate_sqc"), i("reactor_plate_sqc"),
                                i("osmium_heat_plate_sqc"), i("obsidian_composite_plate_sqc"), i("atomic_hull_plate_sqc"),
                                i("glass_seal_sqc"), i("hdpe_seal_sqc"), i("lead_shielding_sqc")),
                        java.util.List.of(i("uranium_core_sqc"), i("fluorite_cooling_core_sqc"), i("plutonium_core_sqc"),
                                i("mox_core_sqc"), i("carbon_filter_sqc"), i("boric_acid_sqc"), i("ion_resin_sqc"), i("spent_resin_sqc"), ReactorRegistry.RECOMBINER_ITEM.get(), ReactorRegistry.XENON_FILTER_ITEM.get(),
                                i("control_board_1_sqc"), i("control_board_2_sqc"), i("control_board_3_sqc")),
                        java.util.List.of(i("copper_coil_sqc"), i("andesite_housing_sqc"), i("brass_bearing_sqc"), i("glowstone_conductor_sqc")),
                        java.util.List.of(i("superconducting_coil_sqc"), i("first_wall_tile_sqc"), i("worn_wall_tile_sqc"), i("lithium_pellet_sqc"),
                                i("plasma_optimizer_sqc")),
                        java.util.List.of(b("vent_grille_sqc"), b("heat_exchanger_sqc"), b("active_cooler_sqc"),
                                b("translator_basic_sqc"), b("translator_brass_sqc"), b("translator_composite_sqc"),
                                b("moderator_coal_sqc"), b("moderator_carbon_sqc"), b("moderator_obsidian_sqc"),
                                b("pump_basic_sqc"), b("pump_electric_sqc"), b("pump_high_pressure_sqc"), b("pump_sodium_sqc"),
                                b("pressure_chamber_sqc"), b("pressure_chamber_reinforced_sqc"), b("pressure_chamber_hardened_sqc"),
                                ReactorRegistry.CASING_ITEM.get()),
                        java.util.List.of(b("steam_purifier_sqc"), b("turbine_basic_sqc"), b("turbine_brass_rotor_sqc"), b("turbine_steel_blades_sqc"),
                                b("condenser_sqc"), b("cooling_tower_segment_sqc"), b("cooling_tower_plated_sqc"), b("cooling_tower_hardened_sqc"),
                                b("water_treatment_sqc"), b("feedwater_pump_sqc"), b("water_inlet_sqc")),
                        plant, chest));
                groups(out, H_CHEMISTRY, java.util.List.of(
                        java.util.List.of(kit("acid_plant"), ModFluids.SULFURIC_ACID.bucket.get(), kit("leaching_plant"), ReactorRegistry.URANIUM_FRAGMENT.get(), ReactorRegistry.URANIUM_SLUDGE.get(),
                                ReactorRegistry.YELLOWCAKE.get(), kit("uf6_converter"), ReactorRegistry.UF6_CYLINDER.get(), kit("enrichment_centrifuge"), ReactorRegistry.ENRICHED_URANIUM.get(),
                                i("depleted_uranium_sqc"), ReactorRegistry.URANIUM_OXIDE_DUST.get(), ReactorRegistry.URANIUM_OXIDE.get(), kit("pellet_factory"), ReactorRegistry.URANIUM_PELLET.get(),
                                ReactorRegistry.FUEL_ROD.get()),
                        java.util.List.of(kit("boric_acid_plant"), kit("ion_exchanger"), kit("heavy_water_plant"), i("heavy_water_cell_sqc"), kit("electrolyzer"), kit("fuel_cell"),
                                i("glass_canister_sqc"), i("lubricant_sqc")),
                        java.util.List.of(kit("reprocessing_plant"), kit("slag_crusher"), kit("vitrification_plant")),
                        java.util.List.of(com.sqc.nuclearsq.oil.OilRegistry.WELL_ITEM.get(), kit("oil_derrick"), kit("distillation_column"), kit("cracker"), kit("polymer_plant"),
                                i("rubber_sqc"), i("rubber_seal_sqc"), i("photoresist_sqc"), kit("gas_generator"), kit("fluid_buffer"))));
                // LATER(stage3): robotics / nanobot / exo items (H_ROBOTICS section)
                java.util.List<Object> data = new java.util.ArrayList<>();
                com.sqc.nuclearsq.data.DataRegistry.blocks().stream()
                        .filter(d -> d != com.sqc.nuclearsq.data.DataRegistry.AREA_MONITOR && d != com.sqc.nuclearsq.data.DataRegistry.AREA_SENSOR)
                        .forEach(d -> data.add(d.get()));
                data.addAll(java.util.List.of(kit("control_desk"), CatalogRegistry.NET_SCANNER.get()));  // LATER(stage3): image monitor
                java.util.List<Object> storage = new java.util.ArrayList<>(java.util.List.of(kit("server_rack_small"), kit("server_rack"), kit("server_rack_large"),
                        kit("compute_cluster")));
                com.sqc.nuclearsq.storage.StorageRegistry.drives().forEach(d -> storage.add(d.get()));
                for (var cpu : com.sqc.nuclearsq.storage.StorageRegistry.CPU_MODULES) storage.add(cpu.get());
                for (var ram : com.sqc.nuclearsq.storage.StorageRegistry.RAM_MODULES) storage.add(ram.get());
                storage.addAll(java.util.List.of(com.sqc.nuclearsq.storage.StorageRegistry.QUANTUM_MODULE.get(),
                        com.sqc.nuclearsq.storage.StorageRegistry.TERMINAL.get(), com.sqc.nuclearsq.storage.StorageRegistry.MONITOR.get(),
                        com.sqc.nuclearsq.storage.StorageRegistry.CRAFTING_TERMINAL.get(), com.sqc.nuclearsq.storage.StorageRegistry.ITEM_PORT.get(),
                        // LATER(stage3): crate + upgrades
                        com.sqc.nuclearsq.storage.StorageRegistry.WIFI_ADAPTER.get(), com.sqc.nuclearsq.storage.StorageRegistry.WIFI_ANTENNA.get(),
                        com.sqc.nuclearsq.storage.StorageRegistry.WIFI_ANTENNA_SECTOR.get(), com.sqc.nuclearsq.storage.StorageRegistry.WIFI_ANTENNA_DISH.get(),
                        com.sqc.nuclearsq.storage.StorageRegistry.WIFI_ANTENNA_QUANTUM.get(),
                        com.sqc.nuclearsq.storage.StorageRegistry.WIFI_TERMINAL.get(), com.sqc.nuclearsq.storage.StorageRegistry.ASSEMBLER_TEMPO.get()));
                groups(out, H_COMPUTING, java.util.List.of(
                        java.util.List.of(kit("chemical_lab"), i("silicon_raw_sqc"), i("silicon_pure_sqc"), i("silicon_wafer_sqc"), i("chip_1_sqc"), i("chip_2_sqc"), i("chip_3_sqc"),
                                kit("micro_assembler"), kit("clean_room"), kit("pattern_rack"), com.sqc.nuclearsq.storage.StorageRegistry.PATTERN_CARD.get(),
                                kit("compute_assembler"), kit("quantum_computer")),
                        data, storage));  // LATER(stage3): economy + apps row
                java.util.List<Object> grid = new java.util.ArrayList<>();
                com.sqc.nuclearsq.transport.TransportRegistry.BLOCK_ITEMS.forEach(d -> grid.add(d.get()));
                grid.addAll(java.util.List.of(kit("battery_small"), kit("battery_medium"), kit("battery_large")));
                grid.addAll(com.sqc.nuclearsq.transport.GridRegistry.tabItems());
                grid.add(kit("substation"));
                var pgTerminal = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.util.ResourceLocation(com.sqc.nuclearsq.NuclearSQ.MODID, "powergrid_terminal_sqc"));
                if (pgTerminal != null && pgTerminal != net.minecraft.init.Items.AIR) grid.add(pgTerminal);
                groups(out, H_ENERGY, java.util.List.of(
                        java.util.List.of(kit("coal_generator"), PowerRegistry.COAL_CARDS.get(0).get(), PowerRegistry.COAL_CARDS.get(1).get(),
                                PowerRegistry.COAL_CARDS.get(2).get(), PowerRegistry.SOLAR_PANEL_ITEM.get(), PowerRegistry.SOLAR_COLLECTOR_ITEM.get(), kit("solar_field"),
                                kit("wind_turbine_small"), kit("wind_turbine_medium"), kit("wind_turbine_large"),
                                PowerRegistry.RTG_ITEM.get(), PowerRegistry.ISOTOPE_CAPSULE.get(), PowerRegistry.PLUTONIUM_CAPSULE.get(), PowerRegistry.STRONTIUM_CAPSULE.get()),
                        grid));
                java.util.List<Object> loop = new java.util.ArrayList<>(java.util.List.of(
                        kit("control_rod_drive"), kit("steam_generator"), kit("pressurizer"),
                        kit("steam_purifier"), kit("steam_separator"), kit("steam_dryer"), kit("reheater"),
                        kit("turbine"), MultiblockRegistry.SHAFT_COUPLING_ITEM.get()));
                var createOut = net.minecraftforge.fml.common.registry.ForgeRegistries.ITEMS.getValue(
                        new net.minecraft.util.ResourceLocation(com.sqc.nuclearsq.NuclearSQ.MODID, "create_shaft_output_sqc"));
                if (createOut != null && createOut != net.minecraft.init.Items.AIR) loop.add(createOut);
                loop.addAll(java.util.List.of(kit("shaft_generator"),
                        kit("condenser"), kit("cooling_tower_large"), kit("cooling_tower_xl"),
                        kit("intake_pump"), com.sqc.nuclearsq.transport.TransportRegistry.BIG_PIPE_ITEM.get(),
                        kit("water_treatment"), i("filter_residue_sqc"), kit("feedwater_heater"),
                        kit("feedwater_pump"), kit("main_coolant_pump"), kit("high_pressure_pump"),
                        kit("containment"), kit("relief_tank"), kit("emergency_cooling"), kit("high_pressure_injection"),
                        ModFluids.COOLANT.bucket.get(), ModFluids.SODIUM_COOLANT.bucket.get(), ModFluids.CRYO_COOLANT.bucket.get(), ModFluids.HOT_COOLANT.bucket.get(),
                        ModFluids.FEEDWATER.bucket.get(), ModFluids.PREHEATED_FEEDWATER.bucket.get()));
                groups(out, H_REACTOR, java.util.List.of(
                        java.util.List.of(ReactorRegistry.FUEL_ROD_BLOCK_ITEM.get(), ReactorRegistry.FUEL_ROD_HEAD_ITEM.get(),
                                ReactorRegistry.FUEL_ROD_BLOCK_REINFORCED_ITEM.get(), ReactorRegistry.FUEL_ROD_HEAD_REINFORCED_ITEM.get(),
                                ReactorRegistry.FUEL_ROD_BLOCK_HARDENED_ITEM.get(), ReactorRegistry.FUEL_ROD_HEAD_HARDENED_ITEM.get(),
                                ReactorRegistry.FUEL_ROD_BLOCK_EXPERIMENTAL_ITEM.get(), ReactorRegistry.FUEL_ROD_HEAD_EXPERIMENTAL_ITEM.get()),
                        loop,
                        java.util.List.of(kit("spent_fuel_rack"), SpentFuelRegistry.SPENT_FUEL.get(), SpentFuelRegistry.LARGE_CASTOR_ITEM.get(),
                                kit("fast_breeder"), i("breeder_blanket_sqc"), i("bred_blanket_sqc"), i("plutonium_oxide_sqc"),
                                i("neptunium_oxide_sqc"), i("neptunium_blanket_sqc"), i("bred_neptunium_sqc"), i("plutonium_238_oxide_sqc"),
                                kit("waste_repository")),
                        java.util.List.of(kit("deuterium_separator"), kit("fusion_reactor"))));
                java.util.List<Object> prot = new java.util.ArrayList<>(java.util.List.of(CatalogRegistry.GEIGER_COUNTER.get(),
                        com.sqc.nuclearsq.data.DataRegistry.AREA_MONITOR.get(), com.sqc.nuclearsq.data.DataRegistry.AREA_SENSOR.get(),
                        CatalogRegistry.ANTI_RAD.get()));
                prot.addAll(com.sqc.nuclearsq.radiation.ProtectionRegistry.tabItems());
                prot.addAll(java.util.List.of(com.sqc.nuclearsq.door.DoorRegistry.CONTROLLER_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.HANGAR_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.AIRLOCK_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.VAULT_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.SECTIONAL_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.GRILLE_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.FOLDING_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.LAB_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.GLASS_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.SHIELD_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.COLD_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.CAGE_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.SLIDE_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.INDUSTRIAL_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.PERFORATED_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.SPEED_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.LIFT_PANEL_ITEM.get(), com.sqc.nuclearsq.door.DoorRegistry.AIRLOCK_ITEM.get()));
                section(out, H_PROTECTION, prot.toArray(new Object[0]));
                section(out, H_WEAPONS, kit("weapons_processing"), i("plutonium_metal_sqc"), i("weapons_plutonium_core_sqc"),
                        BombRegistry.BOMB_ITEM.get(), BombRegistry.LARGE_BOMB_ITEM.get(), BombRegistry.TSAR_BOMB_ITEM.get(), AssemblyRegistry.DETONATOR_ITEM.get());
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
