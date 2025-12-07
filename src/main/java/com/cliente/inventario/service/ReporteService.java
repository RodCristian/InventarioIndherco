package com.cliente.inventario.service;

import com.cliente.inventario.config.Database;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.DocumentException;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.PageSize;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;


public class ReporteService {

    private static final Logger log = LoggerFactory.getLogger(ReporteService.class);

    /**
     * Genera un PDF con:
     *  - Resumen mensual por producto
     *  - Historial detallado de movimientos del mes (con fecha/hora)
     */
    public Path generarReporteMensual(LocalDate anyFechaDelMes) {
        // Rango del mes
        LocalDate inicioMes = anyFechaDelMes.withDayOfMonth(1);
        LocalDate finExclusivo = inicioMes.plusMonths(1); // [inicioMes, finExclusivo)

        // Carpeta y archivo de salida
        DateTimeFormatter mesFmtNombre = DateTimeFormatter.ofPattern("MMMM");
        String mes = mesFmtNombre.format(inicioMes);
        mes = mes.substring(0,1).toUpperCase() + mes.substring(1); // Capitaliza primera letra
        String nombreArchivo = String.format("Inventario_%s_%d.pdf", mes, inicioMes.getYear());
        Path dir = Paths.get("reportes");

        try {
            Files.createDirectories(dir);
            Path out = dir.resolve(nombreArchivo);

            try (OutputStream os = Files.newOutputStream(out)) {
                Document doc = new Document(PageSize.A4.rotate(), 36, 36, 54, 36);
                PdfWriter.getInstance(doc, os);
                doc.open();

                // Fuentes
                Font tituloFont  = new Font(Font.FontFamily.HELVETICA, 18, Font.BOLD);
                Font subFont     = new Font(Font.FontFamily.HELVETICA, 12, Font.NORMAL);
                Font headerFont  = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD);
                Font cellFont    = new Font(Font.FontFamily.HELVETICA, 10, Font.NORMAL);
                Font tinyItalic  = new Font(Font.FontFamily.HELVETICA, 9, Font.ITALIC);

                // Título
                Paragraph titulo = new Paragraph("Inventario mensual", tituloFont);
                titulo.setAlignment(Element.ALIGN_CENTER);
                doc.add(titulo);

                DateTimeFormatter mesFmt = DateTimeFormatter.ofPattern("MMMM yyyy");
                Paragraph sub = new Paragraph(
                        "Mes: " + mesFmt.format(inicioMes) +
                        "   (desde " + inicioMes + " hasta " + finExclusivo.minusDays(1) + ")",
                        subFont
                );
                sub.setAlignment(Element.ALIGN_CENTER);
                sub.setSpacingAfter(10f);
                doc.add(sub);

                Paragraph generado = new Paragraph(
                        "Generado: " + java.time.LocalDateTime.now(),
                        tinyItalic
                );
                generado.setSpacingAfter(15f);
                doc.add(generado);

                // =======================
                // 1) RESUMEN POR PRODUCTO
                // =======================
                doc.add(new Paragraph("Resumen por producto", headerFont));
                doc.add(Chunk.NEWLINE);

                PdfPTable tablaResumen = new PdfPTable(new float[]{4f, 1.5f, 1.5f, 1.5f, 1.5f, 1.5f, 1.8f});
                tablaResumen.setWidthPercentage(100);

                addHeaderCell(tablaResumen, "Producto",      headerFont);
                addHeaderCell(tablaResumen, "Producción",    headerFont);
                addHeaderCell(tablaResumen, "Ingresos",      headerFont);
                addHeaderCell(tablaResumen, "Consumos",      headerFont);
                addHeaderCell(tablaResumen, "Despachos",     headerFont);
                addHeaderCell(tablaResumen, "Stock Inicial",       headerFont);
                addHeaderCell(tablaResumen, "Stock Real", headerFont);

                try (Connection c = Database.getConnection()) {

                    String sqlResumen =
                            "SELECT p.nombre, " +
                            "SUM(CASE WHEN m.tipo='PRODUCCION' THEN m.cantidad ELSE 0 END) AS produccion, " +
                            "SUM(CASE WHEN m.tipo='INGRESO'    THEN m.cantidad ELSE 0 END) AS ingreso, " +
                            "SUM(CASE WHEN m.tipo='CONSUMO'    THEN m.cantidad ELSE 0 END) AS consumo, " +
                            "SUM(CASE WHEN m.tipo='DESPACHO'   THEN m.cantidad ELSE 0 END) AS despacho, " +
                            "SUM(CASE WHEN m.tipo='AJUSTE'     THEN m.cantidad ELSE 0 END) AS ajuste, " +
                            "SUM(CASE " +
                            "      WHEN m.tipo IN ('PRODUCCION','INGRESO','AJUSTE') THEN m.cantidad " +
                            "      WHEN m.tipo IN ('CONSUMO','DESPACHO') THEN -m.cantidad " +
                            "      ELSE 0 END) AS saldo_neto " +
                            "FROM producto p " +
                            "LEFT JOIN movimiento m " +
                            "   ON m.producto_id = p.id " +
                            "  AND m.fecha_hora >= ? AND m.fecha_hora < ? " +
                            "GROUP BY p.id, p.nombre " +
                            "ORDER BY p.nombre";

                    try (PreparedStatement ps = c.prepareStatement(sqlResumen)) {
                        ps.setString(1, inicioMes.toString()   + " 00:00:00");
                        ps.setString(2, finExclusivo.toString() + " 00:00:00");

                        try (ResultSet rs = ps.executeQuery()) {
                            while (rs.next()) {
                                String nombreProd = rs.getString("nombre");
                                int prod  = (int) Math.round(rs.getDouble("produccion"));
                                int ing   = (int) Math.round(rs.getDouble("ingreso"));
                                int cons  = (int) Math.round(rs.getDouble("consumo"));
                                int desp  = (int) Math.round(rs.getDouble("despacho"));
                                int aj    = (int) Math.round(rs.getDouble("ajuste"));
                                int saldo = (int) Math.round(rs.getDouble("saldo_neto"));

                                addBodyCell(tablaResumen, nombreProd,          cellFont);
                                addBodyCell(tablaResumen, String.valueOf(prod),  cellFont);
                                addBodyCell(tablaResumen, String.valueOf(ing),   cellFont);
                                addBodyCell(tablaResumen, String.valueOf(cons),  cellFont);
                                addBodyCell(tablaResumen, String.valueOf(desp),  cellFont);
                                addBodyCell(tablaResumen, String.valueOf(aj),    cellFont);
                                addBodyCell(tablaResumen, String.valueOf(saldo), cellFont);
                            }
                        }
                    }

                    doc.add(tablaResumen);

                    // ===============================
                    // 2) HISTORIAL DE MOVIMIENTOS
                    // ===============================
                    doc.newPage();

                    Paragraph histTitulo = new Paragraph("Historial de movimientos del mes", headerFont);
                    histTitulo.setSpacingAfter(10f);
                    doc.add(histTitulo);

                    PdfPTable tablaHist = new PdfPTable(new float[]{2.2f, 3.0f, 1.6f, 1.2f, 4.0f});
                    tablaHist.setWidthPercentage(100);

                    addHeaderCell(tablaHist, "Fecha/Hora", headerFont);
                    addHeaderCell(tablaHist, "Producto",   headerFont);
                    addHeaderCell(tablaHist, "Tipo",       headerFont);
                    addHeaderCell(tablaHist, "Cantidad",   headerFont);
                    addHeaderCell(tablaHist, "Observación", headerFont);

                    String sqlHist =
                            "SELECT m.fecha_hora, p.nombre AS producto, m.tipo, m.cantidad, m.observacion " +
                            "FROM movimiento m " +
                            "JOIN producto p ON p.id = m.producto_id " +
                            "WHERE m.fecha_hora >= ? AND m.fecha_hora < ? " +
                            "ORDER BY m.fecha_hora, p.nombre";

                    try (PreparedStatement psH = c.prepareStatement(sqlHist)) {
                        psH.setString(1, inicioMes.toString()   + " 00:00:00");
                        psH.setString(2, finExclusivo.toString() + " 00:00:00");

                        try (ResultSet rs = psH.executeQuery()) {
                            while (rs.next()) {
                                String fechaHora = rs.getString("fecha_hora");
                                String prodNom   = rs.getString("producto");
                                String tipo      = rs.getString("tipo");
                                int cant         = (int) Math.round(rs.getDouble("cantidad"));
                                String obs       = rs.getString("observacion");
                                if (obs == null) obs = "";

                                addBodyCell(tablaHist, fechaHora,            cellFont);
                                addBodyCell(tablaHist, prodNom,              cellFont);
                                addBodyCell(tablaHist, tipo,                 cellFont);
                                addBodyCell(tablaHist, String.valueOf(cant), cellFont);
                                addBodyCell(tablaHist, obs,                  cellFont);
                            }
                        }
                    }

                    doc.add(tablaHist);
                }

                doc.close();
                log.info("PDF mensual generado en {}", out.toAbsolutePath());
                return out;
            }

        } catch (Exception e) {
            throw new RuntimeException("Error generando PDF mensual", e);
        }
    }

    // =======================
    // helpers para celdas
    // =======================

    private void addHeaderCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(4f);
        table.addCell(cell);
    }

    private void addBodyCell(PdfPTable table, String text, Font font) {
        PdfPCell cell = new PdfPCell(new Phrase(text, font));
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);
        cell.setPadding(3f);
        table.addCell(cell);
    }
}
