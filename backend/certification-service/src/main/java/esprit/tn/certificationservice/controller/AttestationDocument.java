package esprit.tn.certificationservice.controller;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfContentByte;
import com.lowagie.text.pdf.PdfWriter;
import esprit.tn.certificationservice.entities.Attestation;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

final class AttestationDocument {

    private static final Color BLEU = new Color(20, 45, 90);
    private static final Color OR = new Color(184, 145, 60);
    private static final Color GRIS = new Color(90, 90, 90);
    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.FRENCH);

    // Page blanche : QR code et référence uniquement
    static byte[] qr(String reference, String verifyUrl) throws Exception {
        var out = new ByteArrayOutputStream();
        var doc = new Document(PageSize.A4);
        PdfWriter.getInstance(doc, out);
        doc.open();

        Image image = imageQr(verifyUrl);
        image.scaleAbsolute(220, 220);
        image.setAlignment(Element.ALIGN_CENTER);
        doc.add(image);
        centre(doc, "Référence : " + reference, 12, Font.NORMAL, GRIS, 10);

        doc.close();
        return out.toByteArray();
    }

    // Attestation complète, obtenue par le lien du QR code
    static byte[] pdf(Attestation a, String verifyUrl) throws Exception {
        var out = new ByteArrayOutputStream();
        var doc = new Document(PageSize.A4.rotate(), 60, 60, 65, 40);
        var writer = PdfWriter.getInstance(doc, out);
        doc.open();

        PdfContentByte cb = writer.getDirectContent();
        float w = doc.getPageSize().getWidth();
        float h = doc.getPageSize().getHeight();
        cb.setColorStroke(BLEU);
        cb.setLineWidth(6);
        cb.rectangle(20, 20, w - 40, h - 40);
        cb.stroke();
        cb.setColorStroke(OR);
        cb.setLineWidth(1.5f);
        cb.rectangle(32, 32, w - 64, h - 64);
        cb.stroke();

        String nom = a.getCertification() == null
                ? "Expression orale" : a.getCertification().getName();

        centre(doc, "E-LEARNING EDETECH", 14, Font.BOLD, OR, 0);
        centre(doc, "ATTESTATION DE NIVEAU", 32, Font.BOLD, BLEU, 18);
        centre(doc, nom, 16, Font.NORMAL, GRIS, 8);
        centre(doc, "Nous attestons que le titulaire de ce document a obtenu le niveau",
                13, Font.NORMAL, GRIS, 30);
        centre(doc, String.valueOf(a.getCecrLevel()), 54, Font.BOLD, BLEU, 14);
        centre(doc, "Score global : " + a.getGlobalScore() + " / 100", 15, Font.BOLD, BLEU, 8);

        if (!a.getDetails().isEmpty()) {
            var criteres = a.getDetails().stream()
                    .map(d -> d.getCriterion() + " : " + d.getScore())
                    .toList();
            centre(doc, String.join("   |   ", criteres), 11, Font.NORMAL, GRIS, 8);
        }

        texte(cb, "Délivrée le " + a.getIssuedAt().format(DATE), 12, 60, 95);
        texte(cb, "Référence : " + a.getReference(), 9, 60, 70);

        Image qr = imageQr(verifyUrl);
        qr.scaleAbsolute(105, 105);
        qr.setAbsolutePosition(w - 165, 55);
        doc.add(qr);
        texte(cb, "Scannez pour vérifier", 9, w - 160, 45);

        doc.close();
        return out.toByteArray();
    }

    private static Image imageQr(String url) throws Exception {
        var png = new ByteArrayOutputStream();
        MatrixToImageWriter.writeToStream(
                new QRCodeWriter().encode(url, BarcodeFormat.QR_CODE, 300, 300), "PNG", png);
        return Image.getInstance(png.toByteArray());
    }

    private static void centre(Document doc, String s, float taille, int style,
                               Color couleur, float avant) throws DocumentException {
        var p = new Paragraph(s, new Font(Font.HELVETICA, taille, style, couleur));
        p.setAlignment(Element.ALIGN_CENTER);
        p.setSpacingBefore(avant);
        doc.add(p);
    }

    private static void texte(PdfContentByte cb, String s, float taille, float x, float y) {
        ColumnText.showTextAligned(cb, Element.ALIGN_LEFT,
                new Phrase(s, new Font(Font.HELVETICA, taille, Font.NORMAL, GRIS)), x, y, 0);
    }
}