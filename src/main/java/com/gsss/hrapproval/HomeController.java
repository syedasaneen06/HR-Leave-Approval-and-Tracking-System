package com.gsss.hrapproval;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final AppUserRepository userRepository;

    private final LeaveApplicationRepository leaveRepository;

    private final ResponsibilityAssignmentRepository
            responsibilityRepository;

    public HomeController(
            AppUserRepository userRepository,
            LeaveApplicationRepository leaveRepository,
            ResponsibilityAssignmentRepository
                    responsibilityRepository) {

        this.userRepository = userRepository;
        this.leaveRepository = leaveRepository;

        this.responsibilityRepository =
                responsibilityRepository;
    }

    @GetMapping("/")
    public String home() {

        return "home";
    }

    @GetMapping("/login")
    public String login() {

        return "login";
    }

    @GetMapping("/faculty/dashboard")
    public String facultyDashboard(
            Principal principal, Model model) {

        AppUser faculty = userRepository
                .findByUsername(principal.getName())
                .orElseThrow();

        Long facultyId = faculty.getId();

        long total = leaveRepository
                .countByApplicantId(facultyId);

        long approved = leaveRepository
                .countByApplicantIdAndStatus(
                    facultyId, "APPROVED");

        long rejected = leaveRepository
                .countByApplicantIdAndStatus(
                    facultyId, "REJECTED");

        long pending = total - approved - rejected;

        long pendingResponsibilities =
                responsibilityRepository
                    .findByAlternativeFacultyId(facultyId)
                    .stream()
                    .filter(assignment ->
                        "PENDING".equals(
                            assignment.getResponseStatus()))
                    .count();

        model.addAttribute(
                "facultyName", faculty.getFullName());

        model.addAttribute(
                "department", faculty.getDepartment());

        model.addAttribute("total", total);
        model.addAttribute("approved", approved);
        model.addAttribute("rejected", rejected);
        model.addAttribute("pending", pending);

        model.addAttribute(
                "pendingResponsibilities",
                pendingResponsibilities);

        model.addAttribute("recentApplications",
                leaveRepository
                    .findByApplicantIdOrderBySubmittedAtDesc(
                        facultyId)
                    .stream()
                    .limit(5)
                    .toList());

        return "faculty-dashboard";
    }
}