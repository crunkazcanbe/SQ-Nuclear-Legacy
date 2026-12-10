package com.sqc.nuclearsq.machine;

import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

import javax.annotation.Nullable;

import com.sqc.nuclearsq.compat.ftbteams.FtbTeamsCompat;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.entity.player.EntityPlayerMP;

public final class MachineAccess {
    public static final int USE = 1, ADMIN = 7;

    private final Map<String, Integer> grants = new TreeMap<>();

    public Map<String, Integer> grants() {
        return grants;
    }

    public void set(String key, int world) {
        grants.put(key, world);
    }

    public boolean remove(String key) {
        return grants.remove(key) != null;
    }

    public int rights(EntityPlayerMP sp, @Nullable UUID owner) {
        if (owner == null || owner.equals(sp.getUniqueID()) || com.sqc.nuclearsq.compat.M12.hasPermissions(sp, 2)) return ADMIN;
        int r = grants.getOrDefault("p:" + sp.getGameProfile().getName().toLowerCase(java.util.Locale.ROOT), 0);
        TeamData teams = TeamData.get(sp.server);
        for (Map.Entry<String, Integer> e : grants.entrySet())
            if (e.getKey().startsWith("g:") && teams.inTeam(e.getKey().substring(2), sp.getUniqueID())) r |= e.getValue();
        if ((r & USE) == 0 && FtbTeamsCompat.sameTeam(owner, sp.getUniqueID())) r |= USE;
        return r;
    }

    public boolean can(EntityPlayerMP sp, @Nullable UUID owner, int world) {
        return (rights(sp, owner) & world) == world;
    }

    public boolean canBuild(EntityPlayerMP sp, @Nullable UUID owner) {
        return can(sp, owner, ADMIN) || owner != null && (FtbTeamsCompat.sameTeam(owner, sp.getUniqueID())
                || grants.keySet().stream().anyMatch(k -> k.startsWith("g:") && TeamData.get(sp.server).inTeam(k.substring(2), sp.getUniqueID())));
    }

    public NBTTagCompound save() {
        NBTTagCompound t = new NBTTagCompound();
        grants.forEach(t::setInteger);
        return t;
    }

    public void load(NBTTagCompound t) {
        grants.clear();
        for (String k : t.getKeySet()) grants.put(k, t.getInteger(k) >= ADMIN ? ADMIN : USE);
    }
}
