package alimentoanimal.documentos;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipOutputStream;

/**
 * Libro de Excel (.xlsx) mínimo para DOC-14-02: una hoja por tabla, texto en línea, números con formato de 2 decimales
 * y fórmulas. Escribe SpreadsheetML directamente dentro de un ZIP, como {@link Docx}.
 */
public final class Xlsx {

    /** Una celda: texto, número o fórmula (sin el «=»). */
    public record Celda(String texto, Double numero, String formula) {
        public static Celda texto(String t) {
            return new Celda(t, null, null);
        }

        public static Celda numero(double n) {
            return new Celda(null, n, null);
        }

        public static Celda formula(String f) {
            return new Celda(null, null, f);
        }
    }

    private final List<String> nombres = new ArrayList<>();
    private final List<List<Celda[]>> hojas = new ArrayList<>();

    public Xlsx hoja(String nombre, List<Celda[]> filas) {
        nombres.add(nombre);
        hojas.add(filas);
        return this;
    }

    private static String xml(String t) {
        return t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String columna(int i) {
        return String.valueOf((char) ('A' + i));
    }

    private static String hojaXml(List<Celda[]> filas) {
        StringBuilder b = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
                + "<cols><col min=\"1\" max=\"1\" width=\"34\" customWidth=\"1\"/><col min=\"2\" max=\"5\" width=\"18\" customWidth=\"1\"/></cols>"
                + "<sheetData>");
        for (int f = 0; f < filas.size(); f++) {
            b.append("<row r=\"").append(f + 1).append("\">");
            Celda[] celdas = filas.get(f);
            for (int c = 0; c < celdas.length; c++) {
                Celda x = celdas[c];
                if (x == null) continue;
                String ref = columna(c) + (f + 1);
                if (x.texto() != null) {
                    b.append("<c r=\"").append(ref).append("\" t=\"inlineStr\"").append(f == 0 ? " s=\"2\"" : "")
                            .append("><is><t>").append(xml(x.texto())).append("</t></is></c>");
                } else if (x.formula() != null) {
                    b.append("<c r=\"").append(ref).append("\" s=\"1\"><f>").append(xml(x.formula())).append("</f></c>");
                } else {
                    b.append("<c r=\"").append(ref).append("\" s=\"1\"><v>").append(x.numero()).append("</v></c>");
                }
            }
            b.append("</row>");
        }
        return b.append("</sheetData></worksheet>").toString();
    }

    public byte[] bytes() {
        String main = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
        String rel = "http://schemas.openxmlformats.org/officeDocument/2006/relationships";
        StringBuilder tipos = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + "<Override PartName=\"/xl/workbook.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml\"/>"
                + "<Override PartName=\"/xl/styles.xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml\"/>");
        StringBuilder libro = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><workbook xmlns=\""
                + main + "\" xmlns:r=\"" + rel + "\"><sheets>");
        StringBuilder libroRels = new StringBuilder("<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">");
        for (int i = 0; i < nombres.size(); i++) {
            int n = i + 1;
            tipos.append("<Override PartName=\"/xl/worksheets/sheet").append(n)
                    .append(".xml\" ContentType=\"application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml\"/>");
            libro.append("<sheet name=\"").append(xml(nombres.get(i))).append("\" sheetId=\"").append(n)
                    .append("\" r:id=\"rId").append(n).append("\"/>");
            libroRels.append("<Relationship Id=\"rId").append(n).append("\" Type=\"").append(rel)
                    .append("/worksheet\" Target=\"worksheets/sheet").append(n).append(".xml\"/>");
        }
        tipos.append("</Types>");
        libro.append("</sheets><calcPr fullCalcOnLoad=\"1\"/></workbook>");
        libroRels.append("<Relationship Id=\"rIdE\" Type=\"").append(rel).append("/styles\" Target=\"styles.xml\"/></Relationships>");
        String estilos = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><styleSheet xmlns=\"" + main + "\">"
                + "<fonts count=\"2\"><font><sz val=\"11\"/><name val=\"Calibri\"/></font><font><b/><sz val=\"11\"/><name val=\"Calibri\"/></font></fonts>"
                + "<fills count=\"2\"><fill><patternFill patternType=\"none\"/></fill><fill><patternFill patternType=\"gray125\"/></fill></fills>"
                + "<borders count=\"1\"><border/></borders><cellStyleXfs count=\"1\"><xf/></cellStyleXfs>"
                + "<cellXfs count=\"3\"><xf/><xf numFmtId=\"4\" applyNumberFormat=\"1\"/><xf fontId=\"1\" applyFont=\"1\"/></cellXfs>"
                + "</styleSheet>";
        String rels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"" + rel + "/officeDocument\" Target=\"xl/workbook.xml\"/></Relationships>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            Docx.entrada(zip, "[Content_Types].xml", tipos.toString().getBytes(StandardCharsets.UTF_8));
            Docx.entrada(zip, "_rels/.rels", rels.getBytes(StandardCharsets.UTF_8));
            Docx.entrada(zip, "xl/workbook.xml", libro.toString().getBytes(StandardCharsets.UTF_8));
            Docx.entrada(zip, "xl/_rels/workbook.xml.rels", libroRels.toString().getBytes(StandardCharsets.UTF_8));
            Docx.entrada(zip, "xl/styles.xml", estilos.getBytes(StandardCharsets.UTF_8));
            for (int i = 0; i < hojas.size(); i++) {
                Docx.entrada(zip, "xl/worksheets/sheet" + (i + 1) + ".xml", hojaXml(hojas.get(i)).getBytes(StandardCharsets.UTF_8));
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }
}
