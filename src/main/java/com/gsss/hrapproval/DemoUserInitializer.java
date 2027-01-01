
package com.gsss.hrapproval;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.security.crypto.password.PasswordEncoder;

@Component
@Profile("demo")
public class DemoUserInitializer
        implements CommandLineRunner {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;

    public DemoUserInitializer(
            AppUserRepository repository,
            PasswordEncoder encoder) {

        this.repository = repository;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {

        createUser(
                "faculty1", "Demo Faculty",
                "Faculty@123", "FACULTY", "CSE");

        createUser(
                "faculty2", "Demo Faculty Two",
                "Faculty@123", "FACULTY", "CSE");

        createUser(
                "faculty3", "Demo Faculty Three",
                "Faculty@123", "FACULTY", "CSE");

        createUser(
                "hod1", "Head of Department",
                "Hod@123", "HOD", "CSE");

        createUser(
                "hr1", "HR Officer",
                "Hr@123", "HR", "Administration");

        createUser(
                "principal1", "Principal",
                "Principal@123", "PRINCIPAL",
                "Administration");

        createUser(
                "mainhr1", "Main HR Officer",
                "Mainhr@123", "MAIN_HR",
                "Administration");
    }

    private void createUser(
            String username,
            String fullName,
            String password,
            String role,
            String department) {

        AppUser user = repository
                .findByUsername(username)
                .orElseGet(AppUser::new);

        if (user.getId() == null) {

            user.setUsername(username);
            user.setFullName(fullName);
            user.setRole(role);
            user.setDepartment(department);
        }

        user.setActive(true);
        user.setPassword(encoder.encode(password));

        repository.save(user);
    }
}
