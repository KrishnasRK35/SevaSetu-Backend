package com.givegita.quizreport.controller;

import com.givegita.quizreport.service.StickerGenerationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@RestController
@RequestMapping("/api/stickers")
@CrossOrigin(origins = "*")
public class StickerController {

    @Autowired
    private StickerGenerationService stickerGenerationService;

    @PostMapping(value = "/generate", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> generateStickers(
            @RequestParam("excelFile") MultipartFile excelFile,
            @RequestParam("stickerTemplate") MultipartFile stickerTemplate) {

        try {
            // Validate files
            if (excelFile.isEmpty() || stickerTemplate.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }

            // Validate file types
            if (!isValidExcelFile(excelFile)) {
                return ResponseEntity.badRequest().build();
            }

            if (!isValidImageFile(stickerTemplate)) {
                return ResponseEntity.badRequest().build();
            }

            // Generate stickers PDF
            byte[] pdfBytes = stickerGenerationService.generateStickersPdf(excelFile, stickerTemplate);

            // Generate filename with timestamp
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = "prasadam_stickers_" + timestamp + ".pdf";

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDispositionFormData("attachment", filename);
            headers.setContentLength(pdfBytes.length);

            return new ResponseEntity<>(pdfBytes, headers, HttpStatus.OK);

        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    private boolean isValidExcelFile(MultipartFile file) {
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        return (contentType != null && (contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") ||
                contentType.equals("application/vnd.ms-excel"))) ||
                (filename != null && (filename.endsWith(".xlsx") || filename.endsWith(".xls")));
    }

    private boolean isValidImageFile(MultipartFile file) {
        String contentType = file.getContentType();
        String filename = file.getOriginalFilename();
        return (contentType != null && contentType.startsWith("image/")) ||
                (filename != null && (filename.endsWith(".png") || filename.endsWith(".jpg") || filename.endsWith(".jpeg")));
    }
}
