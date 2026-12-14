package com.peyzaj.peyzajtakipserver.config;

import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

/** Uygulama ayağa kalktığında demo kullanıcıları ve temel ürün kategorilerini yoksa oluşturur. */
@Component
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private static final List<String> DEFAULT_CATEGORIES = List.of(
            "Ağaçlar",
            "Çalılar",
            "Döşeme Taşları",
            "Sulama"
    );

    private final UserRepository userRepository;
    private final CategoryTypeRepository categoryTypeRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        createUserIfMissing("Mert", "admin@makpeyzaj.com", "admin123", Role.ADMIN);
        createUserIfMissing("Ali", "calisan@makpeyzaj.com", "1234", Role.STAFF);
        createUserIfMissing("Zeynep", "zeynep@makpeyzaj.com", "1234", Role.STAFF);

        if (categoryTypeRepository.findAllNotDeleted().isEmpty()) {
            for (String categoryName : DEFAULT_CATEGORIES) {
                ProductCategoryEntity category = new ProductCategoryEntity();
                category.setName(categoryName);
                category.setIsActive(true);
                categoryTypeRepository.save(category);
            }
        }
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
