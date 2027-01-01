package com.gsss.hrapproval;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ResponsibilityAssignmentRepository
        extends JpaRepository<ResponsibilityAssignment, Long> {

    List<ResponsibilityAssignment>
        findByAlternativeFacultyId(Long facultyId);

    List<ResponsibilityAssignment>
        findByLeaveApplicationId(Long leaveApplicationId);
}