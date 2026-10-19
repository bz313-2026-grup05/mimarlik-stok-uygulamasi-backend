package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import org.springframework.security.core.userdetails.UserDetailsService;

public interface   SecurityService  extends UserDetailsService {
    UserDto getLoggedInUser();
}
