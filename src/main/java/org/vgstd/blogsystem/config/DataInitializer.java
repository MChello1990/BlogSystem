package org.vgstd.blogsystem.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.vgstd.blogsystem.entity.User;
import org.vgstd.blogsystem.repository.UserRepository;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;

    public DataInitializer(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword("123456");
            admin.setNickname("管理员");
            admin.setRole("ADMIN");
            admin.setEmail("admin@blog.com");
            admin.setStatus("ACTIVE");
            userRepository.save(admin);
        }
    }
}
