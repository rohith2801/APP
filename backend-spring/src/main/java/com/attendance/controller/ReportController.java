package com.attendance.controller;

import com.attendance.entity.Attendance;
import com.attendance.entity.Employee;
import com.attendance.entity.Project;
import com.attendance.repository.AttendanceRepository;
import com.attendance.repository.EmployeeRepository;
import com.attendance.repository.ProjectRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.itextpdf.io.font.constants.StandardFonts;
import com.itextpdf.kernel.colors.ColorConstants;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Cell;
import com.itextpdf.layout.element.Paragraph;
import com.itextpdf.layout.element.Table;
import com.itextpdf.layout.properties.TextAlignment;
import lombok.SneakyThrows;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.util.*;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    @Autowired
    private AttendanceRepository attendanceRepository;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private ProjectRepository projectRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportReport(
            @RequestParam(required = false) String format,
            @RequestParam(required = false) String projectId,
            @RequestParam(required = false) Integer month,
            @RequestParam(required = false) Integer year,
            Authentication authentication) {
        try {
            if (format == null) {
                format = "pdf";
            }

            // Get attendance records based on filters
            List<Attendance> attendanceRecords = new ArrayList<>(attendanceRepository.findAll());

            if (projectId != null) {
                attendanceRecords = attendanceRecords.stream()
                        .filter(a -> projectId.equals(a.getProjectId()))
                        .toList();
            }
            if (month != null && year != null) {
                attendanceRecords = attendanceRecords.stream()
                        .filter(a -> month.equals(a.getMonth()) && year.equals(a.getYear()))
                        .toList();
            }

            // Get employee and project details
            Set<String> employeeIds = new HashSet<>();
            Set<String> projectIds = new HashSet<>();

            for (Attendance record : attendanceRecords) {
                employeeIds.add(record.getEmployeeId());
                projectIds.add(record.getProjectId());
            }

            Map<String, Employee> employeeMap = new HashMap<>();
            for (String id : employeeIds) {
                employeeRepository.findById(id).ifPresent(e -> employeeMap.put(e.getId(), e));
            }

            Map<String, Project> projectMap = new HashMap<>();
            for (String id : projectIds) {
                projectRepository.findById(id).ifPresent(p -> projectMap.put(p.getId(), p));
            }

            byte[] data;
            String filename;
            String mediaType;

            if ("excel".equals(format) || "xlsx".equals(format)) {
                data = generateExcelReport(attendanceRecords, employeeMap, projectMap);
                filename = "attendance_report.xlsx";
                mediaType = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";
            } else {
                data = generatePdfReport(attendanceRecords, employeeMap, projectMap);
                filename = "attendance_report.pdf";
                mediaType = "application/pdf";
            }

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType(mediaType));
            headers.setContentDispositionFormData("attachment", filename);

            return new ResponseEntity<>(data, headers, HttpStatus.OK);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private byte[] generatePdfReport(List<Attendance> attendanceRecords, Map<String, Employee> employeeMap, Map<String, Project> projectMap) throws Exception {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(outputStream);
        PdfDocument pdfDocument = new PdfDocument(writer);
        Document document = new Document(pdfDocument);

        // Add title
        Paragraph title = new Paragraph("Attendance Report")
                .setFont(com.itextpdf.kernel.font.PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
                .setFontSize(24)
                .setFontColor(ColorConstants.BLUE)
                .setTextAlignment(TextAlignment.CENTER);
        document.add(title);
        document.add(new Paragraph("\n"));

        // Create table
        float[] columnWidths = {3, 3, 2, 1.5f, 1.5f, 1.5f};
        Table table = new Table(columnWidths);

        // Add header
        addTableHeader(table, "Employee", "Project", "Month/Year", "Present", "Absent", "Leave");

        // Add data rows
        for (Attendance record : attendanceRecords) {
            Employee employee = employeeMap.get(record.getEmployeeId());
            Project project = projectMap.get(record.getProjectId());

            Map<String, Integer> statusCount = countStatuses(record);

            table.addCell(new Cell().add(new Paragraph(employee != null ? employee.getName() : "N/A")));
            table.addCell(new Cell().add(new Paragraph(project != null ? project.getName() : "N/A")));
            table.addCell(new Cell().add(new Paragraph(record.getMonth() + "/" + record.getYear())));
            table.addCell(new Cell().add(new Paragraph(statusCount.get("present").toString())));
            table.addCell(new Cell().add(new Paragraph(statusCount.get("absent").toString())));
            table.addCell(new Cell().add(new Paragraph(statusCount.get("leave").toString())));
        }

        document.add(table);
        document.close();

        return outputStream.toByteArray();
    }

    private byte[] generateExcelReport(List<Attendance> attendanceRecords, Map<String, Employee> employeeMap, Map<String, Project> projectMap) throws Exception {
        XSSFWorkbook workbook = new XSSFWorkbook();
        XSSFSheet sheet = workbook.createSheet("Attendance Report");

        // Create header style
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setColor(IndexedColors.WHITE.getIndex());
        headerFont.setBold(true);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.BLUE.getIndex());

        // Add header
        String[] headers = {"Employee", "Project", "Month/Year", "Present", "Absent", "Leave"};
        org.apache.poi.ss.usermodel.Row headerRow = sheet.createRow(0);
        for (int i = 0; i < headers.length; i++) {
            org.apache.poi.ss.usermodel.Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // Add data
        int rowNum = 1;
        for (Attendance record : attendanceRecords) {
            Employee employee = employeeMap.get(record.getEmployeeId());
            Project project = projectMap.get(record.getProjectId());

            Map<String, Integer> statusCount = countStatuses(record);

            org.apache.poi.ss.usermodel.Row row = sheet.createRow(rowNum++);
            row.createCell(0).setCellValue(employee != null ? employee.getName() : "N/A");
            row.createCell(1).setCellValue(project != null ? project.getName() : "N/A");
            row.createCell(2).setCellValue(record.getMonth() + "/" + record.getYear());
            row.createCell(3).setCellValue(statusCount.get("present"));
            row.createCell(4).setCellValue(statusCount.get("absent"));
            row.createCell(5).setCellValue(statusCount.get("leave"));
        }

        // Auto-resize columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        workbook.write(outputStream);
        workbook.close();

        return outputStream.toByteArray();
    }

    @SneakyThrows
    private void addTableHeader(Table table, String... headers) {
        for (String header : headers) {
            Cell cell = new Cell()
                    .add(new Paragraph(header)
                            .setFont(com.itextpdf.kernel.font.PdfFontFactory.createFont(StandardFonts.HELVETICA_BOLD))
                            .setFontColor(ColorConstants.WHITE))
                    .setBackgroundColor(ColorConstants.BLUE)
                    .setTextAlignment(TextAlignment.CENTER);
            table.addCell(cell);
        }
    }

    private Map<String, Integer> countStatuses(Attendance attendance) {
        Map<String, Integer> count = new HashMap<>();
        count.put("present", 0);
        count.put("absent", 0);
        count.put("leave", 0);
        count.put("holiday", 0);

        if (attendance.getRecords() != null) {
            try {
                Map<String, Map<String, String>> records = objectMapper.readValue(
                        attendance.getRecords(), new TypeReference<>() {});

                for (Map<String, String> dayData : records.values()) {
                    String status = dayData.getOrDefault("status", "");
                    if (count.containsKey(status)) {
                        count.put(status, count.get(status) + 1);
                    }
                }
            } catch (Exception e) {
                // Handle JSON parsing error
            }
        }

        return count;
    }
}

