package com.gsss.hrapproval;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.LocalDateTime;

@Service
public class ApprovalService {

    private final LeaveApplicationRepository repository;

    private final ResponsibilityAssignmentRepository
            responsibilityRepository;

    private final ApprovalHistoryRepository
            historyRepository;

    private final DepartmentAccessService
            departmentAccessService;

    private final FacultyAvailabilityService
            availabilityService;

    public ApprovalService(
            LeaveApplicationRepository repository,
            ResponsibilityAssignmentRepository
                    responsibilityRepository,
            ApprovalHistoryRepository historyRepository,
            DepartmentAccessService departmentAccessService,
            FacultyAvailabilityService availabilityService) {

        this.repository = repository;

        this.responsibilityRepository =
                responsibilityRepository;

        this.historyRepository = historyRepository;

        this.departmentAccessService =
                departmentAccessService;

        this.availabilityService = availabilityService;
    }

    public boolean responsibilitiesAccepted(Long leaveId) {

        var assignments = responsibilityRepository
                .findByLeaveApplicationId(leaveId);

        return !assignments.isEmpty()
                && assignments.stream().allMatch(
                    assignment -> "ACCEPTED".equals(
                        assignment.getResponseStatus()));
    }

    @Transactional
    public void processApproval(
            Long id,
            LeaveStateMachine.Event event) {
        processApproval(id, event, null);
    }

    @Transactional
    public void processApproval(
            Long id,
            LeaveStateMachine.Event event,
            String remarks) {

        if (remarks != null && remarks.length() > 1000) {
            throw new IllegalArgumentException(
                "Remarks must not exceed 1000 characters.");
        }

        LeaveApplication application =
                repository.findById(id)
                .orElseThrow(() ->
                    new IllegalArgumentException(
                        "Application not found"));

        Authentication authentication =
                SecurityContextHolder.getContext()
                        .getAuthentication();

        String requiredRole = switch (event) {

            case HOD_APPROVE, HOD_REJECT ->
                    "ROLE_HOD";

            case HR_APPROVE, HR_REJECT ->
                    "ROLE_HR";

            case PRINCIPAL_APPROVE, PRINCIPAL_REJECT ->
                    "ROLE_PRINCIPAL";

            case MAIN_HR_APPROVE, MAIN_HR_REJECT ->
                    "ROLE_MAIN_HR";
        };

        if (authentication == null ||
                !authentication.isAuthenticated() ||
                authentication.getAuthorities().stream()
                    .noneMatch(authority ->
                        requiredRole.equals(
                            authority.getAuthority()))) {

            throw new IllegalStateException(
                    "Unauthorized approval action.");
        }

        // Department-wise HOD authorization

        if ("ROLE_HOD".equals(requiredRole) &&
                !departmentAccessService.canHodAccess(
                    authentication.getName(),
                    application.getApplicantId())) {

            throw new IllegalStateException(
                    "You cannot approve or reject leave "
                    + "from another department.");
        }

        if (!responsibilitiesAccepted(id)) {

            throw new IllegalStateException(
                "Responsibility must be accepted first.");
        }

        // Recheck availability before approval

        if (event.name().endsWith("_APPROVE")) {

            var assignments = responsibilityRepository
                    .findByLeaveApplicationId(id);

            boolean available = assignments.stream()
                    .allMatch(assignment ->
                        availabilityService.isAvailable(
                            assignment.getAlternativeFacultyId(),
                            application.getFromDate(),
                            application.getToDate()));

            if (!available) {

                throw new IllegalStateException(
                        "Alternative faculty is unavailable "
                        + "during the requested leave dates.");
            }
        }

        String previousStatus = application.getStatus();

        LeaveStateMachine.State currentState =
                LeaveStateMachine.State.valueOf(
                        previousStatus);

        // TOC: DFA transition function

        LeaveStateMachine.State nextState =
                LeaveStateMachine.transition(
                        currentState, event);

        if (nextState ==
                LeaveStateMachine.State.INVALID) {

            throw new IllegalStateException(
                    "Invalid approval sequence!");
        }

        application.setStatus(nextState.name());

        repository.save(application);

        // Store approval history

        ApprovalHistory history =
                new ApprovalHistory();

        history.setLeaveApplicationId(id);

        history.setApprovedBy(
                authentication.getName());

        history.setApproverRole(
                requiredRole.replaceFirst("^ROLE_", ""));

        history.setAction(event.name());

        history.setPreviousStatus(previousStatus);

        history.setNewStatus(nextState.name());

        history.setActionAt(LocalDateTime.now());

        history.setRemarks(
                remarks == null ? null : remarks.trim());

        historyRepository.save(history);
    }
}