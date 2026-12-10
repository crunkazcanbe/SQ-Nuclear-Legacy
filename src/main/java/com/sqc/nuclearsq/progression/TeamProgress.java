package com.sqc.nuclearsq.progression;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.NuclearSQ;
import com.sqc.nuclearsq.compat.ftbteams.FtbTeamsCompat;

import net.minecraft.command.ICommandSender;
import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTBase;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = NuclearSQ.MODID)
public final class TeamProgress extends com.sqc.nuclearsq.compat.SqSavedData {
    private static final String KEY = "nuclearsq_team_progress";
    private static final com.sqc.nuclearsq.compat.SqSavedData.Factory<TeamProgress> FACTORY = new com.sqc.nuclearsq.compat.SqSavedData.Factory<>(TeamProgress::new, TeamProgress::load, null);

    public static final class Entry {
        public boolean single;
        public final Set<String> items = new LinkedHashSet<>();
        public final Set<String> milestones = new LinkedHashSet<>();
    }

    private final Map<UUID, Entry> teams = new HashMap<>();

    public static TeamProgress get(MinecraftServer server) {
        return com.sqc.nuclearsq.compat.SqSavedData.storage(server.getWorld(0)).computeIfAbsent(FACTORY, KEY);
    }

    public Entry entry(UUID team) {
        return teams.computeIfAbsent(team, k -> new Entry());
    }

    @Nullable
    public static UUID team(EntityPlayerMP p) {
        FtbTeamsCompat.Party party = FtbTeamsCompat.party(p.getUniqueID());
        return party == null ? null : party.id();
    }

    public static boolean shared(EntityPlayerMP p) {
        UUID t = team(p);
        return t != null && !get(p.server).entry(t).single;
    }

    public static boolean counts(EntityPlayerMP p, @Nullable UUID owner, boolean shared) {
        return owner == null || owner.equals(p.getUniqueID()) || shared && FtbTeamsCompat.sameTeam(owner, p.getUniqueID());
    }

    public static boolean merge(Entry e, Set<String> items, Set<String> milestones, boolean[] teamChanged) {
        int ti = e.items.size(), tm = e.milestones.size();
        e.items.addAll(items);
        for (String k : milestones) if (!k.startsWith("title:")) e.milestones.add(k);
        teamChanged[0] = e.items.size() != ti || e.milestones.size() != tm;
        int pi = items.size(), pm = milestones.size();
        items.addAll(e.items);
        milestones.addAll(e.milestones);
        return items.size() != pi || milestones.size() != pm;
    }

    public static void share(EntityPlayerMP p) {
        UUID t = team(p);
        if (t == null) return;
        TeamProgress d = get(p.server);
        Entry e = d.entry(t);
        if (e.single) return;
        Set<String> items = com.sqc.nuclearsq.compat.attach.Attachments.get(p, Discovered.ITEMS.get()), ms = com.sqc.nuclearsq.compat.attach.Attachments.get(p, GuideProgress.MILESTONES.get());
        int pi = items.size();
        boolean[] teamChanged = {false};
        if (merge(e, items, ms, teamChanged)) {
            com.sqc.nuclearsq.compat.attach.Attachments.set(p, Discovered.ITEMS.get(), items);
            com.sqc.nuclearsq.compat.attach.Attachments.set(p, GuideProgress.MILESTONES.get(), ms);
            if (items.size() != pi) Discovered.sync(p);
            GuideProgress.sync(p);
        }
        if (teamChanged[0]) d.setDirty();
    }

    @SubscribeEvent
    public static void onTick(net.minecraftforge.fml.common.gameevent.TickEvent.PlayerTickEvent e) {
        if (e.phase == net.minecraftforge.fml.common.gameevent.TickEvent.Phase.END && e.player instanceof EntityPlayerMP sp && sp.ticksExisted % 40 == 17) share(sp);
    }

    @SubscribeEvent
    public static void onLogin(net.minecraftforge.fml.common.gameevent.PlayerEvent.PlayerLoggedInEvent e) {
        if (e.player instanceof EntityPlayerMP sp) share(sp);
    }

    /** /nsqteam (registered by NuclearCommands.register) */
    public static com.sqc.nuclearsq.compat.CmdTree.Node command() {
        return com.sqc.nuclearsq.compat.CmdTree.literal("nsqteam")
                .then(com.sqc.nuclearsq.compat.CmdTree.literal("erfolge")
                        .executes(c -> mode(c, null))
                        .then(com.sqc.nuclearsq.compat.CmdTree.literal("geteilt").executes(c -> mode(c, false)))
                        .then(com.sqc.nuclearsq.compat.CmdTree.literal("einzeln").executes(c -> mode(c, true))))
                .then(com.sqc.nuclearsq.compat.CmdTree.literal("achievements")
                        .executes(c -> mode(c, null))
                        .then(com.sqc.nuclearsq.compat.CmdTree.literal("shared").executes(c -> mode(c, false)))
                        .then(com.sqc.nuclearsq.compat.CmdTree.literal("individual").executes(c -> mode(c, true))));
    }

    private static ITextComponent msg(String key) {
        return new com.sqc.nuclearsq.compat.gui.SqText.Translatable("commands.nuclearsq.team.progress." + key);
    }

    private static int mode(com.sqc.nuclearsq.compat.CmdTree.Ctx c, @Nullable Boolean single) throws net.minecraft.command.CommandException {
        EntityPlayerMP sp = com.sqc.nuclearsq.compat.Cmd.getPlayerOrException(c.getSource());
        FtbTeamsCompat.Party party = FtbTeamsCompat.party(sp.getUniqueID());
        if (party == null) {
            com.sqc.nuclearsq.compat.Cmd.sendFailure(c.getSource(), msg("noteam"));
            return 0;
        }
        TeamProgress d = get(sp.server);
        Entry e = d.entry(party.id());
        if (single != null) {
            if (!party.owner().equals(sp.getUniqueID()) && !com.sqc.nuclearsq.compat.M12.hasPermissions(sp, 2)) {
                com.sqc.nuclearsq.compat.Cmd.sendFailure(c.getSource(), msg("notowner"));
                return 0;
            }
            e.single = single;
            d.setDirty();
            if (!single) share(sp);
        }
        com.sqc.nuclearsq.compat.Cmd.sendSuccess(c.getSource(), () -> msg(e.single ? "single" : "shared"), false);
        return 1;
    }

    private static NBTTagList list(Set<String> s) {
        NBTTagList l = new NBTTagList();
        for (String k : s) l.appendTag(new net.minecraft.nbt.NBTTagString(k));
        return l;
    }

    public static TeamProgress load(NBTTagCompound tag, HolderLookup.Provider registries) {
        TeamProgress d = new TeamProgress();
        NBTTagList list = tag.getTagList("teams", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            Entry e = d.entry(t.getUniqueId("id"));
            e.single = t.getBoolean("single");
            NBTTagList il = t.getTagList("items", net.minecraftforge.common.util.Constants.NBT.TAG_STRING);
            for (int k = 0; k < il.tagCount(); k++) e.items.add(il.getStringTagAt(k));
            NBTTagList ml = t.getTagList("milestones", net.minecraftforge.common.util.Constants.NBT.TAG_STRING);
            for (int k = 0; k < ml.tagCount(); k++) e.milestones.add(ml.getStringTagAt(k));
        }
        return d;
    }

    @Override
    public NBTTagCompound save(NBTTagCompound tag, HolderLookup.Provider registries) {
        NBTTagList list = new NBTTagList();
        teams.forEach((id, e) -> {
            NBTTagCompound t = new NBTTagCompound();
            t.setUniqueId("id", id);
            t.setBoolean("single", e.single);
            t.setTag("items", list(e.items));
            t.setTag("milestones", list(e.milestones));
            list.appendTag(t);
        });
        tag.setTag("teams", list);
        return tag;
    }
}
