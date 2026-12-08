package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserRequestDto;

import java.util.List;

public interface UserService {
    UserDto create(UserRequestDto request);
    UserDto getById(Long id);
    List<UserDto> getAll();
    UserDto update(Long id, UserRequestDto request);
    void delete(Long id);
}
