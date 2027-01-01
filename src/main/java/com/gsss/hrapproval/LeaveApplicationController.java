package com.gsss.hrapproval;

import java.security.Principal;
import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class LeaveApplicationController {

    private final LeaveApplicationRepository leaveRepository;

    private final AppUserRepository userRepository;

    private final FacultyAvailabilityService availabilityService;

    public LeaveApplicationController(
            LeaveApplicationRepository leaveRepository,
            AppUserRepository userRepository,
            FacultyAvailabilityService availabilityService) {

        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
    }

    @GetMapping("/leave/apply")
    public String showLeaveForm(Model model) {

        model.addAttribute(
                "leaveApplication",
                new LeaveApplication());

        return "leave-application";
    }

    @PostMapping("/leave/apply")
    public String submitLeave(
            @ModelAttribute("leaveApplication")
                    LeaveApplication leave,
            Model model,
            RedirectAttributes redirectAttributes,
            Principal principal) {

        if (leave.getFromDate() == null ||
                leave.getToDate() == null ||
                leave.getReason() == null ||
                leave.getReason().isBlank()) {

            model.addAttribute("error",
                    "Please fill in all required fields.");

            return "leave-application";
        }

        if (leave.getToDate()
                .isBefore(leave.getFromDate())) {

            model.addAttribute("error",
                    "End date cannot be before start date.");

            return "leave-application";
        }

        if (leave.getFromDate()
                .isBefore(LocalDate.now())) {

            model.addAttribute("error",
                    "Leave cannot be applied for past dates.");

            return "leave-application";
        }

        Optional<AppUser> faculty =
                userRepository.findByUsername(
                        principal.getName());

        if (faculty.isEmpty() ||
                !"FACULTY".equals(faculty.get().getRole()) ||
                !Boolean.TRUE.equals(
                    faculty.get().getActive())) {

            model.addAttribute("error",
                    "Active faculty record not found.");

            return "leave-application";
        }

        Long facultyId = faculty.get().getId();

        // Prevent overlapping leave applications

        if (!availabilityService.isAvailable(
                facultyId,
                leave.getFromDate(),
                leave.getToDate())) {

            model.addAttribute("error",
                    "You already have a leave application "
                    + "during these dates.");

            return "leave-application";
        }

        // Prevent conflict with accepted responsibilities

        if (availabilityService.hasResponsibilityConflict(
                facultyId,
                leave.getFromDate(),
                leave.getToDate())) {

            model.addAttribute("error",
                    "You have accepted another faculty's "
                    + "responsibility during these dates.");

            return "leave-application";
        }

        LeaveApplication application =
                new LeaveApplication();

        application.setApplicantId(facultyId);
        application.setFromDate(leave.getFromDate());
        application.setToDate(leave.getToDate());
        application.setReason(leave.getReason().trim());

        // TOC: Initial state of the DFA

        application.setStatus(
                LeaveStateMachine.State.SUBMITTED.name());

        leaveRepository.save(application);

        redirectAttributes.addFlashAttribute(
                "success",
                "Your leave application was submitted "
                + "successfully! Assign your responsibilities "
                + "to an alternative faculty member.");

        return "redirect:/leave/my-applications";
    }

    @GetMapping("/leave/my-applications")
    public String myApplications(
            Model model, Principal principal) {

        Optional<AppUser> faculty =
                userRepository.findByUsername(
                        principal.getName());

        if (faculty.isEmpty()) {

            model.addAttribute("error",
                    "Faculty record not found.");

            model.addAttribute("applications",
                    java.util.List.of());

            return "my-applications";
        }

        model.addAttribute("applications",
                leaveRepository.findByApplicantId(
                        faculty.get().getId()));

        return "my-applications";
    }
}