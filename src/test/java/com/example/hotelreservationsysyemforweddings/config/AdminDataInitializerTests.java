package com.example.hotelreservationsysyemforweddings.config;

import com.example.hotelreservationsysyemforweddings.model.Admin;
import com.example.hotelreservationsysyemforweddings.repository.AdminRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ExtendWith(OutputCaptureExtension.class)
class AdminDataInitializerTests {

    private static final String FIRST = "first-example-password";
    private static final String SECOND = "second-example-password";

    @Autowired private AdminRepository admins;
    @Autowired private PasswordEncoder encoder;

    @BeforeEach
    void setUp() { admins.deleteAll(); }

    private void start(String password) { new AdminDataInitializer(admins, encoder, password).run(); }

    private Admin admin() { return admins.findByEmail(AdminDataInitializer.EMAIL).orElseThrow(); }

    @Test
    void usesTheConfiguredPasswordWithoutLoggingIt(CapturedOutput output) {
        start(FIRST);
        assertTrue(encoder.matches(FIRST, admin().getPassword()));
        assertFalse(output.getAll().contains(FIRST));
    }

    @Test
    void changingTheSettingResetsThePassword() {
        start(FIRST);
        start(SECOND);
        assertTrue(encoder.matches(SECOND, admin().getPassword()));
        assertFalse(encoder.matches(FIRST, admin().getPassword()));
        assertEquals(1, admins.count());
    }

    @Test
    void makesARandomPasswordOnceWhenNoneIsSet(CapturedOutput output) {
        start("");
        Matcher shown = Pattern.compile("with the password (\\S+) ").matcher(output.getAll());
        String password = null;
        while (shown.find()) password = shown.group(1);
        assertNotNull(password);
        assertTrue(encoder.matches(password, admin().getPassword()));
        String saved = admin().getPassword();
        start("");
        assertEquals(saved, admin().getPassword());
    }

    @Test
    void refusesAShortPassword() {
        assertThrows(IllegalStateException.class, () -> start("short"));
        assertEquals(0, admins.count());
    }
}
