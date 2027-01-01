package com.gsss.hrapproval;

import java.security.Principal;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ApprovalController {

    private final LeaveApplicationRepository repository;
    private final ApprovalService approvalService;
    private final DepartmentAccessService departmentAccessService;

    public ApprovalController(
            LeaveApplicationRepository repository,
            ApprovalService approvalService,
            DepartmentAccessService departmentAccessService) {

        this.repository = repository;
        this.approvalService = approvalService;
        this.departmentAccessService =
                departmentAccessService;
    }

    private String dashboard(
            String status,
            String role,
            String base,
            Principal principal,
            Model model) {

        var applications = repository
                .findByStatus(status)
                .stream()
                .filter(app ->
                    !"HOD".equals(role) ||
                    departmentAccessService.canHodAccess(
                        principal.getName(),
                        app.getApplicantId()))
                .toList();

        var ready = applications.stream()
                .filter(app -> approvalService
                    .responsibilitiesAccepted(app.getId()))
                .toList();

        model.addAttribute("applications", ready);
        model.addAttribute("role", role);
        model.addAttribute("base", base);

        model.addAttribute("waitingCount",
                applications.size() - ready.size());

        return "approval-dashboard";
    }

    @GetMapping("/hod/dashboard")
    public String hodDashboard(
            Principal principal, Model model) {

        return dashboard(
                "SUBMITTED", "HOD", "/hod",
                principal, model);
    }

    @GetMapping("/hr/dashboard")
    public String hrDashboard(
            Principal principal, Model model) {

        return dashboard(
                "HOD_APPROVED", "HR", "/hr",
                principal, model);
    }

    @GetMapping("/principal/dashboard")
    public String principalDashboard(
            Principal principal, Model model) {

        return dashboard(
                "HR_APPROVED", "Principal", "/principal",
                principal, model);
    }

    @GetMapping("/mainhr/dashboard")
    public String mainHrDashboard(
            Principal principal, Model model) {

        return dashboard(
                "PRINCIPAL_APPROVED", "Main HR", "/mainhr",
                principal, model);
    }

    @PostMapping("/hod/approve/{id}")
    public String hodApprove(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.HOD_APPROVE,
                "/hod/dashboard", remarks, flash);
    }

    @PostMapping("/hod/reject/{id}")
    public String hodReject(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.HOD_REJECT,
                "/hod/dashboard", remarks, flash);
    }

    @PostMapping("/hr/approve/{id}")
    public String hrApprove(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.HR_APPROVE,
                "/hr/dashboard", remarks, flash);
    }

    @PostMapping("/hr/reject/{id}")
    public String hrReject(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.HR_REJECT,
                "/hr/dashboard", remarks, flash);
    }

    @PostMapping("/principal/approve/{id}")
    public String principalApprove(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.PRINCIPAL_APPROVE,
                "/principal/dashboard", remarks, flash);
    }

    @PostMapping("/principal/reject/{id}")
    public String principalReject(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.PRINCIPAL_REJECT,
                "/principal/dashboard", remarks, flash);
    }

    @PostMapping("/mainhr/approve/{id}")
    public String mainHrApprove(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.MAIN_HR_APPROVE,
                "/mainhr/dashboard", remarks, flash);
    }

    @PostMapping("/mainhr/reject/{id}")
    public String mainHrReject(
            @PathVariable Long id,
            @RequestParam("remarks") String remarks,
            RedirectAttributes flash) {

        return process(id,
                LeaveStateMachine.Event.MAIN_HR_REJECT,
                "/mainhr/dashboard", remarks, flash);
    }

    private String process(
            Long id,
            LeaveStateMachine.Event event,
            String redirect,
            String remarks,
            RedirectAttributes flash) {

        try {

            if (remarks == null || remarks.isBlank()) {
                throw new IllegalArgumentException(
                    "Please enter approval remarks.");
            }

            approvalService.processApproval(
                    id, event, remarks);

            flash.addFlashAttribute("success",
                    "Application updated successfully.");

        } catch (IllegalArgumentException |
                 IllegalStateException ex) {

            flash.addFlashAttribute(
                    "error", ex.getMessage());
        }

        return "redirect:" + redirect;
    }
}