package com.peyzaj.peyzajtakipserver.converter;

import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserRequestDto;
import com.peyzaj.peyzajtakipserver.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserConverter {

    public UserDto toDto(User user) {
        if (user == null) return null;
        return UserDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .role(user.getRole())
                .isActive(user.isEnabled())
                .build();
    }

    public List<UserDto> toDtoList(List<User> users) {
        return users.stream().map(this::toDto).toList();
    }

    public User toEntity(UserRequestDto request) {
        User user = new User();
        updateEntity(user, request);
        return user;
    }

    public void updateEntity(User user, UserRequestDto request) {
        user.setFullName(request.getFullName().trim());
        user.setEmail(request.getEmail().trim());
        user.setRole(request.getRole());
    }
}
