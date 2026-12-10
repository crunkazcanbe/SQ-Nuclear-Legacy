package com.sqc.nuclearsq;

import com.sqc.nuclearsq.compat.net.PacketDistributor;
import com.sqc.nuclearsq.compat.net.RegisterPayloadHandlersEvent;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import com.sqc.nuclearsq.registry.ModRegistries;
import com.sqc.nuclearsq.registry.ResourceRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * SQ Nuclear for Minecraft 1.12.2 - a port of SQ Nuclear by SideQuestChris (MIT, github.com/SideQuestServer/SQ-Nuclear).
 * Same textures, models, GUIs and behaviour; 1.21 APIs are provided by com.sqc.nuclearsq.compat.
 */
@Mod(modid = NuclearSQ.MODID, name = "SQ Nuclear", version = "0.1.1", dependencies = "required-after:geckolib3")
public class NuclearSQ {
    public static final String MODID = "nuclearsq";
    @Mod.Instance(MODID) public static NuclearSQ INSTANCE;
    public static final Logger LOG = LogManager.getLogger("SQ Nuclear");
    public static final Logger LOGGER = LOG;

    /** the original's grouped creative tab (registry/ModCreativeTabs) */
    public static final CreativeTabs TAB = new com.sqc.nuclearsq.registry.ModCreativeTabs.MainTab();

    public NuclearSQ() {
        // same order as the original constructor: every DeferredRegister records itself for RegistryBridge
        ModRegistries.register(IEventBus.MOD);
    }

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent e) {
        software.bernie.geckolib3.GeckoLib.initialize();   // GeckoLib 3 (1.12) needs every mod using it to initialize it
        NuclearConfig.SPEC.load(new java.io.File(e.getModConfigurationDirectory(), "nuclearsq-common.cfg"));
        if (e.getSide().isClient()) NuclearClientConfig.SPEC.load(new java.io.File(e.getModConfigurationDirectory(), "nuclearsq-client.cfg"));
        com.sqc.nuclearsq.network.ModNetwork.register(new RegisterPayloadHandlersEvent());
        PacketDistributor.init();
        com.sqc.nuclearsq.compat.reg.RegistryBridge.resolveAll(com.sqc.nuclearsq.compat.reg.Registries.MENU);
        IEventBus.MOD.post(new com.sqc.nuclearsq.compat.cap.RegisterCapabilitiesEvent());
        com.sqc.nuclearsq.storage.ChunkTickets.init();
        if (e.getSide().isClient()) com.sqc.nuclearsq.client.NuclearClientInit.preInit();
        LOG.info("SQ Nuclear 1.12.2 port (original by SideQuestChris, MIT)");
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent e) {
        com.sqc.nuclearsq.registry.OreGen.register();
        com.sqc.nuclearsq.compat.recipe.VanillaRecipes.init();   // ore dictionary names + the original's crafting/smelting JSON
        if (e.getSide().isClient()) com.sqc.nuclearsq.client.NuclearClientInit.init();
    }

    /** commands + datapack-style game data (config/nuclearsq/data overrides) */
    @Mod.EventHandler
    public void serverStarting(net.minecraftforge.fml.common.event.FMLServerStartingEvent e) {
        com.sqc.nuclearsq.machine.AccessCommands.register(e);
        com.sqc.nuclearsq.command.NuclearCommands.register(e);
        com.sqc.nuclearsq.gamedata.GameData.reload(net.minecraftforge.fml.common.Loader.instance().getConfigDir());
    }

    @Mod.EventHandler
    public void serverStopping(net.minecraftforge.fml.common.event.FMLServerStoppingEvent e) {
        com.sqc.nuclearsq.radiation.RadiationManager.onServerStopping(e);
    }

    @Mod.EventHandler
    public void serverStopped(net.minecraftforge.fml.common.event.FMLServerStoppedEvent e) {
        com.sqc.nuclearsq.radiation.RadiationDebug.onServerStopped(e);
        com.sqc.nuclearsq.kit.KitMarks.clear();
        com.sqc.nuclearsq.kit.LegacyResize.clear();
    }
}
