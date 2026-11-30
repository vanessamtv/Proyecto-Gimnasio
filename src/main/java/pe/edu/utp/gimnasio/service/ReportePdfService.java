package pe.edu.utp.gimnasio.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;
import pe.edu.utp.gimnasio.dto.Reporte;
import pe.edu.utp.gimnasio.model.Membresia;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** RF-12.8: genera el informe en PDF con OpenPDF. */
@Service
public class ReportePdfService {

    private static final Color ROJO = new Color(199, 44, 57);
    private static final Color GRIS = new Color(244, 245, 248);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final Font titulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18, Color.BLACK);
    private final Font subtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12, ROJO);
    private final Font normal = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.DARK_GRAY);
    private final Font negrita = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.BLACK);
    private final Font cabecera = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.WHITE);

    public byte[] generar(Reporte r) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document doc = new Document(PageSize.A4, 40, 40, 40, 40);
        try {
            PdfWriter.getInstance(doc, out);
            doc.open();

            doc.add(new Paragraph("IMPERIUM CROSS - Reporte de gestion", titulo));
            doc.add(new Paragraph("Periodo: " + r.getDesde().format(FECHA) + " al " + r.getHasta().format(FECHA)
                    + "    Generado: " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), normal));

            seccion(doc, "Resumen");
            PdfPTable resumen = tabla(new float[]{3, 2}, "Indicador", "Valor");
            fila(resumen, "Clientes activos", String.valueOf(r.getClientesActivos()));
            fila(resumen, "Clientes nuevos en el periodo", String.valueOf(r.getClientesNuevos()));
            fila(resumen, "Asistencias registradas", String.valueOf(r.getAsistencias()));
            fila(resumen, "Promedio de asistencias por dia", r.getPromedioAsistenciaDiaria().toPlainString());
            fila(resumen, "Ingresos por membresias", soles(r.getIngresosMembresias()));
            fila(resumen, "Ingresos por tienda", soles(r.getIngresosTienda()));
            fila(resumen, "Ingresos totales", soles(r.getIngresosTotales()));
            doc.add(resumen);

            seccion(doc, "Ingresos por metodo de pago");
            PdfPTable metodos = tabla(new float[]{3, 2}, "Metodo", "Monto");
            r.getIngresosPorMetodo().forEach(f -> fila(metodos, f.getEtiqueta(), soles(f.getMonto())));
            vacio(metodos, r.getIngresosPorMetodo(), 2);
            doc.add(metodos);

            seccion(doc, "Productos vendidos");
            PdfPTable productos = tabla(new float[]{4, 1, 2}, "Producto", "Unidades", "Monto");
            r.getProductosVendidos().forEach(f -> fila(productos, f.getEtiqueta(), String.valueOf(f.getCantidad()), soles(f.getMonto())));
            vacio(productos, r.getProductosVendidos(), 3);
            doc.add(productos);

            seccion(doc, "Reservas y participacion en clases");
            PdfPTable clases = tabla(new float[]{2, 3, 2, 1, 1, 1}, "Fecha", "Clase", "Entrenador", "Reservas", "Asistieron", "Ocupacion");
            r.getParticipacion().forEach(p -> fila(clases,
                    p.getClase().getFecha().format(FECHA) + " " + p.getClase().getHoraInicio(),
                    p.getClase().getNombre(),
                    p.getClase().getEntrenador().getNombreCompleto(),
                    String.valueOf(p.getReservas()),
                    String.valueOf(p.getAsistieron()),
                    p.getOcupacion() + " %"));
            vacio(clases, r.getParticipacion(), 6);
            doc.add(clases);

            seccion(doc, "Membresias proximas a vencer (" + MembresiaService.DIAS_AVISO + " dias)");
            doc.add(tablaMembresias(r.getProximasAVencer()));

            seccion(doc, "Membresias vencidas en el periodo");
            doc.add(tablaMembresias(r.getVencidas()));

            doc.close();
        } catch (DocumentException e) {
            throw new IllegalStateException("No se pudo generar el PDF", e);
        }
        return out.toByteArray();
    }

    private PdfPTable tablaMembresias(List<Membresia> lista) {
        PdfPTable t = tabla(new float[]{3, 2, 2, 2}, "Cliente", "DNI", "Plan", "Vence");
        lista.forEach(m -> fila(t, m.getCliente().getNombreCompleto(), m.getCliente().getDni(),
                m.getPlan().getNombre(), m.getFechaVencimiento().format(FECHA)));
        vacio(t, lista, 4);
        return t;
    }

    private void seccion(Document doc, String texto) throws DocumentException {
        Paragraph p = new Paragraph(texto, subtitulo);
        p.setSpacingBefore(14f);
        p.setSpacingAfter(6f);
        doc.add(p);
    }

    private PdfPTable tabla(float[] anchos, String... titulos) {
        PdfPTable t = new PdfPTable(anchos.length);
        t.setWidthPercentage(100);
        try {
            t.setWidths(anchos);
        } catch (DocumentException e) {
            throw new IllegalStateException(e);
        }
        for (String titulo : titulos) {
            PdfPCell c = new PdfPCell(new Phrase(titulo, cabecera));
            c.setBackgroundColor(ROJO);
            c.setPadding(5f);
            t.addCell(c);
        }
        t.setHeaderRows(1);
        return t;
    }

    private void fila(PdfPTable t, String... valores) {
        for (int i = 0; i < valores.length; i++) {
            PdfPCell c = new PdfPCell(new Phrase(valores[i] == null ? "-" : valores[i], i == 0 ? negrita : normal));
            c.setPadding(4f);
            c.setBorderColor(GRIS);
            t.addCell(c);
        }
    }

    private void vacio(PdfPTable t, List<?> lista, int columnas) {
        if (lista.isEmpty()) {
            PdfPCell c = new PdfPCell(new Phrase("Sin datos en el periodo.", normal));
            c.setColspan(columnas);
            c.setPadding(6f);
            c.setHorizontalAlignment(Element.ALIGN_CENTER);
            t.addCell(c);
        }
    }

    private static String soles(BigDecimal monto) {
        return "S/ " + (monto == null ? "0.00" : monto.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString());
    }
}
