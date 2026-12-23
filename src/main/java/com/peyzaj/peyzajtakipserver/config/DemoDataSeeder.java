package com.peyzaj.peyzajtakipserver.config;

import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;


/** Yalnızca geliştirme (SEED_DEMO_DATA=true): şifreleri herkesçe bilinen demo kullanıcıları yoksa oluşturur. */
@Component
@ConditionalOnProperty("app.seed-demo-data")
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        createUserIfMissing("Mert", "admin@makpeyzaj.com", "admin123", Role.ADMIN);
        createUserIfMissing("Ali", "calisan@makpeyzaj.com", "1234", Role.STAFF);
        createUserIfMissing("Zeynep", "zeynep@makpeyzaj.com", "1234", Role.STAFF);

    }

    private void createUserIfMissing(String fullName, String email, String rawPassword, Role role) {
        if (userRepository.existsByEmailIgnoreCase(email)) {
            return;
        }
        User user = new User();
        user.setFullName(fullName);
        user.setEmail(email);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        userRepository.save(user);
    }
}
