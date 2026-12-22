package com.krikbuzz;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// We use our own JWT login, so we turn off Spring's default "user + random password".
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class KrikbuzzApplication {

    public static void main(String[] args) {
        SpringApplication.run(KrikbuzzApplication.class, args);
    }
}
