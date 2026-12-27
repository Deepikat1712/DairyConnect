package com.dairyconnect.security;

import com.dairyconnect.entity.Role;

public final class RoleRedirect {
    private RoleRedirect() {}
    public static String dashboardFor(Role role) {
        return switch (role) {
            case FARMER -> "/farmer/dashboard";
            case CONSUMER -> "/consumer/dashboard";
            case DELIVERY_PARTNER -> "/delivery/dashboard";
            case ADMIN -> "/admin/dashboard";
        };
    }
}
