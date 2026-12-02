package alimentoanimal.control;

import alimentoanimal.entidad.Categoria;
import alimentoanimal.entidad.Concepto;
import alimentoanimal.entidad.DetalleParte;
import alimentoanimal.entidad.Listas;
import alimentoanimal.entidad.Renglon;
import alimentoanimal.interfaz.comun.Formato;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

/**
 * Los datos declarados de un parte como filas «dato – valor». Los usan el comprobante DOC-01-01
 * (dato 8: «resumen de los datos principales de la categoría») y la tabla 3.02 de PNT-02-02.
 * Las filas siguen el orden de los campos del formulario de la categoría.
 */
public final class ResumenParte {

    private ResumenParte() {}

    public static List<String[]> filas(Categoria c, DetalleParte d, List<Renglon> renglones) {
        List<String[]> f = new ArrayList<>();
        switch (c) {
            case VACUNO -> {
                DetalleParte.Vacuno v = (DetalleParte.Vacuno) d;
                cabezas(f, Listas.CATEGORIAS_ANIMAL, renglones);
                for (Concepto k : Listas.CULTIVOS_VACUNO) {
                    Renglon r = buscar(renglones, k.codigo());
                    if (r != null) {
                        f.add(fila(k.nombre() + ": superficie y rendimiento",
                                dec(r.superficie()) + " ha · " + dec(r.rendimiento()) + " tn/ha"));
                    }
                }
                f.add(fila("Producción de pastos (tn)", dec(v.prodPastos())));
                f.add(fila("Producción de forrajes (tn)", dec(v.prodForrajes())));
                f.add(fila("Producción de plantas proteicas (tn)", dec(v.prodProteicas())));
                f.add(fila("Producción de concentrados (tn)", dec(v.prodConcentrados())));
                f.add(fila("Certificación de uso de suelo ganadero", v.certUsoSuelo()
                        ? "Sí · n.º " + v.numeroCertificacion() + ", emitida el " + Formato.fecha(v.fechaEmisionCert())
                        : "No"));
            }
            case MENOR -> {
                DetalleParte.Menor m = (DetalleParte.Menor) d;
                cabezas(f, Listas.ESPECIES_MENOR, renglones);
                f.add(fila("Bancos de proteína (ha)", dec(m.haBancosProteina())));
                f.add(fila("Bancos de forraje (ha)", dec(m.haBancosForraje())));
                f.add(fila("Biomasa y forrajes producidos (tn)", dec(m.tnBiomasa())));
                f.add(fila("Uso de bancos de proteína locales de corte", m.usaBancosLocales()
                        ? "Sí · " + dec(m.haBancosLocalesUsadas()) + " ha" : "No"));
                f.add(fila("Volumen certificado para heno o ensilaje (tn)", dec(m.volumenHenoEnsilaje())));
            }
            case PORCINO -> {
                DetalleParte.Pienso p = (DetalleParte.Pienso) d;
                for (Concepto k : List.of(Listas.YUCA, Listas.BONIATO)) {
                    cultivoPienso(f, k, buscar(renglones, k.codigo()), false);
                }
                f.add(fila("Hectáreas contratadas con la Empresa Porcina", dec(p.haContratadas())));
                f.add(fila("N.º del contrato", p.numeroContrato() == null ? "—" : p.numeroContrato()));
                f.add(fila("Residuos de cosecha aprovechables (tn)", dec(p.residuosCosecha())));
            }
            case AVICOLA -> {
                DetalleParte.Pienso p = (DetalleParte.Pienso) d;
                for (Concepto k : List.of(Listas.MAIZ, Listas.SOYA)) {
                    cultivoPienso(f, k, buscar(renglones, k.codigo()), true);
                }
                f.add(fila("Certificación de sistema de riego operativo", siNo(p.riegoCertificado())));
                f.add(fila("Compromiso de entrega a la planta de pienso criollo", siNo(p.compromisoEntrega())
                        + (p.nombrePlanta() == null ? "" : " · " + p.nombrePlanta())));
            }
            case LABORAL -> {
                DetalleParte.Laboral l = (DetalleParte.Laboral) d;
                for (Concepto k : Listas.NIVELES_LABORALES) {
                    Renglon r = buscar(renglones, k.codigo());
                    if (r != null) {
                        String texto = "plantilla " + ent(r.cantidad()) + " · plazas " + r.plazas()
                                + (r.especialidades() == null ? "" : " · " + r.especialidades());
                        f.add(fila(k.nombre(), texto));
                    }
                }
                f.add(fila("Incremento de hectáreas agrícolas", dec(l.incrementoHa())));
                f.add(fila("Incremento de instalaciones", String.valueOf(l.incrementoInstalaciones())));
                f.add(fila("Fundamentación del incremento", l.fundamentacion()));
                f.add(fila("Graduados previstos – universitarios", String.valueOf(l.graduadosUniversitarios())));
                f.add(fila("Graduados previstos – técnicos medios", String.valueOf(l.graduadosTecnicos())));
            }
        }
        return f;
    }

    private static void cabezas(List<String[]> f, List<Concepto> lista, List<Renglon> renglones) {
        for (Concepto k : lista) {
            Renglon r = buscar(renglones, k.codigo());
            if (r != null) {
                f.add(fila("Cabezas: " + k.nombre(), ent(r.cantidad())));
            }
        }
    }

    private static void cultivoPienso(List<String[]> f, Concepto k, Renglon r, boolean conProduccion) {
        if (r == null || r.superficie() == null || r.superficie().signum() == 0) {
            f.add(fila(k.nombre() + ": hectáreas sembradas", "0,00"));
            return;
        }
        String t = dec(r.superficie()) + " ha · " + dec(r.rendimiento()) + " tn/ha"
                + (conProduccion ? " · " + dec(r.produccion()) + " tn" : "") + " · " + dec(r.precio()) + " CUP/tn";
        f.add(fila(k.nombre() + ": superficie, rendimiento" + (conProduccion ? ", producción" : "") + " y precio", t));
    }

    static Renglon buscar(List<Renglon> renglones, String concepto) {
        for (Renglon r : renglones) {
            if (r.concepto().equals(concepto)) {
                return r;
            }
        }
        return null;
    }

    private static String[] fila(String dato, String valor) {
        return new String[] {dato, valor};
    }

    static String dec(BigDecimal v) {
        return v == null ? "—" : Formato.decimal(v, 2);
    }

    static String ent(BigDecimal v) {
        return v == null ? "—" : Formato.decimal(v, 0);
    }

    private static String siNo(Boolean b) {
        return b == null ? "—" : b ? "Sí" : "No";
    }
}
