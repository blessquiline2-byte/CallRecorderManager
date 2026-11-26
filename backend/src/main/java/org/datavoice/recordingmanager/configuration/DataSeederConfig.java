package org.datavoice.recordingmanager.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.entity.User;
import org.datavoice.recordingmanager.repository.UserRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Configures password encoding and seeds initial ADMIN and AGENT accounts.
 *
 * @author Brandon N
 */
@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataSeederConfig {

    private final UserRepository userRepository;

    /**
     * Creates the password encoder used for persisted user credentials.
     *
     * @return the BCrypt password encoder bean
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Creates the startup task that ensures the initial administrator and agent accounts exist.
     *
     * @param encoder password encoder used for the seeded credentials
     * @return the application startup task
     */
    @Bean
    public CommandLineRunner seedUsers(PasswordEncoder encoder) {
        return args -> {
            seedAdminUser(encoder);
            seedAgentUser(encoder);
            log.info("User seeding completed");
        };
    }

    /**
     * Creates the default administrator account when it is absent.
     *
     * @param encoder password encoder used to hash the default password
     */
    private void seedAdminUser(PasswordEncoder encoder) {
        if (!userRepository.existsByUsername("admin")) {
            User admin = User.builder()
                    .username("admin")
                    .password(encoder.encode("Admin123!"))
                    .role(UserRole.ADMIN)
                    .agentId(null)
                    .build();
            userRepository.save(admin);
            log.info("Seeded admin user");
        }
    }

    /**
     * Creates the default agent account when it is absent.
     *
     * @param encoder password encoder used to hash the default password
     */
    private void seedAgentUser(PasswordEncoder encoder) {
        if (!userRepository.existsByUsername("agent1")) {
            User agent = User.builder()
                    .username("agent1")
                    .password(encoder.encode("Agent123!"))
                    .role(UserRole.AGENT)
                    .agentId("a-42")
                    .build();
            userRepository.save(agent);
            log.info("Seeded agent1 user");
        }
    }
}
