package com.gsss.hrapproval;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class ApprovalHistoryController {

    private final ApprovalHistoryRepository repository;

    public ApprovalHistoryController(
            ApprovalHistoryRepository repository) {

        this.repository = repository;
    }

    @GetMapping("/mainhr/history")
    public String history(Model model) {

        model.addAttribute(
            "history",
            repository.findAllByOrderByActionAtDesc());

        return "approval-history";
    }
}