package com.peyzaj.peyzajtakipserver.enums;

import lombok.Getter;

@Getter
public enum Role {
    ADMIN("Admin"),
    STAFF("Staff");

    private final String authority ;

    Role(String authority) {
        this.authority = authority;
    }

    public boolean matches(String roleDescription) {
        return authority.equalsIgnoreCase(roleDescription);
    }
}
