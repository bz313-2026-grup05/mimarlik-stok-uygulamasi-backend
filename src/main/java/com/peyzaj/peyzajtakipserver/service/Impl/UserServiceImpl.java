package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserSummaryDto;
import com.peyzaj.peyzajtakipserver.converter.UserConverter;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import com.peyzaj.peyzajtakipserver.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserConverter userConverter;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public UserDto create(UserRequestDto request) {
        validate(request, true);
        String email = request.getEmail().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kullanılıyor.");
        }

        User user = userConverter.toEntity(request);
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        return userConverter.toDto(userRepository.save(user));
    }

    @Override
    public UserDto getById(Long id) {
        return userConverter.toDto(findUser(id));
    }

    @Override
    public List<UserDto> getAll() {
        return userConverter.toDtoList(userRepository.findAll());
    }

    @Override
    public UserSummaryDto getSummary() {
        long totalCount = userRepository.count();
        long adminCount = userRepository.countByRole(Role.ADMIN);
        long staffCount = userRepository.countByRole(Role.STAFF);
        return new UserSummaryDto(totalCount, adminCount, staffCount);
    }

    @Override
    @Transactional
    public UserDto update(Long id, UserRequestDto request) {
        validate(request, false);
        User user = findUser(id);
        String email = request.getEmail().trim();
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Bu e-posta adresi başka bir kullanıcı tarafından kullanılıyor.");
        }

        userConverter.updateEntity(user, request);
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }
        return userConverter.toDto(user);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        User user = findUser(id);
        try {
            userRepository.delete(user);
            userRepository.flush();
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Bu çalışana atanmış bakım kayıtları bulunduğu için silinemez."
            );
        }
    }

    private User findUser(Long id) {
        if (id == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kullanıcı id zorunludur.");
        }
        return userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Kullanıcı bulunamadı. id: " + id));
    }

    private void validate(UserRequestDto request, boolean passwordRequired) {
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kullanıcı bilgileri boş olamaz.");
        }
        if (request.getFullName() == null || request.getFullName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ad soyad zorunludur.");
        }
        if (request.getEmail() == null || request.getEmail().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "E-posta zorunludur.");
        }
        if (request.getRole() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Kullanıcı rolü zorunludur.");
        }
        if (passwordRequired && (request.getPassword() == null || request.getPassword().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Parola zorunludur.");
        }
    }
}
