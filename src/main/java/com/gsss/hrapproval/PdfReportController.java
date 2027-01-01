package com.gsss.hrapproval;

import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.core.io.ClassPathResource;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.awt.Color;

@Controller
public class PdfReportController {

    private final LeaveApplicationRepository leaves;
    private final AppUserRepository users;
    private final ResponsibilityAssignmentRepository responsibilities;
    private final ApprovalHistoryRepository history;

    public PdfReportController(
            LeaveApplicationRepository leaves,
            AppUserRepository users,
            ResponsibilityAssignmentRepository responsibilities,
            ApprovalHistoryRepository history) {

        this.leaves = leaves;
        this.users = users;
        this.responsibilities = responsibilities;
        this.history = history;
    }

    @GetMapping("/mainhr/report/pdf")
    public ResponseEntity<byte[]> downloadPdf()
            throws Exception {

        return generatePdf(null);
    }

    @GetMapping("/mainhr/report/pdf/faculty/{facultyId}")
    public ResponseEntity<byte[]> downloadFacultyPdf(
            @org.springframework.web.bind.annotation.PathVariable("facultyId")
            Long facultyId) throws Exception {

        var faculty = users.findById(facultyId);

        if (faculty.isEmpty() ||
                !"FACULTY".equals(faculty.get().getRole())) {
            return ResponseEntity.notFound().build();
        }

        return generatePdf(facultyId);
    }

    @GetMapping("/faculty/report/pdf")
    public ResponseEntity<byte[]> downloadMyPdf(
            java.security.Principal principal)
            throws Exception {

        var faculty = users.findByUsername(
                principal.getName());

        if (faculty.isEmpty() ||
                !"FACULTY".equals(faculty.get().getRole())) {

            return ResponseEntity.status(403).build();
        }

        return generatePdf(faculty.get().getId());
    }

    @GetMapping("/mainhr/report/pdf/leave/{leaveId}")
    public ResponseEntity<byte[]> downloadSingleLeavePdf(
            @org.springframework.web.bind.annotation.PathVariable("leaveId")
            Long leaveId) throws Exception {

        var leave = leaves.findById(leaveId);

        if (leave.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        return generatePdf(
                leave.get().getApplicantId(), leaveId);
    }

    @GetMapping("/faculty/report/pdf/leave/{leaveId}")
    public ResponseEntity<byte[]> downloadMySingleLeavePdf(
            @org.springframework.web.bind.annotation.PathVariable("leaveId")
            Long leaveId,
            java.security.Principal principal)
            throws Exception {

        var faculty = users.findByUsername(
                principal.getName());

        var leave = leaves.findById(leaveId);

        if (faculty.isEmpty() || leave.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        if (!"FACULTY".equals(faculty.get().getRole()) ||
                !java.util.Objects.equals(
                    faculty.get().getId(),
                    leave.get().getApplicantId())) {

            return ResponseEntity.status(403).build();
        }

        return generatePdf(faculty.get().getId(), leaveId);
    }

    private final Color NAVY = new Color(20, 42, 70);
    private final Color MAROON = new Color(120, 20, 63);
    private final Color LIGHT = new Color(240, 244, 249);
    private final Color BORDER = new Color(210, 218, 228);
    private final Color GREEN = new Color(25, 110, 65);

    private final Font normal = FontFactory.getFont(
            FontFactory.HELVETICA, 10, Color.BLACK);

    private final Font bold = FontFactory.getFont(
            FontFactory.HELVETICA_BOLD, 10, NAVY);

    private final Font small = FontFactory.getFont(
            FontFactory.HELVETICA, 8, Color.GRAY);

    private ResponseEntity<byte[]> generatePdf(Long facultyId)
            throws Exception {

        return generatePdf(facultyId, null);
    }

    private ResponseEntity<byte[]> generatePdf(
            Long facultyId, Long leaveId) throws Exception {

        ByteArrayOutputStream output =
                new ByteArrayOutputStream();

        Document document = new Document(
                PageSize.A4, 32, 32, 28, 28);

        PdfWriter.getInstance(document, output);

        document.addTitle("Faculty Leave Approval Record");
        document.addAuthor("Faculty Leave Management System");
        document.open();

        var applications = facultyId == null
                ? leaves.findAll()
                : leaves.findByApplicantIdOrderBySubmittedAtDesc(
                        facultyId);

        if (leaveId != null) {
            applications = applications.stream()
                    .filter(a -> leaveId.equals(a.getId()))
                    .toList();
        }

        if (applications.isEmpty()) {
            addLetterhead(document);
            document.add(new Paragraph(
                    "No leave applications found.", normal));
        }

        boolean first = true;

        for (var application : applications) {

            if (!first) {
                document.newPage();
            }

            first = false;

            addLetterhead(document);

            Paragraph title = new Paragraph(
                    "FACULTY LEAVE APPROVAL RECORD",
                    FontFactory.getFont(
                        FontFactory.HELVETICA_BOLD,
                        16, MAROON));

            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(10);
            document.add(title);

            String status = safe(application.getStatus());

            var reference = table(2);

            cell(reference,
                    "Reference: LEAVE-" +
                    String.format("%04d", application.getId()),
                    bold, LIGHT);

            cell(reference,
                    "Status: " + readable(status),
                    FontFactory.getFont(
                        FontFactory.HELVETICA_BOLD,
                        10, statusColor(status)), LIGHT);

            document.add(reference);

            var faculty = users.findById(
                    application.getApplicantId());

            section(document, "01  FACULTY INFORMATION");

            var info = table(2);
            info.setWidths(new float[]{1, 2});

            detail(info, "Faculty Name",
                    faculty.map(AppUser::getFullName)
                           .orElse("Unknown"));

            detail(info, "Faculty ID",
                    application.getApplicantId());

            detail(info, "Department",
                    faculty.map(AppUser::getDepartment)
                           .orElse("Unknown"));

            detail(info, "Submitted On",
                    formatted(application.getSubmittedAt()));

            document.add(info);

            section(document, "02  LEAVE APPLICATION");

            var leave = table(2);
            leave.setWidths(new float[]{1, 2});

            detail(leave, "From Date",
                    formatted(application.getFromDate()));

            detail(leave, "To Date",
                    formatted(application.getToDate()));

            if (application.getFromDate() != null &&
                    application.getToDate() != null) {

                long days = java.time.temporal.ChronoUnit.DAYS
                        .between(application.getFromDate(),
                                 application.getToDate()) + 1;

                detail(leave, "Duration",
                        days + " calendar day(s)");
            }

            detail(leave, "Reason for Leave",
                    application.getReason());

            document.add(leave);

            section(document, "03  RESPONSIBILITY ARRANGEMENT");

            var assignments =
                    responsibilities.findByLeaveApplicationId(
                            application.getId());

            if (assignments.isEmpty()) {
                document.add(new Paragraph(
                        "No responsibility assigned.", normal));
            }

            for (var assignment : assignments) {

                String alternative = "Unknown";

                if (assignment.getAlternativeFacultyId() != null) {
                    alternative = users.findById(
                            assignment.getAlternativeFacultyId())
                            .map(AppUser::getFullName)
                            .orElse("Unknown");
                }

                var duty = table(2);
                duty.setWidths(new float[]{1, 2});

                detail(duty, "Alternative Faculty", alternative);

                detail(duty, "Assigned Responsibilities",
                        assignment.getResponsibilityDescription());

                detail(duty, "Response",
                        readable(assignment.getResponseStatus()));

                detail(duty, "Faculty Remarks",
                        remarks(assignment.getResponseRemarks()));

                detail(duty, "Assigned On",
                        formatted(assignment.getAssignedAt()));

                detail(duty, "Responded On",
                        formatted(assignment.getRespondedAt()));

                document.add(duty);
            }

            section(document,
                    "04  APPROVAL DECISIONS AND OFFICIAL REMARKS");

            var records =
                    history.findByLeaveApplicationIdOrderByActionAtAsc(
                            application.getId());

            var approvals = table(3);
            approvals.setWidths(new float[]{1.1f, 1.3f, 2.6f});

            Font white = FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    9, Color.WHITE);

            cell(approvals, "Authority", white, NAVY);
            cell(approvals, "Decision / Date", white, NAVY);
            cell(approvals, "Official Remarks", white, NAVY);

            approvals.setHeaderRows(1);

            if (records.isEmpty()) {
                cell(approvals, "-", normal, LIGHT);
                cell(approvals, "Awaiting approval", normal, LIGHT);
                cell(approvals, "No decisions recorded.",
                        normal, LIGHT);
            }

            for (var record : records) {

                String action = safe(record.getAction());

                String decision = action.contains("REJECT")
                        ? "Rejected"
                        : action.contains("APPROVE")
                        ? "Approved" : readable(action);

                String approver = safe(record.getApprovedBy());

                String name = users.findByUsername(approver)
                        .map(AppUser::getFullName)
                        .orElse(approver);

                cell(approvals,
                        readable(record.getApproverRole())
                        + "\n" + name
                        + "\n(" + approver + ")",
                        bold, LIGHT);

                cell(approvals,
                        decision + "\n"
                        + formatted(record.getActionAt()),
                        normal, Color.WHITE);

                cell(approvals,
                        remarks(record.getRemarks()),
                        normal, Color.WHITE);
            }

            document.add(approvals);

            section(document, "05  FINAL DECISION");

            var result = table(1);

            String finalDecision = "APPROVED".equals(status)
                    ? "LEAVE APPROVED"
                    : "REJECTED".equals(status)
                    ? "LEAVE REJECTED"
                    : "CURRENT STATUS: " + readable(status);

            cell(result, finalDecision,
                    FontFactory.getFont(
                        FontFactory.HELVETICA_BOLD,
                        13, statusColor(status)), LIGHT);

            document.add(result);

            Paragraph footer = new Paragraph(
                    "This is a system-generated record based on "
                    + "the electronic leave approval history.\n"
                    + "Generated on: "
                    + formatted(LocalDateTime.now()),
                    small);

            footer.setAlignment(Element.ALIGN_CENTER);
            footer.setSpacingBefore(10);
            document.add(footer);
        }

        document.close();

        String filename = leaveId != null
                ? "leave-" + leaveId + "-report.pdf"
                : facultyId == null
                ? "consolidated-leave-report.pdf"
                : "faculty-" + facultyId + "-leave-report.pdf";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=" + filename)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(MediaType.APPLICATION_PDF)
                .body(output.toByteArray());
    }

    private void addLetterhead(Document document)
            throws Exception {

        ClassPathResource logo = new ClassPathResource(
                "static/images/college-logo.png");

        if (logo.exists()) {
            try (InputStream input = logo.getInputStream()) {

                Image image = Image.getInstance(
                        input.readAllBytes());

                image.scaleToFit(500, 90);
                image.setAlignment(Element.ALIGN_CENTER);
                image.setSpacingAfter(8);

                document.add(image);
            }
        } else {
            Paragraph college = new Paragraph(
                    "GSSS Institute of Engineering "
                    + "and Technology for Women, Mysuru", bold);

            college.setAlignment(Element.ALIGN_CENTER);
            document.add(college);
        }
    }

    private com.lowagie.text.pdf.PdfPTable table(int columns) {

        var table = new com.lowagie.text.pdf.PdfPTable(columns);

        table.setWidthPercentage(100);
        table.setSpacingAfter(4);
        table.setSplitRows(true);

        return table;
    }

    private void cell(
            com.lowagie.text.pdf.PdfPTable table,
            String text, Font font, Color background) {

        var cell = new com.lowagie.text.pdf.PdfPCell(
                new Phrase(safe(text), font));

        cell.setBackgroundColor(background);
        cell.setBorderColor(BORDER);
        cell.setBorderWidth(0.5f);
        cell.setPadding(5);
        cell.setVerticalAlignment(Element.ALIGN_MIDDLE);

        table.addCell(cell);
    }

    private void detail(
            com.lowagie.text.pdf.PdfPTable table,
            String label, Object value) {

        cell(table, label, bold, LIGHT);
        cell(table, safe(value), normal, Color.WHITE);
    }

    private void section(Document document, String text)
            throws DocumentException {

        var section = table(1);

        section.setSpacingBefore(6);

        cell(section, text,
                FontFactory.getFont(
                    FontFactory.HELVETICA_BOLD,
                    10, Color.WHITE), NAVY);

        document.add(section);
    }

    private Color statusColor(String status) {

        if ("APPROVED".equals(status)) {
            return GREEN;
        }

        if ("REJECTED".equals(status)) {
            return new Color(180, 30, 30);
        }

        return new Color(170, 95, 15);
    }

    private String remarks(String value) {
        return value == null || value.isBlank()
                ? "No remarks recorded." : value;
    }

    private String readable(Object value) {
        return safe(value).replace('_', ' ');
    }

    private String formatted(Object value) {

        if (value instanceof LocalDateTime dateTime) {
            return dateTime.format(
                    DateTimeFormatter.ofPattern(
                        "dd MMM yyyy, hh:mm a"));
        }

        if (value instanceof java.time.LocalDate date) {
            return date.format(
                    DateTimeFormatter.ofPattern("dd MMM yyyy"));
        }

        return safe(value);
    }

    private String safe(Object value) {
        return value == null ? "-" : value.toString();
    }
}