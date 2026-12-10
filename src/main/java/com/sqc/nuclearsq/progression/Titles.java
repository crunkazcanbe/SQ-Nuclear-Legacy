package com.sqc.nuclearsq.progression;
import com.sqc.nuclearsq.compat.reg.BuiltInRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import com.sqc.nuclearsq.compat.dfu.Codec;
import com.sqc.nuclearsq.NuclearSQ;

import net.minecraft.util.ResourceLocation;
import net.minecraft.block.Block;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.item.ItemStack;
import net.minecraft.init.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.entity.player.EntityPlayerMP;
import com.sqc.nuclearsq.compat.reg.IEventBus;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import com.sqc.nuclearsq.compat.attach.AttachmentType;
import com.sqc.nuclearsq.compat.reg.DeferredRegister;
import com.sqc.nuclearsq.compat.reg.NeoForgeRegistries;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class Titles {
    private Titles() {}

    private static final DeferredRegister<AttachmentType<?>> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NuclearSQ.MODID);

    public static final Supplier<AttachmentType<String>> SELECTED = TYPES.register("selected_title",
            () -> AttachmentType.<String>builder(() -> "").serialize(Codec.STRING).copyOnDeath().build());

    public static final Supplier<AttachmentType<Integer>> CLEAN = TYPES.register("clean_power_built",
            () -> AttachmentType.<Integer>builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    public static final Supplier<AttachmentType<Integer>> FOSSIL = TYPES.register("fossil_power_built",
            () -> AttachmentType.<Integer>builder(() -> 0).serialize(Codec.INT).copyOnDeath().build());

    public static final Supplier<AttachmentType<Long>> POWER_FE = TYPES.register("power_fe_total",
            () -> AttachmentType.<Long>builder(() -> 0L).serialize(Codec.LONG).copyOnDeath().build());

    public static final Supplier<AttachmentType<Boolean>> HIGH_DOSE = TYPES.register("high_dose_reached",
            () -> AttachmentType.<Boolean>builder(() -> false).serialize(Codec.BOOL).build());

    public static final double SURVIVOR_LOW_SV = 0.05;

    public static final long POWER_BARON_FE = 1_000_000_000L;

    public static final long DATA_HOARDER_ITEMS = 100_000L;

    public static final int POWER_RANK = 5;

    public static final Set<String> FOSSIL_MACHINES = Set.of("coal_generator", "gas_generator");

    public static final Set<String> CLEAN_MACHINES = Set.of("solar_field", "solar_panel", "wind_turbine_small", "wind_turbine_medium",
            "wind_turbine_large", "rtg", "turbine", "shaft_generator", "fuel_cell", "fusion_reactor");

    public static final Set<String> CHEM_MACHINES = Set.of("acid_plant", "polymer_plant", "oil_derrick", "distillation_column",
            "cracker", "gas_generator", "fluid_buffer");

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
    }

    private static final int[] STREAK_HOURS = {1, 10, 24, 100};

    public static List<String> ids() {
        List<String> out = new ArrayList<>(List.of("upcoming_engineer", "constructor", "first_power", "chemist",
                "environmental_engineer", "coal_mogul", "reactor_start", "reactor_newcomer", "reactor_operator", "turbine_power",
                "oil_baron", "fusion_pioneer", "waste_manager", "breeder", "chip_maker", "data_hoarder", "banker", "decon_specialist",
                "survey_pilot", "auctioneer", "iron_man", "survivor", "power_baron"));
        for (var s : AchievementTree.STAGES) out.add("stage_" + s.key());
        for (var l : LineTrees.LINES) out.add("line_" + l.key());
        for (int h : STREAK_HOURS) out.add("streak_" + h + "h");
        return out;
    }

    public static boolean has(EntityPlayerMP p, String id) {
        return GuideProgress.known(p, "title:" + id);
    }

    private static boolean reached(EntityPlayerMP p, String id) {
        var ms = com.sqc.nuclearsq.compat.attach.Attachments.get(p, GuideProgress.MILESTONES.get());
        int clean = com.sqc.nuclearsq.compat.attach.Attachments.get(p, CLEAN.get()), fossil = com.sqc.nuclearsq.compat.attach.Attachments.get(p, FOSSIL.get());
        return switch (id) {
            case "upcoming_engineer" -> false;
            case "constructor" -> ms.stream().anyMatch(k -> k.startsWith("formed:"));
            case "chemist" -> ms.stream().anyMatch(k -> k.startsWith("formed:") && CHEM_MACHINES.contains(k.substring(7)));
            case "environmental_engineer" -> clean + fossil >= POWER_RANK && clean > fossil;
            case "coal_mogul" -> clean + fossil >= POWER_RANK && fossil > clean;
            case "first_power" -> ms.stream().anyMatch(k -> k.startsWith("power:"));
            case "reactor_start" -> ms.contains("reactor_power");
            case "reactor_newcomer" -> Streak.total(p) >= 5 * 1200;
            case "reactor_operator" -> Streak.total(p) >= 72000;
            case "turbine_power" -> ms.contains("power:turbine");
            case "oil_baron" -> ms.contains("rank:oil");
            case "fusion_pioneer" -> ms.contains("rank:fusion");
            case "waste_manager" -> ms.contains("rank:waste");
            case "breeder" -> ms.contains("rank:breeder");
            case "chip_maker" -> ms.contains("rank:chip");
            case "data_hoarder" -> ms.contains("rank:storage");
            case "banker" -> ms.contains("rank:bank");
            case "decon_specialist" -> ms.contains("rank:decon");
            case "survey_pilot" -> ms.contains("rank:survey");
            case "auctioneer" -> ms.contains("rank:auction");
            case "iron_man" -> false; // LATER(stage3): exo modules (ExoEvents.level) are set aside
            case "survivor" -> survived(p);
            case "power_baron" -> com.sqc.nuclearsq.compat.attach.Attachments.get(p, POWER_FE.get()) >= POWER_BARON_FE;
            default -> id.startsWith("streak_") ? Streak.ticks(p) >= Integer.parseInt(id.substring(7, id.length() - 1)) * 72000
                    : id.startsWith("line_") ? lineBuilt(p, id.substring("line_".length()))
                    : stageBuilt(p, id.substring("stage_".length()));
        };
    }

    private static boolean stageBuilt(EntityPlayerMP p, String stage) {
        var nodes = AchievementTree.NODES;
        boolean in = false;
        for (int k = 0; k < nodes.size(); k++) {
            var st = AchievementTree.stageAt(k);
            if (st != null) in = st.key().equals(stage);
            if (!in) continue;
            boolean built = false;
            for (String item : AchievementTree.proofItems(nodes.get(k))) built |= Discovered.known(p, item);
            if (!built) return false;
        }
        return true;
    }

    private static boolean lineBuilt(EntityPlayerMP p, String key) {
        for (var l : LineTrees.LINES) {
            if (!l.key().equals(key)) continue;
            for (var b : l.blocks())
                for (String k : b.keys()) {
                    boolean built = false;
                    for (String item : AchievementTree.proofItems(AchievementTree.NODES.get(AchievementTree.index(k)))) built |= Discovered.known(p, item);
                    if (!built) return false;
                }
            return true;
        }
        return false;
    }

    public static ITextComponent name(String id) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq." + id);
    }

    public static boolean check(EntityPlayerMP p) {
        boolean any = false;
        for (String id : ids()) if (!has(p, id) && reached(p, id)) any |= earn(p, id);
        return any;
    }

    private static boolean earn(EntityPlayerMP p, String id) {
        if (!GuideProgress.award(p, "title:" + id)) return false;
        if (p.connection != null) p.sendMessage(new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.earned", name(id)).withStyle(TextFormatting.GOLD));
        if (com.sqc.nuclearsq.compat.attach.Attachments.get(p, SELECTED.get()).isEmpty()) select(p, id);
        reward(p, id);
        return true;
    }

    public static boolean join(EntityPlayerMP p) {
        return earn(p, "upcoming_engineer");
    }

    private static boolean survived(EntityPlayerMP p) {
        double dose = com.sqc.nuclearsq.compat.attach.Attachments.get(p, com.sqc.nuclearsq.radiation.RadiationAttachments.DOSE.get());
        if (p.isEntityAlive() && dose >= com.sqc.nuclearsq.radiation.RadiationValues.SV_DAMAGE) com.sqc.nuclearsq.compat.attach.Attachments.set(p, HIGH_DOSE.get(), true);
        return p.isEntityAlive() && com.sqc.nuclearsq.compat.attach.Attachments.get(p, HIGH_DOSE.get()) && dose <= SURVIVOR_LOW_SV;
    }

    @javax.annotation.Nullable
    private static EntityPlayerMP online(net.minecraft.world.World world, @javax.annotation.Nullable java.util.UUID owner) {
        return owner == null || world.getMinecraftServer() == null ? null : world.getMinecraftServer().getPlayerList().getPlayerByUUID(owner);
    }

    public static void mark(net.minecraft.world.World world, @javax.annotation.Nullable java.util.UUID owner, String key) {
        EntityPlayerMP p = online(world, owner);
        if (p != null) mark(p, key);
    }

    public static boolean mark(EntityPlayerMP p, String key) {
        return !GuideProgress.known(p, key) && GuideProgress.award(p, key);
    }

    public static void power(net.minecraft.world.World world, @javax.annotation.Nullable java.util.UUID owner, long fe) {
        EntityPlayerMP p = online(world, owner);
        if (p != null) power(p, fe);
    }

    public static void power(EntityPlayerMP p, long fe) {
        if (fe > 0) com.sqc.nuclearsq.compat.attach.Attachments.set(p, POWER_FE.get(), com.sqc.nuclearsq.compat.attach.Attachments.get(p, POWER_FE.get()) + fe);
    }

    public static boolean placed(EntityPlayerMP p, Block b) {
        ResourceLocation key = BuiltInRegistries.BLOCK.getKey(b);
        if (!NuclearSQ.MODID.equals(key.getNamespace()) || !has(p, "first_power")) return false;
        String id = key.getPath().replace("_controller_sqc", "").replace("_sqc", "");
        boolean fossil = FOSSIL_MACHINES.contains(id);
        if (!fossil && !CLEAN_MACHINES.contains(id)) return false;
        var type = fossil ? FOSSIL : CLEAN;
        com.sqc.nuclearsq.compat.attach.Attachments.set(p, type.get(), com.sqc.nuclearsq.compat.attach.Attachments.get(p, type.get()) + 1);
        check(p);
        String sel = com.sqc.nuclearsq.compat.attach.Attachments.get(p, SELECTED.get()), lead = reached(p, "coal_mogul") ? "coal_mogul" : reached(p, "environmental_engineer") ? "environmental_engineer" : sel;
        if ((sel.equals("coal_mogul") || sel.equals("environmental_engineer")) && !sel.equals(lead)) select(p, lead);
        return true;
    }

    private static void reward(EntityPlayerMP p, String id) {
        if (!id.startsWith("stage_")) return;
        for (var item : List.of(Items.IRON_INGOT, net.minecraft.init.Items.IRON_INGOT /* no copper in 1.12 */, Items.REDSTONE)) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(item, 16));
        if (!id.equals("stage_" + AchievementTree.STAGES.get(AchievementTree.STAGES.size() - 1).key())) return;
        ItemStack trophy = new ItemStack(net.minecraft.item.Item.getItemFromBlock(net.minecraft.init.Blocks.GOLD_BLOCK));
        trophy.setStackDisplayName("\u00a7r" + new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.trophy").withStyle(s -> s.withItalic(false).withColor(TextFormatting.GOLD)).getFormattedText());
        ItemHandlerHelper.giveItemToPlayer(p, trophy);
    }

    public static void select(EntityPlayerMP p, String id) {
        com.sqc.nuclearsq.compat.attach.Attachments.set(p, SELECTED.get(), id);
        p.refreshDisplayName(); // 1.12 has no separate tab-list name refresh
    }

    private static ITextComponent prefixed(EntityPlayerMP p, ITextComponent name) {
        String id = com.sqc.nuclearsq.compat.attach.Attachments.get(p, SELECTED.get());
        if (id.isEmpty()) return name;
        return new com.sqc.nuclearsq.compat.gui.SqText.Literal("").append(new com.sqc.nuclearsq.compat.gui.SqText.Literal("[").append(name(id)).append("] ").withStyle(TextFormatting.GOLD)).append(name);
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase != net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END) return;
        if (e.player instanceof EntityPlayerMP sp && sp.ticksExisted % 100 == 21) check(sp);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP sp) join(sp);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onPlace(net.minecraftforge.event.world.BlockEvent.PlaceEvent e) {
        if (!(e.getPlayer() instanceof EntityPlayerMP sp)) return;
        if (!(e instanceof net.minecraftforge.event.world.BlockEvent.MultiPlaceEvent m)) {
            placed(sp, e.getPlacedBlock().getBlock());
            return;
        }
        for (net.minecraftforge.common.util.BlockSnapshot s : m.getReplacedBlockSnapshots()) placed(sp, e.getWorld().getBlockState(s.getPos()).getBlock());
    }

    @SubscribeEvent
    public static void onName(net.minecraftforge.event.entity.player.PlayerEvent.NameFormat e) {
        if (e.getEntity() instanceof EntityPlayerMP sp) e.setDisplayname(prefixed(sp, new net.minecraft.util.text.TextComponentString(e.getDisplayname())).getFormattedText());
    }

    // TODO(1.12): tab-list title prefix (PlayerEvent.TabListNameFormat does not exist in this Forge); chat name prefix works via NameFormat

    /** /nsqtitle (registered by NuclearCommands.register) */
    public static com.sqc.nuclearsq.compat.CmdTree.Node command() {
        return com.sqc.nuclearsq.compat.CmdTree.literal("nsqtitle")
                .executes(c -> {
                    EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(c.getSource());
                    var own = ids().stream().filter(i -> has(sp, i)).map(i -> i + " = " + name(i).getFormattedText()).toList();
                    com.sqc.nuclearsq.compat.Cmd.sendSuccess(c.getSource(), () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.list", own.isEmpty() ? "-" : String.join(", ", own)), false);
                    int min = Streak.ticks(sp) / 1200;
                    com.sqc.nuclearsq.compat.Cmd.sendSuccess(c.getSource(), () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.streak", min / 60, min % 60), false);
                    return own.size();
                })
                .then(com.sqc.nuclearsq.compat.CmdTree.argument("id", com.sqc.nuclearsq.compat.CmdTree.word())
                        .suggests(c -> ids().stream().filter(i -> com.sqc.nuclearsq.compat.Cmd.getPlayer(c.getSource()) != null && has(com.sqc.nuclearsq.compat.Cmd.getPlayer(c.getSource()), i)).toList())
                        .executes(c -> {
                            EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(c.getSource());
                            String id = c.getString("id");
                            if (!id.equals("none") && !(ids().contains(id) && has(sp, id))) {
                                com.sqc.nuclearsq.compat.Cmd.sendFailure(c.getSource(), new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.unknown"));
                                return 0;
                            }
                            select(sp, id.equals("none") ? "" : id);
                            com.sqc.nuclearsq.compat.Cmd.sendSuccess(c.getSource(), () -> new com.sqc.nuclearsq.compat.gui.SqText.Translatable("title.nuclearsq.selected", id.equals("none") ? "-" : name(id).getFormattedText()), false);
                            return 1;
                        }));
    }
}
