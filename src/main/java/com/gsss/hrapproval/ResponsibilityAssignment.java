package com.gsss.hrapproval;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "responsibility_assignments")
public class ResponsibilityAssignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "leave_application_id")
    private Long leaveApplicationId;

    @Column(name = "alternative_faculty_id")
    private Long alternativeFacultyId;

    @Column(name = "responsibility_description",
            columnDefinition = "TEXT")
    private String responsibilityDescription;

    @Column(name = "response_status")
    private String responseStatus = "PENDING";

    @Column(name = "response_remarks",
            columnDefinition = "TEXT")
    private String responseRemarks;

    @Column(name = "assigned_at")
    private LocalDateTime assignedAt;

    @Column(name = "responded_at")
    private LocalDateTime respondedAt;

    @PrePersist
    public void onCreate() {
        if (assignedAt == null) {
            assignedAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getLeaveApplicationId() {
        return leaveApplicationId;
    }

    public void setLeaveApplicationId(Long value) {
        this.leaveApplicationId = value;
    }

    public Long getAlternativeFacultyId() {
        return alternativeFacultyId;
    }

    public void setAlternativeFacultyId(Long value) {
        this.alternativeFacultyId = value;
    }

    public String getResponsibilityDescription() {
        return responsibilityDescription;
    }

    public void setResponsibilityDescription(String value) {
        this.responsibilityDescription = value;
    }

    public String getResponseStatus() {
        return responseStatus;
    }

    public void setResponseStatus(String value) {
        this.responseStatus = value;
    }

    public String getResponseRemarks() {
        return responseRemarks;
    }

    public void setResponseRemarks(String value) {
        this.responseRemarks = value;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setAssignedAt(LocalDateTime value) {
        this.assignedAt = value;
    }

    public LocalDateTime getRespondedAt() {
        return respondedAt;
    }

    public void setRespondedAt(LocalDateTime value) {
        this.respondedAt = value;
    }
}