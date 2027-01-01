package com.example.hotelreservationsysyemforweddings.config;

import com.example.hotelreservationsysyemforweddings.model.Admin;
import com.example.hotelreservationsysyemforweddings.model.AdminRole;
import com.example.hotelreservationsysyemforweddings.repository.AdminRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.Optional;

/**
 * Makes sure there is an IT officer who can sign in and add other staff.
 * The password comes from the admin.password setting. Changing that setting and restarting resets the password.
 */
@Component
public class AdminDataInitializer implements CommandLineRunner {

    static final String EMAIL = "it.officer@hotel.com";
    private static final int MIN_LENGTH = 12;
    private static final Logger logger = LoggerFactory.getLogger(AdminDataInitializer.class);

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final String configuredPassword;

    public AdminDataInitializer(AdminRepository adminRepository, PasswordEncoder passwordEncoder,
                                @Value("${admin.password:}") String configuredPassword) {
        this.adminRepository = adminRepository;
        this.passwordEncoder = passwordEncoder;
        this.configuredPassword = configuredPassword;
    }

    @Override
    public void run(String... args) {
        boolean configured = !configuredPassword.isBlank();
        if (configured && configuredPassword.length() < MIN_LENGTH) {
            throw new IllegalStateException("admin.password must be at least " + MIN_LENGTH + " characters long.");
        }

        Optional<Admin> existing = adminRepository.findByEmail(EMAIL);
        if (existing.isEmpty()) {
            String password = configured ? configuredPassword : randomPassword();
            Admin itOfficer = new Admin();
            itOfficer.setName("IT Officer");
            itOfficer.setEmail(EMAIL);
            itOfficer.setPassword(passwordEncoder.encode(password));
            itOfficer.setRole(AdminRole.ROLE_IT_OFFICER);
            adminRepository.save(itOfficer);
            if (configured) {
                logger.info("Created the IT officer account {}.", EMAIL);
            } else {
                logger.warn("Created the IT officer account {} with the password {} - save it now, it is only shown once.", EMAIL, password);
            }
        } else if (configured && !passwordEncoder.matches(configuredPassword, existing.get().getPassword())) {
            Admin itOfficer = existing.get();
            itOfficer.setPassword(passwordEncoder.encode(configuredPassword));
            adminRepository.save(itOfficer);
            logger.info("Updated the password for {} from the admin.password setting.", EMAIL);
        }
    }

    private static String randomPassword() {
        byte[] bytes = new byte[18];
        new SecureRandom().nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
