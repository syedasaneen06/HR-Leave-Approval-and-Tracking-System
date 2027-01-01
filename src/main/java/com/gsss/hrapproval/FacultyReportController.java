package com.gsss.hrapproval;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class FacultyReportController {

    private final AppUserRepository users;

    public FacultyReportController(
            AppUserRepository users) {

        this.users = users;
    }

    @GetMapping("/mainhr/faculty-reports")
    public String facultyReports(Model model) {

        var faculty = users.findAll()
                .stream()
                .filter(u -> "FACULTY".equals(u.getRole()))
                .toList();

        model.addAttribute("faculty", faculty);

        return "faculty-reports";
    }
}