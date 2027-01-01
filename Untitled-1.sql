USE hr_approval;

CREATE TABLE responsibility_assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,

    leave_application_id BIGINT NOT NULL,

    alternative_faculty_id BIGINT NOT NULL,

    responsibility_description TEXT NOT NULL,

    response_status VARCHAR(20) DEFAULT 'PENDING',

    response_remarks TEXT,

    assigned_at DATETIME DEFAULT CURRENT_TIMESTAMP,

    responded_at DATETIME,

    CONSTRAINT fk_responsibility_leave
        FOREIGN KEY (leave_application_id)
        REFERENCES leave_applications(id),

    CONSTRAINT fk_responsibility_faculty
        FOREIGN KEY (alternative_faculty_id)
        REFERENCES users(id)
);