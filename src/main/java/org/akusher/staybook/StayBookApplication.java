package org.akusher.staybook;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class StayBookApplication {

    public static void main(String[] args) {
        SpringApplication.run(StayBookApplication.class, args);
    }

}
