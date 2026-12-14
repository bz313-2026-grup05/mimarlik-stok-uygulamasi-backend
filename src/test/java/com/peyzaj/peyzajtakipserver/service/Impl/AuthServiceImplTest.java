package com.peyzaj.peyzajtakipserver.service.Impl;

import com.peyzaj.peyzajtakipserver.Dtos.AuthResponseDto;
import com.peyzaj.peyzajtakipserver.Dtos.LoginRequestDto;
import com.peyzaj.peyzajtakipserver.Dtos.UserDto;
import com.peyzaj.peyzajtakipserver.Security.JwtService;
import com.peyzaj.peyzajtakipserver.converter.UserConverter;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.exception.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/** Giriş (login) ekranı servis kuralları; veritabanı ve gerçek JWT üretimi yerine Mockito ile sahte bağımlılıklar kullanılır. */
@ExtendWith(MockitoExtension.class)
class AuthServiceImplTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserConverter userConverter;

    private AuthServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthServiceImpl(authenticationManager, jwtService, userConverter);
    }

    @Test
    void dogruBilgilerleGirisTokenVeKullaniciBilgisiDoner() {
        User admin = user(1L, "Ali Admin", "ali@test.com", Role.ADMIN);
        givenAuthenticatedAs(admin);
        when(jwtService.generateToken(admin)).thenReturn("jwt-token");
        UserDto dto = UserDto.builder().id(1L).fullName("Ali Admin").email("ali@test.com").role(Role.ADMIN).build();
        when(userConverter.toDto(admin)).thenReturn(dto);

        AuthResponseDto response = service.login(login("ali@test.com", "1234", Role.ADMIN));

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser()).isEqualTo(dto);
    }

    @Test
    void emailVeSifreAuthenticationManagerinaOldugiGibiIletilir() {
        User staff = user(2L, "Veli Çalışan", "veli@test.com", Role.STAFF);
        givenAuthenticatedAs(staff);

        service.login(login("veli@test.com", "gizli-sifre", Role.STAFF));

        ArgumentCaptor<UsernamePasswordAuthenticationToken> captor =
                ArgumentCaptor.forClass(UsernamePasswordAuthenticationToken.class);
        verify(authenticationManager).authenticate(captor.capture());
        assertThat(captor.getValue().getPrincipal()).isEqualTo("veli@test.com");
        assertThat(captor.getValue().getCredentials()).isEqualTo("gizli-sifre");
    }

    @Test
    void yanlisKullaniciAdiVeyaSifredeBadRequestFirlatilir() {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("hatalı"));

        assertThatThrownBy(() -> service.login(login("ali@test.com", "yanlis", Role.ADMIN)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Kullanıcı adı veya şifre hatalı.");
        verifyNoInteractions(jwtService);
    }

    @Test
    void hesabinRoluSecilenRolleUyusmazsaBadRequestFirlatilir() {
        User staff = user(2L, "Veli Çalışan", "veli@test.com", Role.STAFF);
        givenAuthenticatedAs(staff);

        assertThatThrownBy(() -> service.login(login("veli@test.com", "1234", Role.ADMIN)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Bu hesap seçilen rolle giriş yapamaz.");
        verifyNoInteractions(jwtService);
    }

    @Test
    void calisanKendiRoluyleGirisYapabilir() {
        User staff = user(2L, "Veli Çalışan", "veli@test.com", Role.STAFF);
        givenAuthenticatedAs(staff);
        when(jwtService.generateToken(staff)).thenReturn("staff-token");
        when(userConverter.toDto(staff)).thenReturn(
                UserDto.builder().id(2L).fullName("Veli Çalışan").email("veli@test.com").role(Role.STAFF).build());

        AuthResponseDto response = service.login(login("veli@test.com", "1234", Role.STAFF));

        assertThat(response.getToken()).isEqualTo("staff-token");
        assertThat(response.getUser().getRole()).isEqualTo(Role.STAFF);
    }

    @Test
    void rolGonderilmedenGirisYapilabilir() {
        User admin = user(1L, "Mert", "admin@makpeyzaj.com", Role.ADMIN);
        givenAuthenticatedAs(admin);
        when(jwtService.generateToken(admin)).thenReturn("jwt-token");
        UserDto dto = UserDto.builder().id(1L).fullName("Mert").email("admin@makpeyzaj.com").role(Role.ADMIN).build();
        when(userConverter.toDto(admin)).thenReturn(dto);

        AuthResponseDto response = service.login(login("admin@makpeyzaj.com", "admin123", null));

        assertThat(response.getToken()).isEqualTo("jwt-token");
        assertThat(response.getUser()).isEqualTo(dto);
    }

    // ------------------------------------------------------------------ yardımcılar

    private void givenAuthenticatedAs(User user) {
        Authentication authentication = mock(Authentication.class);
        when(authentication.getPrincipal()).thenReturn(user);
        when(authenticationManager.authenticate(any())).thenReturn(authentication);
    }

    private static User user(Long id, String fullName, String email, Role role) {
        User u = new User();
        u.setId(id);
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPassword("encoded");
        u.setRole(role);
        return u;
    }

    private static LoginRequestDto login(String email, String password, Role role) {
        LoginRequestDto r = new LoginRequestDto();
        r.setEmail(email);
        r.setPassword(password);
        r.setRole(role);
        return r;
    }
}
