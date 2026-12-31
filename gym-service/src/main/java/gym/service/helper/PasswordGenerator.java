package gym.service.helper;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Component
public class PasswordGenerator {
    private static final String UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ";
    private static final String LOWERCASE = "abcdefghijklmnopqrstuvwxyz";
    private static final String DIGITS = "0123456789";
    private static final String SPECIAL = "!@#$%^&*()-_=+?";
    private static final List<String> REQUIRED_GROUPS = List.of(UPPERCASE, LOWERCASE, DIGITS, SPECIAL);
    private static final String ALPHABET = UPPERCASE + LOWERCASE + DIGITS + SPECIAL;
    private static final int LENGTH = 10;

    private final SecureRandom random = new SecureRandom();
    private final PasswordEncoder passwordEncoder;

    public PasswordGenerator(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public String generate() {
        var chars = new ArrayList<Character>(LENGTH);
        REQUIRED_GROUPS.forEach(group -> chars.add(randomChar(group)));
        while (chars.size() < LENGTH) {
            chars.add(randomChar(ALPHABET));
        }
        Collections.shuffle(chars, random);
        var sb = new StringBuilder(LENGTH);
        chars.forEach(sb::append);
        return encode(sb.toString());
    }

    public String encode(String password) {
        return passwordEncoder.encode(password);
    }

    public boolean matches(String password, String passwordHash) {
        return passwordEncoder.matches(password, passwordHash);
    }

    private char randomChar(String source) {
        return source.charAt(random.nextInt(source.length()));
    }
}
