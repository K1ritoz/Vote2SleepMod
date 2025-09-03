package com.github.k1ritoz.vote2sleep.permissions;

import com.github.k1ritoz.vote2sleep.Vote2Sleep;

import java.util.HashMap;
import java.util.Map;

public class PermissionManager {
    private final Map<String, Boolean> defaultPermissions = new HashMap<>();

    public void initialize() {
        // Default permissions
        defaultPermissions.put("vote2sleep.use", true);
        defaultPermissions.put("vote2sleep.status", true);
        defaultPermissions.put("vote2sleep.help", true);
        defaultPermissions.put("vote2sleep.admin", false);
        defaultPermissions.put("vote2sleep.reload", false);
        defaultPermissions.put("vote2sleep.exempt", false);
        defaultPermissions.put("vote2sleep.force", false);

        Vote2Sleep.getInstance().getLogger().info("Permission Manager initialized");
    }

    public boolean hasPermission(Object player, String permission) {
        // Try platform-specific permission check first
        Boolean platformResult = Vote2Sleep.getInstance().getPlatformHelper().hasPermission(player, permission);
        if (platformResult != null) {
            return platformResult;
        }

        // If no explicit permission, check if OP for admin commands
        if (isAdminPermission(permission) && Vote2Sleep.getInstance().getPlatformHelper().isPlayerOp(player)) {
            return true;
        }

        // Fallback to default permissions
        return defaultPermissions.getOrDefault(permission, false);
    }

    /**
     * Check if player has permission OR is OP for admin commands only.
     * This method should NOT be used for exempt checking.
     */
    public boolean hasPermissionOrOp(Object player, String permission) {
        // First check explicit permission
        if (hasPermission(player, permission)) {
            return true;
        }

        // Only grant OP privileges for admin commands, not for exempt status
        return isAdminPermission(permission) && Vote2Sleep.getInstance().getPlatformHelper().isPlayerOp(player);
    }

    /**
     * Check if player has explicit exempt permission.
     * OP status does NOT grant exempt privileges.
     */
    public boolean hasExemptPermission(Object player) {
        // Only check explicit exempt permission, never OP status
        Boolean platformResult = Vote2Sleep.getInstance().getPlatformHelper().hasPermission(player, "vote2sleep.exempt");
        if (platformResult != null) {
            return platformResult;
        }
        return false;
    }

    private boolean isAdminPermission(String permission) {
        return permission.equals("vote2sleep.admin") ||
                permission.equals("vote2sleep.reload") ||
                permission.equals("vote2sleep.force");
    }
}