package com.recoia.catalog.services;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDDocumentInformation;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/**
 * Everything we read from a PDF book, with Apache PDFBox:
 * - the title and author written in the PDF (if any)
 * - the number of pages
 * - the text of the first pages (used as summary -> the AI reads it for the recommendations)
 * - the FIRST PAGE drawn as a PNG image = the cover shown in the app
 */
@Service
public class PdfService {

    private static final int SUMMARY_PAGES = 5;
    private static final float COVER_DPI = 110;

    public record PdfInfo(String title, String author, int pages, String text) {}

    /**
     * @param pdf       the PDF file on disk
     * @param coverPng  where to write the cover image
     * @throws IOException damaged PDF, or protected by a password
     */
    public PdfInfo readAndRenderCover(Path pdf, Path coverPng) throws IOException {
        try (PDDocument document = Loader.loadPDF(pdf.toFile())) {
            // 1. metadata
            PDDocumentInformation info = document.getDocumentInformation();
            int pages = document.getNumberOfPages();

            // 2. text of the first pages
            PDFTextStripper stripper = new PDFTextStripper();
            stripper.setStartPage(1);
            stripper.setEndPage(Math.min(SUMMARY_PAGES, pages));
            String text = stripper.getText(document);

            // 3. first page -> PNG image (the cover)
            if (pages > 0) {
                BufferedImage image = new PDFRenderer(document).renderImageWithDPI(0, COVER_DPI, ImageType.RGB);
                ImageIO.write(image, "png", coverPng.toFile());
            }
            return new PdfInfo(clean(info.getTitle()), clean(info.getAuthor()), pages, text);
        }
    }

    private static String clean(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}