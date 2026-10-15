package com.peyzaj.peyzajtakipserver.config;


import com.peyzaj.peyzajtakipserver.enums.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;

import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

@Configuration
public class AuthSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response,
                                        Authentication authentication) throws IOException {

        Set<String> roles = AuthorityUtils.authorityListToSet(authentication.getAuthorities());
        Role appRole = resolveRole(roles);
        String redirectUrl = switch (appRole) {
            case STAFF -> "/dashbord";
            case ADMIN -> "/dashbord";

        };
        response.sendRedirect(redirectUrl);
    }

    private Role resolveRole(Set<String> roles) {
        for (Role appRole : Role.values()) {
            if (roles.stream().anyMatch(appRole::matches)) {
                return appRole;
            }
        }
        return Role.STAFF;
    }

}
