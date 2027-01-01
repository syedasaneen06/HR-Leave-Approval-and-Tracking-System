package com.gsss.hrapproval;

import java.security.Principal;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ResponsibilityController {

    private final ResponsibilityAssignmentRepository repository;
    private final LeaveApplicationRepository leaveRepository;
    private final AppUserRepository userRepository;
    private final FacultyAvailabilityService availabilityService;

    public ResponsibilityController(
            ResponsibilityAssignmentRepository repository,
            LeaveApplicationRepository leaveRepository,
            AppUserRepository userRepository,
            FacultyAvailabilityService availabilityService) {

        this.repository = repository;
        this.leaveRepository = leaveRepository;
        this.userRepository = userRepository;
        this.availabilityService = availabilityService;
    }

    private AppUser currentFaculty(Principal principal) {

        return userRepository
                .findByUsername(principal.getName())
                .orElseThrow();
    }

    @GetMapping("/responsibilities")
    public String responsibilities(
            Principal principal, Model model) {

        AppUser faculty = currentFaculty(principal);

        List<LeaveApplication> myLeaves =
                leaveRepository.findByApplicantId(
                        faculty.getId());

        var myLeaveIds = myLeaves.stream()
                .map(LeaveApplication::getId)
                .toList();

        var outgoing = myLeaves.stream()
                .flatMap(leave -> repository
                    .findByLeaveApplicationId(leave.getId())
                    .stream())
                .toList();

        var eligibleLeaves = myLeaves.stream()
                .filter(leave ->
                    "SUBMITTED".equals(leave.getStatus()))
                .filter(leave -> repository
                    .findByLeaveApplicationId(leave.getId())
                    .isEmpty())
                .toList();

        model.addAttribute(
                "applications", eligibleLeaves);

        model.addAttribute("facultyList",
                userRepository.findAll().stream()
                    .filter(user ->
                        "FACULTY".equals(user.getRole()))
                    .filter(user ->
                        !Objects.equals(
                            user.getId(), faculty.getId()))
                    .toList());

        model.addAttribute("outgoing", outgoing);

        model.addAttribute("incoming",
                repository.findByAlternativeFacultyId(
                        faculty.getId()));

        model.addAttribute("myLeaveIds", myLeaveIds);

        model.addAttribute("editableLeaveIds",
                myLeaves.stream()
                    .filter(leave ->
                        "SUBMITTED".equals(leave.getStatus()))
                    .map(LeaveApplication::getId)
                    .toList());

        return "responsibilities";
    }

    @PostMapping("/responsibilities/assign")
    public String assign(
            @RequestParam Long leaveApplicationId,
            @RequestParam Long alternativeFacultyId,
            @RequestParam String description,
            Principal principal,
            RedirectAttributes flash) {

        AppUser applicant = currentFaculty(principal);

        LeaveApplication leave = leaveRepository
                .findById(leaveApplicationId)
                .orElse(null);

        AppUser alternative = userRepository
                .findById(alternativeFacultyId)
                .orElse(null);

        if (leave == null ||
                !Objects.equals(leave.getApplicantId(),
                        applicant.getId()) ||
                !"SUBMITTED".equals(leave.getStatus()) ||
                alternative == null ||
                !"FACULTY".equals(alternative.getRole()) ||
                Objects.equals(applicant.getId(),
                        alternativeFacultyId) ||
                description.isBlank()) {

            flash.addFlashAttribute("error",
                    "Invalid leave or alternative faculty.");

            return "redirect:/responsibilities";
        }

        if (!repository
                .findByLeaveApplicationId(leaveApplicationId)
                .isEmpty()) {

            flash.addFlashAttribute("error",
                    "Responsibility already assigned.");

            return "redirect:/responsibilities";
        }

        // Faculty availability validation

        if (!availabilityService.isAvailable(
                alternativeFacultyId,
                leave.getFromDate(),
                leave.getToDate())) {

            flash.addFlashAttribute("error",
                    "Selected faculty is unavailable "
                    + "during these dates.");

            return "redirect:/responsibilities";
        }

        ResponsibilityAssignment assignment =
                new ResponsibilityAssignment();

        assignment.setLeaveApplicationId(
                leaveApplicationId);

        assignment.setAlternativeFacultyId(
                alternativeFacultyId);

        assignment.setResponsibilityDescription(
                description);

        // TOC: Initial responsibility state

        assignment.setResponseStatus(
                ResponsibilityStateMachine
                        .State.PENDING.name());

        assignment.setAssignedAt(LocalDateTime.now());

        repository.save(assignment);

        flash.addFlashAttribute("success",
                "Responsibility assigned successfully.");

        return "redirect:/responsibilities";
    }

    @PostMapping("/responsibilities/respond/{id}")
    public String respond(
            @PathVariable Long id,
            @RequestParam String action,
            @RequestParam(defaultValue = "") String remarks,
            Principal principal,
            RedirectAttributes flash) {

        AppUser faculty = currentFaculty(principal);

        ResponsibilityAssignment assignment =
                repository.findById(id).orElse(null);

        if (assignment == null ||
                !Objects.equals(
                    assignment.getAlternativeFacultyId(),
                    faculty.getId())) {

            flash.addFlashAttribute("error",
                    "Unauthorized responsibility.");

            return "redirect:/responsibilities";
        }

        LeaveApplication leave = leaveRepository
                .findById(
                    assignment.getLeaveApplicationId())
                .orElseThrow();

        if (!"SUBMITTED".equals(leave.getStatus())) {

            flash.addFlashAttribute("error",
                    "Leave is no longer awaiting responsibility.");

            return "redirect:/responsibilities";
        }

        if (!"ACCEPT".equals(action) &&
                !"REJECT".equals(action)) {

            flash.addFlashAttribute("error",
                    "Invalid response.");

            return "redirect:/responsibilities";
        }

        // Recheck availability before accepting

        if ("ACCEPT".equals(action) &&
                !availabilityService.isAvailable(
                    faculty.getId(),
                    leave.getFromDate(),
                    leave.getToDate())) {

            flash.addFlashAttribute("error",
                    "You have overlapping leave dates. "
                    + "You cannot accept this responsibility.");

            return "redirect:/responsibilities";
        }

        var currentState =
                ResponsibilityStateMachine.State.valueOf(
                        assignment.getResponseStatus());

        var event =
                ResponsibilityStateMachine.Event.valueOf(
                        action);

        // TOC: Execute DFA transition

        var nextState =
                ResponsibilityStateMachine.transition(
                        currentState, event);

        if (nextState ==
                ResponsibilityStateMachine.State.INVALID) {

            flash.addFlashAttribute("error",
                    "Invalid state transition.");

            return "redirect:/responsibilities";
        }

        assignment.setResponseStatus(nextState.name());
        assignment.setResponseRemarks(remarks);
        assignment.setRespondedAt(LocalDateTime.now());

        repository.save(assignment);

        flash.addFlashAttribute("success",
                "Your response has been recorded.");

        return "redirect:/responsibilities";
    }

    @PostMapping("/responsibilities/reassign/{id}")
    public String reassign(
            @PathVariable Long id,
            @RequestParam Long alternativeFacultyId,
            Principal principal,
            RedirectAttributes flash) {

        AppUser applicant = currentFaculty(principal);

        ResponsibilityAssignment assignment =
                repository.findById(id).orElse(null);

        AppUser alternative = userRepository
                .findById(alternativeFacultyId)
                .orElse(null);

        if (assignment == null ||
                alternative == null ||
                !"FACULTY".equals(alternative.getRole())) {

            flash.addFlashAttribute("error",
                    "Invalid responsibility or faculty.");

            return "redirect:/responsibilities";
        }

        LeaveApplication leave = leaveRepository
                .findById(
                    assignment.getLeaveApplicationId())
                .orElseThrow();

        if (!Objects.equals(leave.getApplicantId(),
                    applicant.getId()) ||
                !"SUBMITTED".equals(leave.getStatus()) ||
                Objects.equals(applicant.getId(),
                    alternativeFacultyId) ||
                Objects.equals(
                    assignment.getAlternativeFacultyId(),
                    alternativeFacultyId)) {

            flash.addFlashAttribute("error",
                    "Select another eligible faculty member.");

            return "redirect:/responsibilities";
        }

        var currentState =
                ResponsibilityStateMachine.State.valueOf(
                        assignment.getResponseStatus());

        // TOC: REJECTED -> PENDING

        var nextState =
                ResponsibilityStateMachine.transition(
                    currentState,
                    ResponsibilityStateMachine.Event.REASSIGN);

        if (nextState ==
                ResponsibilityStateMachine.State.INVALID) {

            flash.addFlashAttribute("error",
                    "Only rejected responsibilities "
                    + "can be reassigned.");

            return "redirect:/responsibilities";
        }

        // Check alternative faculty availability

        if (!availabilityService.isAvailable(
                alternativeFacultyId,
                leave.getFromDate(),
                leave.getToDate())) {

            flash.addFlashAttribute("error",
                    "Selected faculty already has "
                    + "overlapping leave.");

            return "redirect:/responsibilities";
        }

        assignment.setAlternativeFacultyId(
                alternativeFacultyId);

        assignment.setResponseStatus(nextState.name());
        assignment.setResponseRemarks(null);
        assignment.setRespondedAt(null);
        assignment.setAssignedAt(LocalDateTime.now());

        repository.save(assignment);

        flash.addFlashAttribute("success",
                "Responsibility reassigned successfully.");

        return "redirect:/responsibilities";
    }
}