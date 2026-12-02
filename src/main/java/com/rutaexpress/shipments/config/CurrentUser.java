package com.rutaexpress.shipments.config;

import com.rutaexpress.contracts.Roles;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

public final class CurrentUser {

    private static final String ANONYMOUS = "anonymous";

    private CurrentUser() {
    }

    public static String name() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwt) {
            String username = jwt.getToken().getClaimAsString("preferred_username");
            return username != null ? username : jwt.getName();
        }
        return auth == null || auth instanceof AnonymousAuthenticationToken ? ANONYMOUS : auth.getName();
    }

    /** Cliente sin ningún rol operativo: solo ve sus propios envíos. */
    public static boolean isClientOnly() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null) {
            return false;
        }
        var roles = auth.getAuthorities().stream().map(a -> a.getAuthority()).toList();
        return roles.contains("ROLE_" + Roles.CLIENTE)
                && !roles.contains("ROLE_" + Roles.ADMIN)
                && !roles.contains("ROLE_" + Roles.OPERADOR)
                && !roles.contains("ROLE_" + Roles.BODEGA);
    }
}
