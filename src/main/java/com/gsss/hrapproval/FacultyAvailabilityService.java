package com.gsss.hrapproval;

import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.Objects;

@Service
public class FacultyAvailabilityService {

    private final LeaveApplicationRepository repository;

    private final ResponsibilityAssignmentRepository
            responsibilityRepository;

    public FacultyAvailabilityService(
            LeaveApplicationRepository repository,
            ResponsibilityAssignmentRepository
                    responsibilityRepository) {

        this.repository = repository;

        this.responsibilityRepository =
                responsibilityRepository;
    }

    public boolean isAvailable(
            Long facultyId,
            LocalDate fromDate,
            LocalDate toDate) {

        return isAvailable(
                facultyId, fromDate, toDate, null);
    }

    public boolean isAvailable(
            Long facultyId,
            LocalDate fromDate,
            LocalDate toDate,
            Long excludedLeaveId) {

        if (facultyId == null ||
                fromDate == null ||
                toDate == null ||
                fromDate.isAfter(toDate)) {

            return false;
        }

        return repository.findByApplicantId(facultyId)
                .stream()
                .filter(leave ->
                    !Objects.equals(
                        leave.getId(), excludedLeaveId))
                .filter(leave ->
                    !"REJECTED".equals(leave.getStatus()))
                .noneMatch(leave ->
                    overlaps(
                        leave.getFromDate(),
                        leave.getToDate(),
                        fromDate,
                        toDate));
    }

    public boolean hasResponsibilityConflict(
            Long facultyId,
            LocalDate fromDate,
            LocalDate toDate) {

        return responsibilityRepository
                .findByAlternativeFacultyId(facultyId)
                .stream()
                .filter(assignment ->
                    "ACCEPTED".equals(
                        assignment.getResponseStatus()))
                .map(assignment ->
                    repository.findById(
                        assignment.getLeaveApplicationId())
                        .orElse(null))
                .filter(Objects::nonNull)
                .filter(leave ->
                    !"REJECTED".equals(leave.getStatus()))
                .anyMatch(leave ->
                    overlaps(
                        leave.getFromDate(),
                        leave.getToDate(),
                        fromDate,
                        toDate));
    }

    private boolean overlaps(
            LocalDate firstFrom,
            LocalDate firstTo,
            LocalDate secondFrom,
            LocalDate secondTo) {

        return !firstFrom.isAfter(secondTo)
                && !firstTo.isBefore(secondFrom);
    }
}