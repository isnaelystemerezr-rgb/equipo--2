package alimentoanimal.documentos;

import alimentoanimal.app.Configuracion;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.zip.Deflater;

/**
 * Generador mínimo de PDF (ISO 32000) para los documentos DOC-NN-nn: páginas tamaño carta, texto con
 * las fuentes estándar Helvetica y Helvetica-Bold (no se incrustan), tablas con bordes y el logotipo
 * configurado en {@code documentos.logo}. Escribe el formato directamente para no añadir bibliotecas.
 *
 * <p>Se usa de arriba hacia abajo: cada método escribe debajo de lo anterior y abre una página nueva
 * cuando no cabe. Al terminar, {@link #bytes()} añade el pie «Página n de m» y devuelve el archivo.
 */
public final class Pdf {

    private static final float ANCHO = 612, ALTO = 792, MARGEN = 56, PIE = 40;
    private static final float UTIL = ANCHO - 2 * MARGEN;
    private static final Charset WIN = Charset.forName("windows-1252");
    private static final String GRIS = "0.85 0.89 0.85";
    private static final String VERDE = "0.12 0.31 0.21";

    private final String titulo;
    private final List<StringBuilder> paginas = new ArrayList<>();
    private StringBuilder pagina;
    private float y;
    private byte[] logo;
    private int logoAncho, logoAlto;

    public Pdf(String titulo) {
        this.titulo = titulo;
        cargarLogo();
        nuevaPagina();
    }

    // ------------------------------------------------------------------ contenido

    /** Encabezado del documento: logotipo (si está configurado), título y subtítulo, y una raya. */
    public Pdf encabezado(String linea1, String linea2) {
        float x = MARGEN;
        if (logo != null) {
            float alto = 44, ancho = alto * logoAncho / logoAlto;
            pagina.append(String.format(Locale.ROOT, "q %.2f 0 0 %.2f %.2f %.2f cm /Im1 Do Q%n", ancho, alto, x, y - alto));
            x += ancho + 12;
        }
        texto(x, y - 16, linea1, true, 14, VERDE);
        if (linea2 != null) {
            texto(x, y - 34, linea2, false, 11, "0 0 0");
        }
        y -= 52;
        raya();
        y -= 10;
        return this;
    }

    /** Título de un bloque, con espacio antes. */
    public Pdf seccion(String texto) {
        espacio(20);
        y -= 6;
        texto(MARGEN, y - 11, texto, true, 11, VERDE);
        y -= 18;
        return this;
    }

    /** Una línea «etiqueta: valor»; el valor se parte en varias líneas si no cabe. */
    public Pdf campo(String etiqueta, String valor) {
        float col = 170;
        List<String> lineas = partir(valor == null || valor.isEmpty() ? "—" : valor, UTIL - col, false, 10);
        espacio(14 * lineas.size());
        texto(MARGEN, y - 10, etiqueta, true, 10, "0 0 0");
        for (String l : lineas) {
            texto(MARGEN + col, y - 10, l, false, 10, "0 0 0");
            y -= 14;
        }
        return this;
    }

    /** Párrafo de ancho completo. */
    public Pdf parrafo(String texto, boolean negrita, float tam) {
        for (String l : partir(texto, UTIL, negrita, tam)) {
            espacio(tam + 4);
            texto(MARGEN, y - tam, l, negrita, tam, "0 0 0");
            y -= tam + 4;
        }
        return this;
    }

    /**
     * Tabla con encabezado sombreado. {@code anchos} son proporciones del ancho útil; las columnas
     * marcadas en {@code derecha} se alinean a la derecha (números). Si no cabe, sigue en otra página
     * repitiendo el encabezado.
     */
    public Pdf tabla(String[] columnas, float[] anchos, boolean[] derecha, List<String[]> filas) {
        float total = 0;
        for (float a : anchos) total += a;
        float[] w = new float[anchos.length];
        for (int i = 0; i < w.length; i++) w[i] = UTIL * anchos[i] / total;
        fila(columnas, w, derecha, true);
        for (String[] f : filas) {
            if (y - alto(f, w, false) < PIE + 20) {
                nuevaPagina();
                fila(columnas, w, derecha, true);
            }
            fila(f, w, derecha, false);
        }
        y -= 4;
        return this;
    }

    public Pdf espacioVertical(float pt) {
        y -= pt;
        return this;
    }

    // ------------------------------------------------------------------ salida

    /** Arma el archivo: pie de cada página, fuentes, logotipo y tabla de referencias cruzadas. */
    public byte[] bytes() {
        int n = paginas.size();
        List<byte[]> objetos = new ArrayList<>();
        // 1 catálogo, 2 páginas, 3-4 fuentes, 5 info, 6 logotipo (si hay); luego página y contenido de cada una
        int primero = 7;
        StringBuilder kids = new StringBuilder();
        for (int i = 0; i < n; i++) kids.append(primero + 2 * i).append(" 0 R ");
        objetos.add(ascii("<< /Type /Catalog /Pages 2 0 R >>"));
        objetos.add(ascii("<< /Type /Pages /Kids [" + kids + "] /Count " + n + " >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>"));
        objetos.add(ascii("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>"));
        String fecha = DateTimeFormatter.ofPattern("yyyyMMddHHmmss").format(LocalDateTime.now());
        objetos.add(ascii("<< /Title " + textoUnicode(titulo) + " /Producer (Programa Alimento Animal) /CreationDate (D:"
                + fecha + ") >>"));
        objetos.add(logo == null ? ascii("null") : flujo("/Type /XObject /Subtype /Image /Width " + logoAncho
                + " /Height " + logoAlto + " /ColorSpace /DeviceRGB /BitsPerComponent 8 /Filter /DCTDecode", logo));
        String recursos = "/Resources << /Font << /F1 3 0 R /F2 4 0 R >>" + (logo == null ? "" : " /XObject << /Im1 6 0 R >>") + " >>";
        for (int i = 0; i < n; i++) {
            StringBuilder c = paginas.get(i);
            String pie = "Programa Alimento Animal · " + titulo;
            c.append(operadorTexto(MARGEN, PIE - 16, pie, false, 8, "0.35 0.35 0.35"));
            String num = "Página " + (i + 1) + " de " + n;
            c.append(operadorTexto(ANCHO - MARGEN - ancho(num, false, 8), PIE - 16, num, false, 8, "0.35 0.35 0.35"));
            objetos.add(ascii("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 612 792] " + recursos
                    + " /Contents " + (primero + 2 * i + 1) + " 0 R >>"));
            objetos.add(flujo("/Filter /FlateDecode", comprimir(c.toString().getBytes(StandardCharsets.ISO_8859_1))));
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        escribir(out, ascii("%PDF-1.4\n%âãÏÓ\n"));
        long[] posiciones = new long[objetos.size()];
        for (int i = 0; i < objetos.size(); i++) {
            posiciones[i] = out.size();
            escribir(out, ascii((i + 1) + " 0 obj\n"));
            escribir(out, objetos.get(i));
            escribir(out, ascii("\nendobj\n"));
        }
        long xref = out.size();
        StringBuilder x = new StringBuilder("xref\n0 " + (objetos.size() + 1) + "\n0000000000 65535 f \n");
        for (long p : posiciones) x.append(String.format("%010d 00000 n \n", p));
        x.append("trailer\n<< /Size ").append(objetos.size() + 1).append(" /Root 1 0 R /Info 5 0 R >>\nstartxref\n")
                .append(xref).append("\n%%EOF\n");
        escribir(out, ascii(x.toString()));
        return out.toByteArray();
    }

    // ------------------------------------------------------------------ maquetación

    private void nuevaPagina() {
        pagina = new StringBuilder();
        paginas.add(pagina);
        y = ALTO - MARGEN;
    }

    /** Abre página nueva si no quedan {@code alto} puntos. */
    private void espacio(float alto) {
        if (y - alto < PIE + 20) {
            nuevaPagina();
        }
    }

    private void raya() {
        pagina.append(String.format(Locale.ROOT, "%s RG 0.8 w %.2f %.2f m %.2f %.2f l S%n", VERDE, MARGEN, y, ANCHO - MARGEN, y));
    }

    private float alto(String[] celdas, float[] w, boolean negrita) {
        int max = 1;
        for (int i = 0; i < celdas.length; i++) {
            max = Math.max(max, partir(celdas[i], w[i] - 8, negrita, 9).size());
        }
        return max * 12 + 6;
    }

    private void fila(String[] celdas, float[] w, boolean[] derecha, boolean cabecera) {
        float h = alto(celdas, w, cabecera);
        espacio(h);
        float x = MARGEN;
        if (cabecera) {
            pagina.append(String.format(Locale.ROOT, "%s rg %.2f %.2f %.2f %.2f re f%n", GRIS, MARGEN, y - h, UTIL, h));
        }
        for (int i = 0; i < celdas.length; i++) {
            float ly = y - 12;
            for (String l : partir(celdas[i], w[i] - 8, cabecera, 9)) {
                float lx = derecha != null && derecha[i] && !cabecera ? x + w[i] - 4 - ancho(l, false, 9) : x + 4;
                texto(lx, ly, l, cabecera, 9, "0 0 0");
                ly -= 12;
            }
            pagina.append(String.format(Locale.ROOT, "0.6 0.6 0.6 RG 0.5 w %.2f %.2f %.2f %.2f re S%n", x, y - h, w[i], h));
            x += w[i];
        }
        y -= h;
    }

    private void texto(float x, float yy, String t, boolean negrita, float tam, String color) {
        pagina.append(operadorTexto(x, yy, t, negrita, tam, color));
    }

    private static String operadorTexto(float x, float yy, String t, boolean negrita, float tam, String color) {
        return String.format(Locale.ROOT, "BT %s rg /%s %.1f Tf %.2f %.2f Td (%s) Tj ET%n",
                color, negrita ? "F2" : "F1", tam, x, yy, literal(t));
    }

    /** Parte el texto en líneas que caben en {@code ancho} puntos, respetando los saltos de línea. */
    static List<String> partir(String texto, float ancho, boolean negrita, float tam) {
        List<String> lineas = new ArrayList<>();
        for (String parrafo : (texto == null ? "" : texto).split("\n", -1)) {
            StringBuilder l = new StringBuilder();
            for (String palabra : parrafo.split(" ")) {
                String prueba = l.length() == 0 ? palabra : l + " " + palabra;
                if (ancho(prueba, negrita, tam) <= ancho) {
                    l.setLength(0);
                    l.append(prueba);
                    continue;
                }
                if (l.length() > 0) {
                    lineas.add(l.toString());
                    l.setLength(0);
                }
                // Una palabra más larga que la línea se corta donde quepa
                String resto = palabra;
                while (ancho(resto, negrita, tam) > ancho && resto.length() > 1) {
                    int k = resto.length() - 1;
                    while (k > 1 && ancho(resto.substring(0, k), negrita, tam) > ancho) k--;
                    lineas.add(resto.substring(0, k));
                    resto = resto.substring(k);
                }
                l.append(resto);
            }
            lineas.add(l.toString());
        }
        return lineas;
    }

    // ------------------------------------------------------------------ fuentes y codificación

    /** Anchos de Helvetica y Helvetica-Bold (métricas AFM de Adobe) para los caracteres 32 a 126. */
    private static final short[] HELVETICA = {278, 278, 355, 556, 556, 889, 667, 191, 333, 333, 389, 584, 278, 333,
            278, 278, 556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 278, 278, 584, 584, 584, 556, 1015, 667, 667,
            722, 722, 667, 611, 778, 722, 278, 500, 667, 556, 833, 722, 778, 667, 778, 722, 667, 611, 722, 667, 944,
            667, 667, 611, 278, 278, 278, 469, 556, 333, 556, 556, 500, 556, 556, 278, 556, 556, 222, 222, 500, 222,
            833, 556, 556, 556, 556, 333, 500, 278, 556, 500, 722, 500, 500, 500, 334, 260, 334, 584};
    private static final short[] HELVETICA_BOLD = {278, 333, 474, 556, 556, 889, 722, 238, 333, 333, 389, 584, 278,
            333, 278, 278, 556, 556, 556, 556, 556, 556, 556, 556, 556, 556, 333, 333, 584, 584, 584, 611, 975, 722,
            722, 722, 722, 667, 611, 778, 722, 278, 556, 722, 611, 833, 722, 778, 667, 778, 722, 667, 611, 722, 667,
            944, 667, 667, 611, 333, 278, 333, 584, 556, 333, 556, 611, 556, 611, 556, 333, 611, 611, 278, 278, 556,
            278, 889, 611, 611, 611, 611, 389, 556, 333, 611, 556, 778, 556, 556, 500, 389, 280, 389, 584};

    static float ancho(String t, boolean negrita, float tam) {
        float suma = 0;
        for (char c : t.toCharArray()) {
            char base = c == '−' ? '-' : sinTilde(c);
            short[] tabla = negrita ? HELVETICA_BOLD : HELVETICA;
            if (base >= 32 && base <= 126) suma += tabla[base - 32];
            else if (c == '—') suma += 1000;
            else suma += 556;   // « » – • y demás signos de WinAnsi rondan ese ancho
        }
        return suma * tam / 1000;
    }

    /** Letra sin tilde, para medir: «á» mide lo mismo que «a» en Helvetica. */
    private static char sinTilde(char c) {
        String d = java.text.Normalizer.normalize(String.valueOf(c), java.text.Normalizer.Form.NFD);
        return d.charAt(0);
    }

    /** Texto como cadena literal de PDF en WinAnsi; lo que no existe en esa codificación se sustituye. */
    private static String literal(String t) {
        // WinAnsi no tiene el signo menos tipográfico (U+2212) que usa Formato: sin esto los negativos salen «?»
        String s = t.replace("≥", ">=").replace("≤", "<=").replace("│", "|").replace("−", "-");
        byte[] b = s.getBytes(WIN);
        StringBuilder r = new StringBuilder();
        for (byte x : b) {
            char c = (char) (x & 0xFF);
            if (c == '(' || c == ')' || c == '\\') r.append('\\');
            r.append(c);
        }
        return r.toString();
    }

    private static String textoUnicode(String t) {
        StringBuilder h = new StringBuilder("<FEFF");
        for (byte b : t.getBytes(StandardCharsets.UTF_16BE)) h.append(String.format("%02X", b));
        return h.append('>').toString();
    }

    // ------------------------------------------------------------------ logotipo y bytes

    private void cargarLogo() {
        String ruta = Configuracion.opcional("documentos.logo");
        if (ruta == null) {
            return;
        }
        try {
            BufferedImage img = ImageIO.read(new File(ruta));
            if (img == null) {
                System.err.println("documentos.logo no es una imagen JPG o PNG: " + ruta);
                return;
            }
            // Sin transparencia: se pinta sobre blanco y se guarda como JPEG (filtro DCTDecode del PDF)
            BufferedImage rgb = new BufferedImage(img.getWidth(), img.getHeight(), BufferedImage.TYPE_INT_RGB);
            Graphics2D g = rgb.createGraphics();
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, img.getWidth(), img.getHeight());
            g.drawImage(img, 0, 0, null);
            g.dispose();
            ByteArrayOutputStream b = new ByteArrayOutputStream();
            ImageIO.write(rgb, "jpg", b);
            logo = b.toByteArray();
            logoAncho = img.getWidth();
            logoAlto = img.getHeight();
        } catch (IOException e) {
            System.err.println("No se pudo leer documentos.logo (" + ruta + "): " + e);
        }
    }

    private static byte[] ascii(String s) {
        return s.getBytes(StandardCharsets.ISO_8859_1);
    }

    private static byte[] flujo(String diccionario, byte[] datos) {
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        escribir(o, ascii("<< " + diccionario + " /Length " + datos.length + " >>\nstream\n"));
        escribir(o, datos);
        escribir(o, ascii("\nendstream"));
        return o.toByteArray();
    }

    private static byte[] comprimir(byte[] datos) {
        Deflater d = new Deflater();
        d.setInput(datos);
        d.finish();
        ByteArrayOutputStream o = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        while (!d.finished()) {
            int n = d.deflate(buf);
            o.write(buf, 0, n);
        }
        d.end();
        return o.toByteArray();
    }

    private static void escribir(ByteArrayOutputStream o, byte[] b) {
        o.write(b, 0, b.length);
    }
}
