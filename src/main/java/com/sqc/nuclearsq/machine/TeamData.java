package com.sqc.nuclearsq.machine;
import net.minecraft.nbt.NBTTagString;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;
import java.util.Map;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.block.HolderLookup;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import net.minecraft.nbt.NBTBase;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.WorldSavedData;

public final class TeamData extends com.sqc.nuclearsq.compat.SqSavedData {
    private static final String KEY = "nuclearsq_teams";
    private static final com.sqc.nuclearsq.compat.SqSavedData.Factory<TeamData> FACTORY = new com.sqc.nuclearsq.compat.SqSavedData.Factory<>(TeamData::new, TeamData::load, null);

    public static final class Team {
        public UUID owner;
        public final Set<UUID> members = new HashSet<>();
    }

    private final Map<String, Team> teams = new TreeMap<>();
    private final Map<String, UUID> reserved = new TreeMap<>();

    public static TeamData get(MinecraftServer server) {
        return com.sqc.nuclearsq.compat.SqSavedData.storage(server.getWorld(0)).computeIfAbsent(FACTORY, KEY);
    }

    @Nullable
    public Team team(String name) {
        return teams.get(name);
    }

    public Map<String, Team> all() {
        return teams;
    }

    public boolean create(String name, UUID owner) {
        if (teams.containsKey(name) || reserved.containsKey(name) && !reserved.get(name).equals(owner)) return false;
        reserved.remove(name);
        Team t = new Team();
        t.owner = owner;
        teams.put(name, t);
        setDirty();
        return true;
    }

    public void delete(String name) {
        Team t = teams.remove(name);
        if (t != null) reserved.put(name, t.owner);
        setDirty();
    }

    public boolean inTeam(String name, UUID player) {
        Team t = teams.get(name);
        return t != null && (t.owner.equals(player) || t.members.contains(player));
    }

    public static TeamData load(NBTTagCompound tag, HolderLookup.Provider registries) {
        TeamData d = new TeamData();
        NBTTagList list = tag.getTagList("teams", net.minecraftforge.common.util.Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            Team team = new Team();
            team.owner = UUID.fromString(t.getString("owner"));
            for (net.minecraft.nbt.NBTBase s : t.getTagList("members", net.minecraftforge.common.util.Constants.NBT.TAG_STRING)) team.members.add(UUID.fromString(((NBTTagString) s).getString()));
            d.teams.put(t.getString("name"), team);
        }
        NBTTagCompound res = tag.getCompoundTag("reserved");
        for (String k : res.getKeySet()) d.reserved.put(k, res.getUniqueId(k));
        return d;
    }

    @Override
    public NBTTagCompound save(NBTTagCompound tag, HolderLookup.Provider registries) {
        NBTTagList list = new NBTTagList();
        teams.forEach((name, team) -> {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("name", name);
            t.setString("owner", team.owner.toString());
            NBTTagList members = new NBTTagList();
            for (UUID m : team.members) members.appendTag(new net.minecraft.nbt.NBTTagString(m.toString()));
            t.setTag("members", members);
            list.appendTag(t);
        });
        tag.setTag("teams", list);
        NBTTagCompound res = new NBTTagCompound();
        reserved.forEach(res::setUniqueId);
        tag.setTag("reserved", res);
        return tag;
    }
}
