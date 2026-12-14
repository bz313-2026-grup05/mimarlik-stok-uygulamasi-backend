package com.peyzaj.peyzajtakipserver.service;

import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSummaryDto;

import java.util.List;

public interface UserService {
    UserDto create(UserRequestDto request);
    UserDto getById(Long id);
    List<UserDto> getAll();
    UserSummaryDto getSummary();
    UserDto update(Long id, UserRequestDto request);
    void updatePassword(Long id, String password);
    void delete(Long id);
}
