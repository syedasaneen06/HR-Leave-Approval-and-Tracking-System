package com.gsss.hrapproval;

import org.springframework.stereotype.Service;

@Service
public class DepartmentAccessService {

    private final AppUserRepository userRepository;

    public DepartmentAccessService(
            AppUserRepository userRepository) {

        this.userRepository = userRepository;
    }

    public boolean canHodAccess(
            String hodUsername, Long applicantId) {

        AppUser hod = userRepository
                .findByUsername(hodUsername)
                .orElse(null);

        AppUser applicant = userRepository
                .findById(applicantId)
                .orElse(null);

        if (hod == null || applicant == null) {
            return false;
        }

        if (!"HOD".equals(hod.getRole()) ||
                !Boolean.TRUE.equals(hod.getActive())) {

            return false;
        }

        if (hod.getDepartment() == null ||
                applicant.getDepartment() == null ||
                hod.getDepartment().isBlank() ||
                applicant.getDepartment().isBlank()) {

            return false;
        }

        return hod.getDepartment().trim()
                .equalsIgnoreCase(
                    applicant.getDepartment().trim());
    }
}