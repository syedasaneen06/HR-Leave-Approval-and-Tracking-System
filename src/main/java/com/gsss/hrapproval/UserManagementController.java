package com.gsss.hrapproval;

import java.security.Principal;
import java.util.Set;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.security.crypto.password.PasswordEncoder;

@Controller
@RequestMapping("/mainhr/users")
public class UserManagementController {

    private final AppUserRepository repository;
    private final PasswordEncoder encoder;

    private static final Set<String> ALLOWED_ROLES =
            Set.of("FACULTY", "HOD", "HR", "PRINCIPAL");

    public UserManagementController(
            AppUserRepository repository,
            PasswordEncoder encoder) {

        this.repository = repository;
        this.encoder = encoder;
    }

    @GetMapping
    public String users(Model model) {

        model.addAttribute("users", repository.findAll());

        return "user-management";
    }

    @PostMapping("/create")
    public String createUser(
            @RequestParam String fullName,
            @RequestParam String username,
            @RequestParam String password,
            @RequestParam String role,
            @RequestParam String department,
            RedirectAttributes flash) {

        username = username.trim();

        if (fullName.isBlank() ||
                username.isBlank() ||
                department.isBlank() ||
                password.length() < 8 ||
                password.getBytes(
                    java.nio.charset.StandardCharsets.UTF_8)
                    .length > 72 ||
                !ALLOWED_ROLES.contains(role)) {

            flash.addFlashAttribute("error",
                    "Enter valid details and a password "
                    + "of at least eight characters.");

            return "redirect:/mainhr/users";
        }

        if (repository.findByUsername(username).isPresent()) {

            flash.addFlashAttribute("error",
                    "Username already exists.");

            return "redirect:/mainhr/users";
        }

        AppUser user = new AppUser();

        user.setFullName(fullName.trim());
        user.setUsername(username);
        user.setPassword(encoder.encode(password));
        user.setRole(role);
        user.setDepartment(department.trim());
        user.setActive(true);

        repository.save(user);

        flash.addFlashAttribute("success",
                "User account created successfully.");

        return "redirect:/mainhr/users";
    }

    @PostMapping("/toggle/{id}")
    public String toggleUser(
            @PathVariable Long id,
            Principal principal,
            RedirectAttributes flash) {

        AppUser user = repository.findById(id).orElse(null);

        if (user == null ||
                user.getUsername().equals(principal.getName()) ||
                "MAIN_HR".equals(user.getRole())) {

            flash.addFlashAttribute("error",
                    "This account cannot be modified.");

            return "redirect:/mainhr/users";
        }

        user.setActive(
                !Boolean.TRUE.equals(user.getActive()));

        repository.save(user);

        flash.addFlashAttribute("success",
                "Account status updated.");

        return "redirect:/mainhr/users";
    }

    @PostMapping("/department/{id}")
    public String updateDepartment(
            @PathVariable Long id,
            @RequestParam String department,
            RedirectAttributes flash) {

        AppUser user = repository.findById(id).orElse(null);

        if (user == null ||
                department.isBlank() ||
                "MAIN_HR".equals(user.getRole())) {

            flash.addFlashAttribute("error",
                    "Invalid department update.");

            return "redirect:/mainhr/users";
        }

        user.setDepartment(department.trim());

        repository.save(user);

        flash.addFlashAttribute("success",
                "Department updated successfully.");

        return "redirect:/mainhr/users";
    }
}