package alimentoanimal.documentos;

import alimentoanimal.app.Configuracion;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Documento Word (.docx) mínimo para DOC-14-01 y DOC-17-01: títulos, párrafos, tablas con encabezado sombreado,
 * saltos de página y el logotipo configurado en {@code documentos.logo}. Como {@link Pdf}, escribe el formato
 * directamente (WordprocessingML dentro de un ZIP) para no añadir bibliotecas.
 */
public final class Docx {

    private final StringBuilder cuerpo = new StringBuilder();
    private byte[] logo;
    private String logoExtension;

    public Docx() {
        String ruta = Configuracion.opcional("documentos.logo");
        if (ruta != null) {
            try {
                logo = Files.readAllBytes(Path.of(ruta));
                logoExtension = ruta.toLowerCase().endsWith(".png") ? "png" : "jpeg";
            } catch (IOException e) {
                System.err.println("No se pudo leer documentos.logo: " + e);
            }
        }
    }

    private static String xml(String t) {
        return t == null ? "" : t.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }

    private static String run(String texto, boolean negrita, int medioPuntos) {
        return "<w:r><w:rPr><w:rFonts w:ascii=\"Arial\" w:hAnsi=\"Arial\"/>" + (negrita ? "<w:b/>" : "")
                + "<w:sz w:val=\"" + medioPuntos + "\"/></w:rPr><w:t xml:space=\"preserve\">" + xml(texto) + "</w:t></w:r>";
    }

    /** Logotipo (si está configurado), centrado. */
    public Docx logotipo() {
        if (logo != null) {
            long alto = 914400L, ancho = 914400L;   // 2,54 cm
            cuerpo.append("<w:p><w:pPr><w:jc w:val=\"center\"/></w:pPr><w:r><w:drawing><wp:inline><wp:extent cx=\"")
                    .append(ancho).append("\" cy=\"").append(alto).append("\"/><wp:docPr id=\"1\" name=\"Logotipo\"/>")
                    .append("<a:graphic><a:graphicData uri=\"http://schemas.openxmlformats.org/drawingml/2006/picture\">")
                    .append("<pic:pic><pic:nvPicPr><pic:cNvPr id=\"1\" name=\"logo\"/><pic:cNvPicPr/></pic:nvPicPr>")
                    .append("<pic:blipFill><a:blip r:embed=\"rIdLogo\"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill>")
                    .append("<pic:spPr><a:xfrm><a:off x=\"0\" y=\"0\"/><a:ext cx=\"").append(ancho).append("\" cy=\"").append(alto)
                    .append("\"/></a:xfrm><a:prstGeom prst=\"rect\"><a:avLst/></a:prstGeom></pic:spPr></pic:pic>")
                    .append("</a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>");
        }
        return this;
    }

    /** Párrafo centrado (portada). */
    public Docx centrado(String texto, boolean negrita, int puntos) {
        cuerpo.append("<w:p><w:pPr><w:spacing w:after=\"160\"/><w:jc w:val=\"center\"/></w:pPr>")
                .append(run(texto, negrita, puntos * 2)).append("</w:p>");
        return this;
    }

    /** Título de sección. */
    public Docx titulo(String texto) {
        cuerpo.append("<w:p><w:pPr><w:keepNext/><w:spacing w:before=\"240\" w:after=\"120\"/></w:pPr>")
                .append(run(texto, true, 26)).append("</w:p>");
        return this;
    }

    /** Párrafos de texto; cada salto de línea abre un párrafo nuevo. */
    public Docx parrafo(String texto) {
        for (String linea : (texto == null ? "" : texto).split("\n")) {
            cuerpo.append("<w:p><w:pPr><w:spacing w:after=\"120\"/><w:jc w:val=\"both\"/></w:pPr>")
                    .append(run(linea, false, 22)).append("</w:p>");
        }
        return this;
    }

    /** «Etiqueta: valor». */
    public Docx campo(String etiqueta, String valor) {
        cuerpo.append("<w:p><w:pPr><w:spacing w:after=\"60\"/></w:pPr>").append(run(etiqueta + ": ", true, 22))
                .append(run(valor, false, 22)).append("</w:p>");
        return this;
    }

    /** Tabla con encabezado sombreado; las columnas marcadas en {@code derecha} se alinean a la derecha. */
    public Docx tabla(String[] columnas, int[] anchosDxa, boolean[] derecha, List<String[]> filas) {
        int total = 0;
        for (int a : anchosDxa) total += a;
        cuerpo.append("<w:tbl><w:tblPr><w:tblW w:w=\"").append(total).append("\" w:type=\"dxa\"/><w:tblBorders>");
        for (String b : new String[] {"top", "left", "bottom", "right", "insideH", "insideV"}) {
            cuerpo.append("<w:").append(b).append(" w:val=\"single\" w:sz=\"4\" w:color=\"808080\"/>");
        }
        cuerpo.append("</w:tblBorders></w:tblPr><w:tblGrid>");
        for (int a : anchosDxa) cuerpo.append("<w:gridCol w:w=\"").append(a).append("\"/>");
        cuerpo.append("</w:tblGrid>");
        fila(columnas, anchosDxa, derecha, true);
        for (String[] f : filas) fila(f, anchosDxa, derecha, false);
        cuerpo.append("</w:tbl><w:p/>");
        return this;
    }

    private void fila(String[] celdas, int[] anchos, boolean[] derecha, boolean encabezado) {
        cuerpo.append("<w:tr>").append(encabezado ? "<w:trPr><w:tblHeader/></w:trPr>" : "");
        for (int i = 0; i < celdas.length; i++) {
            cuerpo.append("<w:tc><w:tcPr><w:tcW w:w=\"").append(anchos[i]).append("\" w:type=\"dxa\"/>")
                    .append(encabezado ? "<w:shd w:val=\"clear\" w:color=\"auto\" w:fill=\"D9E2D9\"/>" : "")
                    .append("</w:tcPr><w:p><w:pPr><w:spacing w:after=\"0\"/>")
                    .append(derecha[i] && !encabezado ? "<w:jc w:val=\"right\"/>" : "").append("</w:pPr>")
                    .append(run(celdas[i], encabezado, 18)).append("</w:p></w:tc>");
        }
        cuerpo.append("</w:tr>");
    }

    public Docx saltoDePagina() {
        cuerpo.append("<w:p><w:r><w:br w:type=\"page\"/></w:r></w:p>");
        return this;
    }

    /** Línea de firma. */
    public Docx firma(String rotulo) {
        cuerpo.append("<w:p><w:pPr><w:spacing w:before=\"600\"/></w:pPr>").append(run("________________________________", false, 22))
                .append("</w:p><w:p>").append(run(rotulo, false, 20)).append("</w:p>");
        return this;
    }

    public byte[] bytes() {
        String ns = "xmlns:w=\"http://schemas.openxmlformats.org/wordprocessingml/2006/main\" "
                + "xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships\" "
                + "xmlns:wp=\"http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing\" "
                + "xmlns:a=\"http://schemas.openxmlformats.org/drawingml/2006/main\" "
                + "xmlns:pic=\"http://schemas.openxmlformats.org/drawingml/2006/picture\"";
        String documento = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?><w:document " + ns + "><w:body>" + cuerpo
                + "<w:sectPr><w:pgSz w:w=\"11906\" w:h=\"16838\"/><w:pgMar w:top=\"1134\" w:right=\"1134\" w:bottom=\"1134\" "
                + "w:left=\"1134\" w:header=\"708\" w:footer=\"708\" w:gutter=\"0\"/></w:sectPr></w:body></w:document>";
        String tipos = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\">"
                + "<Default Extension=\"rels\" ContentType=\"application/vnd.openxmlformats-package.relationships+xml\"/>"
                + "<Default Extension=\"xml\" ContentType=\"application/xml\"/>"
                + (logo != null ? "<Default Extension=\"" + logoExtension + "\" ContentType=\"image/" + logoExtension + "\"/>" : "")
                + "<Override PartName=\"/word/document.xml\" "
                + "ContentType=\"application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml\"/></Types>";
        String rels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + "<Relationship Id=\"rId1\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument\" "
                + "Target=\"word/document.xml\"/></Relationships>";
        String docRels = "<?xml version=\"1.0\" encoding=\"UTF-8\" standalone=\"yes\"?>"
                + "<Relationships xmlns=\"http://schemas.openxmlformats.org/package/2006/relationships\">"
                + (logo != null ? "<Relationship Id=\"rIdLogo\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" "
                + "Target=\"media/logo." + logoExtension + "\"/>" : "") + "</Relationships>";
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            entrada(zip, "[Content_Types].xml", tipos.getBytes(StandardCharsets.UTF_8));
            entrada(zip, "_rels/.rels", rels.getBytes(StandardCharsets.UTF_8));
            entrada(zip, "word/document.xml", documento.getBytes(StandardCharsets.UTF_8));
            entrada(zip, "word/_rels/document.xml.rels", docRels.getBytes(StandardCharsets.UTF_8));
            if (logo != null) entrada(zip, "word/media/logo." + logoExtension, logo);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return out.toByteArray();
    }

    static void entrada(ZipOutputStream zip, String nombre, byte[] datos) throws IOException {
        zip.putNextEntry(new ZipEntry(nombre));
        zip.write(datos);
        zip.closeEntry();
    }
}
