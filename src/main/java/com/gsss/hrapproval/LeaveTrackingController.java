package com.gsss.hrapproval;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.security.Principal;
import java.util.List;
import java.util.Objects;

@Controller
public class LeaveTrackingController {

    private final LeaveApplicationRepository repository;
    private final ApprovalService approvalService;
    private final AppUserRepository userRepository;

    public LeaveTrackingController(
            LeaveApplicationRepository repository,
            ApprovalService approvalService,
            AppUserRepository userRepository) {

        this.repository = repository;
        this.approvalService = approvalService;
        this.userRepository = userRepository;
    }

    @GetMapping("/faculty/track/{id}")
    public String track(
            @PathVariable Long id,
            Principal principal,
            Model model) {

        AppUser faculty = userRepository
                .findByUsername(principal.getName())
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.FORBIDDEN));

        LeaveApplication leaveRecord = repository
                .findById(id)
                .orElseThrow(() ->
                    new ResponseStatusException(
                        HttpStatus.NOT_FOUND));

        if (!Objects.equals(
                leaveRecord.getApplicantId(),
                faculty.getId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN);
        }

        List<String> states = List.of(
                "SUBMITTED",
                "HOD_APPROVED",
                "HR_APPROVED",
                "PRINCIPAL_APPROVED",
                "APPROVED"
        );

        model.addAttribute("trackingId",
                leaveRecord.getId());

        model.addAttribute("trackingStatus",
                leaveRecord.getStatus());

        model.addAttribute("trackingFromDate",
                leaveRecord.getFromDate());

        model.addAttribute("trackingToDate",
                leaveRecord.getToDate());

        model.addAttribute("trackingReason",
                leaveRecord.getReason());

        model.addAttribute("currentStep",
                states.indexOf(leaveRecord.getStatus()));

        model.addAttribute("responsibilityAccepted",
                approvalService.responsibilitiesAccepted(id));

        return "leave-tracking";
    }
}
