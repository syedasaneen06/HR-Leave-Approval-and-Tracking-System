package com.gsss.hrapproval;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface LeaveApplicationRepository
        extends JpaRepository<LeaveApplication, Long> {

    List<LeaveApplication> findByApplicantId(
            Long applicantId);

    List<LeaveApplication> findByStatus(
            String status);

    List<LeaveApplication>
        findByApplicantIdOrderBySubmittedAtDesc(
            Long applicantId);

    long countByApplicantId(Long applicantId);

    long countByApplicantIdAndStatus(
            Long applicantId, String status);
}