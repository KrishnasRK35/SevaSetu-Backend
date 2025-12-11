package com.givegita.quizreport.service;

import com.givegita.quizreport.dto.AddressData;
import com.itextpdf.io.image.ImageDataFactory;
import com.itextpdf.kernel.geom.PageSize;
import com.itextpdf.kernel.pdf.PdfDocument;
import com.itextpdf.kernel.pdf.PdfWriter;
import com.itextpdf.layout.Document;
import com.itextpdf.layout.element.Image;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.Font;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class StickerGenerationService {

    // Layout constants
    private static final int FONT_SIZE = 40;
    private static final int PADDING_LEFT = 150;
    private static final int PADDING_TOP = 170;
    private static final int LINE_SPACING = 8;
    private static final int TEXT_WRAP_WIDTH = 800;
    private static final int H_GAP = 40;
    private static final int V_GAP = 30;

    public byte[] generateStickersPdf(MultipartFile excelFile, MultipartFile stickerTemplate) throws Exception {
        // Parse Excel file to get address data
        List<AddressData> addressList = parseExcelFile(excelFile);

        // Load sticker template
        BufferedImage templateImage = ImageIO.read(stickerTemplate.getInputStream());

        // Generate sticker pages as images
        List<BufferedImage> pages = generateStickerPages(addressList, templateImage);

        // Convert images to PDF
        return convertImagesToPdf(pages);
    }

    private List<AddressData> parseExcelFile(MultipartFile excelFile) throws Exception {
        List<AddressData> addressList = new ArrayList<>();

        try (InputStream is = excelFile.getInputStream();
             Workbook workbook = new XSSFWorkbook(is)) {

            Sheet sheet = workbook.getSheetAt(0);

            // Start from row 1 (index 1) to skip header row
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                String name = getCellValue(row.getCell(0));
                String address = getCellValue(row.getCell(1));
                String phone = getCellValue(row.getCell(2));

                if (!name.trim().isEmpty() || !address.trim().isEmpty() || !phone.trim().isEmpty()) {
                    addressList.add(new AddressData(name, address, phone));
                }
            }
        }

        return addressList;
    }

    private String getCellValue(Cell cell) {
        if (cell == null) return "";
        DataFormatter formatter = new DataFormatter();
        return formatter.formatCellValue(cell).trim();
    }

    private List<BufferedImage> generateStickerPages(List<AddressData> addressList, BufferedImage stickerTemplate) {
        List<BufferedImage> pages = new ArrayList<>();

        int stickerWidth = stickerTemplate.getWidth();
        int stickerHeight = stickerTemplate.getHeight();

        // A4 page dimensions (300 DPI)
        int pageWidth = 2480;
        int pageHeight = 3508;
        int stickersPerRow = 2;
        int rowsPerPage = 5;
        int stickersPerPage = stickersPerRow * rowsPerPage;

        // Auto-scale stickers if too wide for A4
        int totalWidthNeeded = (stickersPerRow * stickerWidth) + ((stickersPerRow - 1) * H_GAP);
        double scaleFactor = 1.0;
        if (totalWidthNeeded > pageWidth) {
            scaleFactor = (double) (pageWidth - H_GAP) / (stickerWidth * 2.0);
            stickerWidth = (int) (stickerWidth * scaleFactor);
            stickerHeight = (int) (stickerHeight * scaleFactor);
        }

        // Compute margins to center layout
        int totalStickerWidth = (stickersPerRow * stickerWidth) + ((stickersPerRow - 1) * H_GAP);
        int marginLeft = (pageWidth - totalStickerWidth) / 2;

        int totalStickerHeight = (rowsPerPage * stickerHeight) + ((rowsPerPage - 1) * V_GAP);
        int marginTop = (pageHeight - totalStickerHeight) / 2;

        for (int i = 0; i < addressList.size(); i += stickersPerPage) {
            BufferedImage page = new BufferedImage(pageWidth, pageHeight, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = page.createGraphics();

            // White background
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, pageWidth, pageHeight);

            // Font settings
            g.setColor(Color.BLACK);
            Font font = new Font("Arial", Font.BOLD, FONT_SIZE);
            g.setFont(font);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            for (int j = 0; j < stickersPerPage; j++) {
                int index = i + j;
                if (index >= addressList.size()) break;

                int row = j / stickersPerRow;
                int col = j % stickersPerRow;

                int x = marginLeft + col * (stickerWidth + H_GAP);
                int y = marginTop + row * (stickerHeight + V_GAP);

                // Draw scaled sticker template
                g.drawImage(stickerTemplate, x, y, stickerWidth, stickerHeight, null);

                // Draw address text
                AddressData addressData = addressList.get(index);
                String combinedText = addressData.getCombinedText();
                String[] lines = combinedText.split("\\r?\\n");

                FontMetrics fm = g.getFontMetrics();
                int lineHeight = fm.getHeight();
                int curY = y + PADDING_TOP;

                for (int k = 0; k < lines.length; k++) {
                    String line = lines[k].trim();
                    if (line.isEmpty()) continue;

                    // Wrap the address line (usually 2nd)
                    if (k == 1) {
                        curY = drawWrappedLine(g, line, x + PADDING_LEFT, curY, TEXT_WRAP_WIDTH, lineHeight);
                    } else {
                        g.drawString(line, x + PADDING_LEFT, curY);
                        curY += lineHeight + LINE_SPACING;
                    }
                }
            }

            g.dispose();
            pages.add(page);
        }

        return pages;
    }

    private int drawWrappedLine(Graphics2D g, String text, int x, int y, int maxWidth, int lineHeight) {
        FontMetrics fm = g.getFontMetrics();
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        int curY = y;

        for (String word : words) {
            String testLine = line + word + " ";
            int testWidth = fm.stringWidth(testLine);
            if (testWidth > maxWidth) {
                g.drawString(line.toString(), x, curY);
                line = new StringBuilder(word + " ");
                curY += lineHeight;
            } else {
                line.append(word).append(" ");
            }
        }

        if (line.length() > 0) {
            g.drawString(line.toString(), x, curY);
            curY += lineHeight;
        }

        return curY + 8;
    }

    private byte[] convertImagesToPdf(List<BufferedImage> pages) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfWriter writer = new PdfWriter(baos);
        PdfDocument pdfDoc = new PdfDocument(writer);
        Document document = new Document(pdfDoc, PageSize.A4);
        document.setMargins(0, 0, 0, 0);

        for (int i = 0; i < pages.size(); i++) {
            BufferedImage page = pages.get(i);
            
            ByteArrayOutputStream imageStream = new ByteArrayOutputStream();
            ImageIO.write(page, "png", imageStream);
            byte[] imageBytes = imageStream.toByteArray();

            Image pdfImage = new Image(ImageDataFactory.create(imageBytes));
            pdfImage.setWidth(PageSize.A4.getWidth());
            pdfImage.setHeight(PageSize.A4.getHeight());

            // Add new page before adding image (except for first page)
            if (i > 0) {
                document.add(new com.itextpdf.layout.element.AreaBreak(com.itextpdf.layout.properties.AreaBreakType.NEXT_PAGE));
            }
            
            document.add(pdfImage);
        }

        document.close();
        return baos.toByteArray();
    }
}
