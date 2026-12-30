package com.github.k1ritoz.vote2sleep.mc;

import com.github.k1ritoz.vote2sleep.core.Vote2SleepCore;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.level.ServerPlayer;
//? if >=1.21.11 {
/*import net.minecraft.server.permissions.Permissions;*/
//?}
//? if neoforge {
/*import net.neoforged.neoforge.server.permission.PermissionAPI;
import net.neoforged.neoforge.server.permission.events.PermissionGatherEvent;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import net.neoforged.neoforge.server.permission.nodes.PermissionTypes;*/
//?}
//? if forge {
/*//? if >=1.18.2 {
import net.minecraftforge.server.permission.PermissionAPI;
import net.minecraftforge.server.permission.events.PermissionGatherEvent;
import net.minecraftforge.server.permission.nodes.PermissionNode;
import net.minecraftforge.server.permission.nodes.PermissionTypes;
//?}*/
//?}

import java.lang.reflect.Method;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class PermissionBridge {
    private static final Set<String> ADMIN_SUB_NODES = Set.of(
            "vote2sleep.enable",
            "vote2sleep.disable",
            "vote2sleep.reload",
            "vote2sleep.stats",
            "vote2sleep.cancel",
            "vote2sleep.force",
            "vote2sleep.config"
    );

    private static volatile boolean luckPermsAbsent = false;
    private static volatile Object luckPermsApi = null;
    private static volatile Method lpGetUserManager = null;
    private static volatile Method lpGetUser = null;
    private static volatile Method lpCachedData = null;
    private static volatile Method lpGetPermissionData = null;
    private static volatile Method lpCheckPermission = null;
    private static volatile Method lpAsBoolean = null;

    //? if fabric {
    private static volatile boolean fabricPermsAbsent = false;
    private static volatile Method fabricPermsCheckPlayer = null;
    //?}

    //? if neoforge {
    /*private static final Map<String, PermissionNode<Boolean>> PERMISSION_NODES = createPermissionNodes();*/
    //?}
    //? if forge {
    /*//? if >=1.18.2 {
    private static final Map<String, PermissionNode<Boolean>> PERMISSION_NODES = createPermissionNodes();
    //?}*/
    //?}

    private PermissionBridge() {
    }

    //? if neoforge {
    /*private static Map<String, PermissionNode<Boolean>> createPermissionNodes() {
        Map<String, PermissionNode<Boolean>> nodes = new LinkedHashMap<>();
        PermissionNode.PermissionResolver<Boolean> allowAll = (player, uuid, ctx) -> true;
        PermissionNode.PermissionResolver<Boolean> denyAll = (player, uuid, ctx) -> false;
        PermissionNode.PermissionResolver<Boolean> opLevel2 = (player, uuid, ctx) ->
                player != null && isOpLevel2(player.createCommandSourceStack());

        nodes.put("vote2sleep.use", new PermissionNode<>(Vote2SleepCore.MOD_ID, "use", PermissionTypes.BOOLEAN, allowAll));
        nodes.put("vote2sleep.exempt", new PermissionNode<>(Vote2SleepCore.MOD_ID, "exempt", PermissionTypes.BOOLEAN, denyAll));
        for (String name : List.of("admin", "enable", "disable", "reload", "stats", "cancel", "force", "config")) {
            nodes.put("vote2sleep." + name, new PermissionNode<>(Vote2SleepCore.MOD_ID, name, PermissionTypes.BOOLEAN, opLevel2));
        }
        return nodes;
    }

    public static void registerNodes(PermissionGatherEvent.Nodes event) {
        event.addNodes(PERMISSION_NODES.values().toArray(new PermissionNode<?>[0]));
    }*/
    //?}

    //? if forge {
    /*//? if >=1.18.2 {
    private static Map<String, PermissionNode<Boolean>> createPermissionNodes() {
        Map<String, PermissionNode<Boolean>> nodes = new LinkedHashMap<>();
        PermissionNode.PermissionResolver<Boolean> allowAll = (player, uuid, ctx) -> true;
        PermissionNode.PermissionResolver<Boolean> denyAll = (player, uuid, ctx) -> false;
        PermissionNode.PermissionResolver<Boolean> opLevel2 = (player, uuid, ctx) ->
                player != null && isOpLevel2(player.createCommandSourceStack());

        nodes.put("vote2sleep.use", new PermissionNode<>(Vote2SleepCore.MOD_ID, "use", PermissionTypes.BOOLEAN, allowAll));
        nodes.put("vote2sleep.exempt", new PermissionNode<>(Vote2SleepCore.MOD_ID, "exempt", PermissionTypes.BOOLEAN, denyAll));
        for (String name : List.of("admin", "enable", "disable", "reload", "stats", "cancel", "force", "config")) {
            nodes.put("vote2sleep." + name, new PermissionNode<>(Vote2SleepCore.MOD_ID, name, PermissionTypes.BOOLEAN, opLevel2));
        }
        return nodes;
    }

    public static void registerNodes(PermissionGatherEvent.Nodes event) {
        event.addNodes(PERMISSION_NODES.values().toArray(new PermissionNode<?>[0]));
    }
    //?}*/
    //?}

    public static boolean hasSourcePermission(CommandSourceStack source, String node) {
        if (source.getEntity() instanceof ServerPlayer player) {
            return hasPlayerPermission(player, node);
        }
        // Console / command block / RCON: allow all Vote2Sleep commands when OP >= 2
        return isOpLevel2(source);
    }

    public static boolean hasPlayerPermission(ServerPlayer player, String node) {
        // 1. LuckPerms direct hook (Fabric / NeoForge / Forge) with safe retry if still initializing
        Boolean lp = checkLuckPerms(player.getUUID(), node);
        if (lp != null) {
            return lp;
        }

        // 2. Fabric Permissions API v0 (FTB Ranks, Player Roles, etc. on Fabric)
        //? if fabric {
        Boolean fp = checkFabricPermissions(player, node);
        if (fp != null) {
            return fp;
        }
        //?}

        // 3. Native NeoForge / Forge PermissionAPI (FTB Ranks, etc.)
        //? if neoforge {
        /*PermissionNode<Boolean> permNode = PERMISSION_NODES.get(node);
        if (permNode != null) {
            try {
                return Boolean.TRUE.equals(PermissionAPI.getPermission(player, permNode));
            } catch (Throwable ignored) {
                // Fall back to defaults if called before permission handler init
            }
        }*/
        //?}
        //? if forge {
        /*//? if >=1.18.2 {
        PermissionNode<Boolean> permNode = PERMISSION_NODES.get(node);
        if (permNode != null) {
            try {
                return Boolean.TRUE.equals(PermissionAPI.getPermission(player, permNode));
            } catch (Throwable ignored) {
                // Fall back to defaults if called before permission handler init
            }
        }
        //?}*/
        //?}

        // 4. Fallback defaults
        if ("vote2sleep.use".equals(node)) {
            return true;
        }
        if ("vote2sleep.exempt".equals(node) || "vote2sleep.*".equals(node)) {
            return false;
        }
        if (node != null && node.startsWith("vote2sleep.")) {
            return isOpLevel2(player.createCommandSourceStack());
        }
        return false;
    }

    static boolean isOpLevel2(CommandSourceStack source) {
        //? if >=1.21.11 {
        /*return source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);*/
        //?} else {
        return source.hasPermission(2);
        //?}
    }

    private static Boolean checkLuckPerms(UUID uuid, String node) {
        if (luckPermsAbsent) {
            return null;
        }
        try {
            if (luckPermsApi == null) {
                Class<?> providerClass = Class.forName("net.luckperms.api.LuckPermsProvider");
                Method getMethod = providerClass.getMethod("get");
                Object api = getMethod.invoke(null);
                if (api == null) {
                    return null;
                }
                Method getUserMgr = api.getClass().getMethod("getUserManager");
                Object userMgr = getUserMgr.invoke(api);
                if (userMgr == null) {
                    return null;
                }
                lpGetUserManager = getUserMgr;
                lpGetUser = userMgr.getClass().getMethod("getUser", UUID.class);
                luckPermsApi = api;
            }
            Object userManager = lpGetUserManager.invoke(luckPermsApi);
            Object user = lpGetUser.invoke(userManager, uuid);
            if (user == null) {
                return null;
            }
            if (lpCachedData == null) {
                lpCachedData = user.getClass().getMethod("getCachedData");
            }
            Object cached = lpCachedData.invoke(user);
            if (lpGetPermissionData == null) {
                lpGetPermissionData = cached.getClass().getMethod("getPermissionData");
            }
            Object permData = lpGetPermissionData.invoke(cached);
            if (lpCheckPermission == null) {
                lpCheckPermission = permData.getClass().getMethod("checkPermission", String.class);
            }

            // Check exact node first so explicit FALSE overrides wildcards
            Boolean exact = queryLuckPermsNode(permData, node);
            if (exact != null) {
                return exact;
            }
            if (!"vote2sleep.exempt".equals(node) && node != null && node.startsWith("vote2sleep.")) {
                if (ADMIN_SUB_NODES.contains(node)) {
                    Boolean admin = queryLuckPermsNode(permData, "vote2sleep.admin");
                    if (admin != null) {
                        return admin;
                    }
                }
                if (!"vote2sleep.*".equals(node)) {
                    return queryLuckPermsNode(permData, "vote2sleep.*");
                }
            }
            return null;
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            luckPermsAbsent = true;
            return null;
        } catch (Throwable ignored) {
            // May be IllegalStateException before LuckPerms finishes booting; retry next call
            return null;
        }
    }

    private static Boolean queryLuckPermsNode(Object permData, String node) throws Exception {
        Object tristate = lpCheckPermission.invoke(permData, node);
        if (tristate == null) {
            return null;
        }
        String name = tristate.toString();
        if ("UNDEFINED".equals(name)) {
            return null;
        }
        if (lpAsBoolean == null) {
            lpAsBoolean = tristate.getClass().getMethod("asBoolean");
        }
        return (Boolean) lpAsBoolean.invoke(tristate);
    }

    //? if fabric {
    private static Boolean checkFabricPermissions(ServerPlayer player, String node) {
        if (fabricPermsAbsent) {
            return null;
        }
        try {
            if (fabricPermsCheckPlayer == null) {
                Class<?> permsClass = Class.forName("me.lucko.fabric.api.permissions.v0.Permissions");
                fabricPermsCheckPlayer = permsClass.getMethod("getPermissionValue",
                        net.minecraft.world.entity.Entity.class, String.class);
            }
            Boolean exact = queryFabricNode(player, node);
            if (exact != null) {
                return exact;
            }
            if (!"vote2sleep.exempt".equals(node) && node != null && node.startsWith("vote2sleep.")) {
                if (ADMIN_SUB_NODES.contains(node)) {
                    Boolean admin = queryFabricNode(player, "vote2sleep.admin");
                    if (admin != null) {
                        return admin;
                    }
                }
                if (!"vote2sleep.*".equals(node)) {
                    return queryFabricNode(player, "vote2sleep.*");
                }
            }
            return null;
        } catch (ClassNotFoundException | NoClassDefFoundError ignored) {
            fabricPermsAbsent = true;
            return null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Boolean queryFabricNode(ServerPlayer player, String node) throws Exception {
        Object triState = fabricPermsCheckPlayer.invoke(null, player, node);
        if (triState == null) {
            return null;
        }
        String s = triState.toString();
        if ("TRUE".equals(s)) return true;
        if ("FALSE".equals(s)) return false;
        return null;
    }
    //?}
}
