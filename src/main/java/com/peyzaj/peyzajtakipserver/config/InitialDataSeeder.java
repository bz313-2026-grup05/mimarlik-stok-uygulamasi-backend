package com.peyzaj.peyzajtakipserver.config;

import com.peyzaj.peyzajtakipserver.Security.PasswordPolicy;
import com.peyzaj.peyzajtakipserver.entity.ProductCategoryEntity;
import com.peyzaj.peyzajtakipserver.entity.User;
import com.peyzaj.peyzajtakipserver.enums.Role;
import com.peyzaj.peyzajtakipserver.repository.CategoryTypeRepository;
import com.peyzaj.peyzajtakipserver.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Temel kategorileri ve boş veritabanında ilk yöneticiyi (ADMIN_EMAIL / ADMIN_PASSWORD) oluşturur. */
@Component
@Order(1)
public class InitialDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(InitialDataSeeder.class);
    private static final List<String> DEFAULT_CATEGORIES = List.of("Ağaçlar", "Çalılar", "Döşeme Taşları", "Sulama");
    private static final Map<String, String> DEMO_PASSWORDS = Map.of(
            "admin@makpeyzaj.com", "admin123",
            "calisan@makpeyzaj.com", "1234",
            "zeynep@makpeyzaj.com", "1234");

    private final UserRepository userRepository;
    private final CategoryTypeRepository categoryTypeRepository;
    private final PasswordEncoder passwordEncoder;
    private final String adminEmail;
    private final String adminPassword;
    private final boolean demoData;

    public InitialDataSeeder(UserRepository userRepository, CategoryTypeRepository categoryTypeRepository,
                             PasswordEncoder passwordEncoder,
                             @Value("${app.admin.email}") String adminEmail,
                             @Value("${app.admin.password}") String adminPassword,
                             @Value("${app.seed-demo-data}") boolean demoData) {
        this.userRepository = userRepository;
        this.categoryTypeRepository = categoryTypeRepository;
        this.passwordEncoder = passwordEncoder;
        this.adminEmail = adminEmail.trim();
        this.adminPassword = adminPassword;
        this.demoData = demoData;
    }

    @Override
    public void run(String... args) {
        if (categoryTypeRepository.findAllNotDeleted().isEmpty()) {
            for (String name : DEFAULT_CATEGORIES) {
                ProductCategoryEntity category = new ProductCategoryEntity();
                category.setName(name);
                category.setIsActive(true);
                categoryTypeRepository.save(category);
            }
        }
        if (demoData) {
            return;
        }
        if (userRepository.count() == 0) {
            createFirstAdmin();
        }
        DEMO_PASSWORDS.forEach((email, password) -> userRepository.findByEmailIgnoreCase(email)
                .filter(User::isEnabled)
                .filter(user -> passwordEncoder.matches(password, user.getPassword()))
                .ifPresent(user -> log.warn("GÜVENLİK: {} hesabı herkesçe bilinen demo şifresini kullanıyor. "
                        + "Şifresini değiştirin veya hesabı pasife alın.", email)));
    }

    private void createFirstAdmin() {
        if (adminEmail.isEmpty()) {
            log.warn("Hiç kullanıcı yok. İlk yönetici için ADMIN_EMAIL ve ADMIN_PASSWORD tanımlayıp yeniden başlatın.");
            return;
        }
        if (!PasswordPolicy.isValid(adminPassword)) {
            throw new IllegalStateException("ADMIN_PASSWORD uygun değil. " + PasswordPolicy.MESSAGE);
        }
        User admin = new User();
        admin.setFullName("Yönetici");
        admin.setEmail(adminEmail);
        admin.setPassword(passwordEncoder.encode(adminPassword));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
    }
}
