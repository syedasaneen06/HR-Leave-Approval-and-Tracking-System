package com.gsss.hrapproval;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;

@Controller
public class MainHrController {

    private final LeaveApplicationRepository repository;

    public MainHrController(
            LeaveApplicationRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/mainhr/records")
    public String records(
            @RequestParam(defaultValue = "ALL")
            String status,
            Model model) {

        var all = repository.findAll();

        var filtered = all.stream()
                .filter(a -> "ALL".equals(status)
                    || status.equals(a.getStatus()))
                .toList();

        model.addAttribute("applications", filtered);
        model.addAttribute("selectedStatus", status);
        model.addAttribute("total", all.size());

        model.addAttribute("approved",
                all.stream().filter(a ->
                    "APPROVED".equals(a.getStatus()))
                    .count());

        model.addAttribute("rejected",
                all.stream().filter(a ->
                    "REJECTED".equals(a.getStatus()))
                    .count());

        model.addAttribute("pending",
                all.stream().filter(a ->
                    !"APPROVED".equals(a.getStatus())
                    && !"REJECTED".equals(a.getStatus()))
                    .count());

        return "main-hr-records";
    }

    @GetMapping("/mainhr/report")
    @ResponseBody
    public ResponseEntity<String> downloadReport() {

        StringBuilder csv = new StringBuilder();

        csv.append(
            "Leave ID,From Date,To Date,Reason,Status\n");

        for (var application : repository.findAll()) {

            csv.append(csvValue(application.getId()))
                .append(",")
                .append(csvValue(application.getFromDate()))
                .append(",")
                .append(csvValue(application.getToDate()))
                .append(",")
                .append(csvValue(application.getReason()))
                .append(",")
                .append(csvValue(application.getStatus()))
                .append("\n");
        }

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                    "attachment; filename=leave-report.csv")
                .header(HttpHeaders.CONTENT_TYPE,
                    "text/csv; charset=UTF-8")
                .body(csv.toString());
    }

    private String csvValue(Object value) {

        String text = value == null
                ? "" : value.toString();

        if (text.stripLeading().matches(
                "(?s)^[=+\\-@].*")) {
            text = "'" + text;
        }

        return "\"" + text.replace("\"", "\"\"") + "\"";
    }
}