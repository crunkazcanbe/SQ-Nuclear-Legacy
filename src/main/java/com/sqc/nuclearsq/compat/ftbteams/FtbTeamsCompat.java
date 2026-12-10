package com.sqc.nuclearsq.compat.ftbteams;

import java.util.UUID;

/** FTB Teams 1.21 API is not on 1.12: behaves as "ftbteams not installed" */
public final class FtbTeamsCompat {
    private FtbTeamsCompat() {}
    public record Party(UUID id, UUID owner) {}
    public static Party party(UUID player) { return null; }
    public static boolean sameTeam(UUID a, UUID b) { return false; }
}
