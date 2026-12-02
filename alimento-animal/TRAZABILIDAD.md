# Trazabilidad — Iteraciones 1 a 4

Relaciona cada caso de uso (CUS) de la especificación con lo que lo programa. Prefijos: `Pnt` = pantalla
(PNT), `Ven` = ventana con campos propios (VEN), `Ctrl` = control del caso de uso, `DAO` = acceso a una tabla.
Las ventanas VEN que solo tienen texto y botones se muestran con `Dialogos.ven(…)` (JOptionPane), con el
título y el texto exactos de `mensajes.properties`. Los campos llevan como nombre su identificador de la
especificación (`setName("2.02")`), y los mensajes, su identificador MSG-NN-nn.

## Casos de uso

| CUS | Pantallas (interfaz) | Ventanas | Control | Datos (tablas y vistas) |
|---|---|---|---|---|
| CUS-01 Registrar parte primario | `Pnt0101DatosParte` = PNT-01-01; `FormularioParte` (base común) con `Pnt0102GanadoVacuno`, `Pnt0103GanadoMenor`, `Pnt0104SiembrasPorcino`, `Pnt0105SiembrasAvicola`, `Pnt0106FuerzaLaboral` = PNT-01-02 a 06 y `PanelAdjuntos`; `Pnt0107Comprobante` = PNT-01-07 | VEN-01-01 a 01-13 con `Dialogos` (VEN-01-03 a 07 según la categoría) | `CtrlRegistrarParte`, `Campos` (V-04), `ResumenParte`; documento DOC-01-01 `ComprobanteRegistro` | `ParteDAO` → parte_primario, detalle_vacuno, detalle_menor, detalle_pienso, detalle_laboral, parte_renglon, fn_quinto_dia_habil; `AdjuntoDAO` → adjunto; `DocumentoDAO` → documento_generado; `EntidadDAO`; `ParametroDAO` |
| CUS-02 Verificar parte primario | `Pnt0201PartesPendientes` = PNT-02-01, `Pnt0202VerificarParte` = PNT-02-02 | VEN-02-01 a 02-06 y VEN-02-07 (añadida, decisión 28) | `CtrlVerificarParte`, `ResumenParte`; documento DOC-02-01 `ConstanciaVerificacion` | `ParteDAO` (partes «Recibido», reserva, verificación; trg_num_02_cac asigna el CAC), `AdjuntoDAO`, `DocumentoDAO`, `EntidadDAO` |
| CUS-09 Programar inspección técnica (extiende CUS-02) | `Pnt0901ProgramarInspeccion` = PNT-09-01 (desde «Requiere inspección» de PNT-02-02), `Pnt0902InspeccionesProgramadas` = PNT-09-02, `Pnt0903ReprogramarInspeccion` = PNT-09-03 | VEN-09-01 a 09-09; VEN-10-06 (decisión 58) | `CtrlProgramarInspeccion`, `SuperficiesParte`; documento DOC-09-01 `OrdenDeInspeccion` | `InspeccionDAO` → orden_inspeccion (trg_num_06_ioi asigna el IOI), parcela_inspeccion; `ParteDAO`/`ObjecionDAO` (estado del parte); `DocumentoDAO`; `DiaNoHabilDAO`; `EntidadDAO`; `ParametroDAO` (DIAS_MAX_PROGRAMACION) |
| CUS-10 Registrar acta de inspección | `Pnt1001InspeccionesPendientes` = PNT-10-01, `Pnt1002ActaInspeccion` = PNT-10-02, con `PanelAdjuntos` | VEN-10-01 a 10-09 | `CtrlRegistrarActa`, `ReglasArchivo`; documentos DOC-10-01 `ActaDeInspeccion` y DOC-10-02 `ConstanciaNegativaFirma` | `InspeccionDAO` (trg_num_07_aic y trg_num_08_cnf asignan AIC y CNF); `AdjuntoDAO` → adjunto de la orden; `DocumentoDAO`; `ParametroDAO` (TOL_AJUSTE_PCT [C12], TOL_AJUSTE_MAYOR_PCT, MAX_MB_ADJUNTO) |
| CUS-11 Ajustar parte según acta (incluye CUS-12) | `Pnt1101ActasPendientes` = PNT-11-01, `Pnt1102AjustarParte` = PNT-11-02 | VEN-11-01 a 11-08 | `CtrlAjustarParte`, `CtrlValidarDatos.consistenciaAjuste` (V-A), `SuperficiesParte`, `Reserva` | `InspeccionDAO` → orden_inspeccion, parte_renglon (superficie_original_ha), detalle_menor, detalle_laboral, parte_primario (ajustado_de_oficio); `ReservaDAO` |
| CUS-12 Validar datos (ámbito parte; lo incluye CUS-02) | `Pnt1201ResultadoValidacion` = PNT-12-01 | VEN-12-01, 12-02, 12-04, 12-05, 12-06 | `CtrlValidarDatos` | `ParametroDAO` → v_parametro_vigente; `ParteDAO` (detalle y renglones) |
| CUS-12 Validar datos, ámbito consolidado (lo incluye CUS-14) | `Pnt1201ResultadoValidacion.validarConsolidado` = PNT-12-01 | VEN-12-01, 12-02, 12-04 a 12-06 | `CtrlValidarDatos.validarConsolidado` (V-A a V-F por categoría) | `InformeDAO` (totales por concepto, partes pendientes del período); `ParteDAO`; `ParametroDAO` |
| CUS-13 Convertir datos a balances técnicos (lo activa CUS-14) | Se muestra en PNT-14-03 (decisión 70) | VEN-14-06 (MSG-14-07 con el motivo MSG-13-02 a 13-10) | `CtrlConvertirBalances` (F-01 a F-08) | `ParteDAO` (renglones); `ParametroDAO` (PESO_MEDIO_*, NORMA_*, MATRIZ_*, RENDIMIENTO_*, PRECIO_CUP_*, HA_POR_*) [C13] |
| CUS-14 Elaborar informe provincial (incluye CUS-12 y CUS-13) | `Pnt1401Informes` = PNT-14-01; `PasoInforme` (base del asistente) con `Pnt1402PartesCobertura`, `Pnt1403Balances`, `Pnt1404Metas`, `Pnt1405Texto`, `Pnt1406Resumen` = PNT-14-02 a 06 | VEN-14-01 a 14-09 | `CtrlElaborarInforme`; documentos DOC-14-01 `InformeProvincial` (DOCX con `Docx` y PDF) y DOC-14-02 (XLSX con `Xlsx`) | `InformeDAO` → informe_provincial (trg_num_09_ipp asigna el IPP), informe_parte, informe_balance; `DocumentoDAO` [C14] |
| CUS-15 Registrar convocatoria del CTA | `Pnt1501ConvocarCta` = PNT-15-01, `Pnt1502Convocatorias` = PNT-15-02, con `TablaPersonas` | VEN-15-01 a 15-07 | `CtrlConvocarCta`; documento DOC-15-01 `CitacionCta` | `InformeDAO` → cta_sesion (trg_num_11_cta), cta_participante; `DocumentoDAO`; `ParametroDAO` (DIAS_MAX_CONVOCATORIA [C13]) |
| CUS-16 Registrar dictamen del CTA | `Pnt1601RegistrarDictamen` = PNT-16-01, con `TablaPersonas` y `PanelAdjuntos` | VEN-16-01 a 16-07 | `CtrlRegistrarDictamen`, `ReglasArchivo`; documento DOC-16-01 `ConstanciaDictamen` | `InformeDAO` → cta_sesion (trg_num_12_dct, trg_quorum), cta_participante, informe_provincial; `AdjuntoDAO` (ACTA_CTA); `DocumentoDAO`; `ParametroDAO` (PLAZO_DICTAMEN_H [C13]) |
| CUS-17 Generar informe oficial | `Pnt1701InformeOficial` = PNT-17-01 | VEN-17-01 a 17-06 | `CtrlInformeOficial`, `CtrlValidarDatos.suma` (VR-02); documento DOC-17-01 `InformeOficial` | `InformeDAO` (trg_num_10_iof asigna el IOF), informe_balance; `DocumentoDAO` (versiones [C14]) |
| CUS-18 Registrar remisión del informe | `Pnt1801RegistrarRemision` = PNT-18-01 | VEN-18-01 a 18-06 | `CtrlRegistrarRemision`; documento DOC-18-01 `ConstanciaRemision` | `InformeDAO` → informe_remision (trg_num_13_rms), informe_provincial; `DocumentoDAO` |
| CUS-19 Registrar evaluación de un organismo superior | `Pnt1901RegistrarEvaluacion` = PNT-19-01, con `PanelAdjuntos` | VEN-19-01 a 19-09 | `CtrlRegistrarEvaluacion`, `ReglasArchivo`; documento DOC-19-01 `ConstanciaEvaluacion` | `InformeDAO` → informe_remision (trg_num_14_eva), informe_provincial; `AdjuntoDAO` (DOC_EVALUACION); `DocumentoDAO` |
| CUS-03 Solicitar rectificación de datos (extiende CUS-02) | `Pnt0301SolicitarRectificacion` = PNT-03-01, desde «Objetar» de PNT-02-02 | VEN-03-01 a 03-07 | `CtrlSolicitarRectificacion`; documento DOC-03-01 `NotificacionObjecion` | `ObjecionDAO` → objecion (trg_num_03_nob asigna el NOB), senalamiento; `ParteDAO` (estado «Objetado»); `DocumentoDAO`; `ParametroDAO` (PLAZO_RECTIF_H) |
| CUS-04 Registrar rectificación recibida | `Pnt0401PartesObjetados` = PNT-04-01, `Pnt0402RegistrarRectificacion` = PNT-04-02, con `PanelAdjuntos` | VEN-04-01 a 04-09 | `CtrlRegistrarRectificacion`, `ReglasArchivo`; documento DOC-04-01 `AcuseRectificacion` | `ObjecionDAO` → objecion (trg_num_04_are asigna el ARE), senalamiento (correcciones); `AdjuntoDAO` → adjunto de la objeción; `DocumentoDAO`; `ParametroDAO` |
| CUS-05 Controlar objeciones vencidas (abstracto) | `Pnt0501ObjecionesVencidas` = PNT-05-01 | VEN-05-01, 05-02 | `CtrlControlarObjeciones` (abstracta: VR-01 a VR-04 comunes y la reserva) | — (solo enruta) |
| CUS-06 Consultar objeciones vencidas | `Pnt0601ObjecionesVencidas` = PNT-06-01 | VEN-06-01 a 06-06 | `CtrlConsultarObjecionesVencidas` extiende `CtrlControlarObjeciones` | `ObjecionDAO` → objecion, parte_primario (vencidas con horas de retraso); `EntidadDAO` |
| CUS-07 Registrar incumplimiento de rectificación | `Pnt0701RegistrarIncumplimiento` = PNT-07-01 | VEN-07-01 a 07-07 | `CtrlRegistrarIncumplimiento` extiende `CtrlControlarObjeciones`, `Reserva`; documento DOC-07-01 `AvisoIncumplimiento` | `ObjecionDAO` → objecion (trg_num_05_ain asigna un AIN por operación, C10); `ParteDAO` (estado «Incumplimiento»); `DocumentoDAO`; `ReservaDAO` |
| CUS-08 Conceder prórroga | `Pnt0801ConcederProrroga` = PNT-08-01 | VEN-08-01 a 08-08 | `CtrlConcederProrroga` extiende `CtrlControlarObjeciones`, `Reserva` | `ObjecionDAO` → objecion (columnas de prórroga y fecha límite vigente); `ParametroDAO` (PRORROGA_MAX_H); `ReservaDAO` |
| CUS-32 Autenticar especialista | `PntAccesoSistema` (paso 1), `PntIniciarSesion` = PNT-32-01, `PntMenuPrincipal` = PNT-32-02 | VEN-32-01 `VenSesionPorExpirar`; VEN-32-02 a 32-06 con `Dialogos` (en `Sesion` y `PntIniciarSesion`) | `CtrlAutenticar`, `Sesion` | `RegistroAccesoDAO` → registro_acceso; `ParametroDAO` → v_parametro_vigente; Directorio Activo (`DirectorioActivoLdap`) |
| CUS-33 Autenticar coordinador | Las mismas clases con el rol Coordinador: PNT-33-01, PNT-33-02 | VEN-33-01 a 33-06, igual que CUS-32 | `CtrlAutenticar`, `Sesion` | Igual que CUS-32 |
| CUS-20 Gestionar entidades (abstracto) | `Pnt2001EntidadesOperaciones` = PNT-20-01 | VEN-20-90 (`Sesion`), VEN-20-91 | `CtrlGestionarEntidades` (abstracta), `Autorizacion` | — (solo enruta) |
| CUS-21 Adicionar entidad | `Pnt2101AdicionarEntidad` = PNT-21-01, con `FormularioEntidad` | VEN-21-01 a 21-05, 21-90, 21-91 | `CtrlAdicionarEntidad` extiende `CtrlGestionarEntidades` | `EntidadDAO` → entidad_productiva, seq_entidad |
| CUS-22 Consultar entidad | `Pnt2201ConsultarEntidades` = PNT-22-01, `Pnt2202DetalleEntidad` = PNT-22-02, con `PanelListaEntidades` | VEN-22-02, 22-90, 22-91 | `CtrlConsultarEntidad` | `EntidadDAO`; `ParteDAO` → parte_primario (conteo por estado) |
| CUS-23 Modificar entidad | `Pnt2301SeleccionarEntidad` = PNT-23-01, `Pnt2302ModificarEntidad` = PNT-23-02 | VEN-23-01 a 23-06, 23-90, 23-91 | `CtrlModificarEntidad` | `EntidadDAO` |
| CUS-24 Desactivar entidad | `Pnt2401DesactivarEntidad` = PNT-24-01 | VEN-24-01 a 24-04, 24-06, 24-90, 24-91 | `CtrlDesactivarEntidad` | `EntidadDAO`; `ParteDAO` (partes en curso) |
| CUS-25 Reactivar entidad | `Pnt2501ReactivarEntidad` = PNT-25-01 | VEN-25-01 a 25-05, 25-90, 25-91 | `CtrlReactivarEntidad` | `EntidadDAO` |
| CUS-26 Gestionar parámetros (abstracto) | `Pnt2601ParametrosNormativos` = PNT-26-01 | VEN-26-90, 26-91 | `CtrlGestionarParametros` (abstracta), `Autorizacion`, `ReglaParametro` | — (solo enruta) |
| CUS-27 Consultar parámetros | `Pnt2701ConsultarParametros` = PNT-27-01, `Pnt2702DetalleParametro` = PNT-27-02, con `PanelListaParametros` | VEN-27-90, 27-91, 27-92 | `CtrlConsultarParametros` | `ParametroDAO` → v_parametro_vigente, parametro_normativo |
| CUS-28 Modificar parámetro | `Pnt2801SeleccionarParametro` = PNT-28-01, `Pnt2802ModificarValor` = PNT-28-02, `Pnt2803ModificarMatriz` = PNT-28-03 | VEN-28-01 a 28-05, 28-90 a 28-92 | `CtrlModificarParametro` | `ParametroDAO` → parametro_normativo; `ParteDAO` (recálculo de plazos con fn_quinto_dia_habil) |
| CUS-29 Consultar historial | `Pnt2901HistorialCambios` = PNT-29-01, `Pnt2902ResultadoHistorial` = PNT-29-02 | VEN-29-90 a 29-92 | `CtrlConsultarHistorial` | `ParametroDAO` → v_historial_parametro, v_historial_dia_no_habil |
| CUS-30 Adicionar día no hábil | `Pnt3001AdicionarDiaNoHabil` = PNT-30-01 | VEN-30-01 `VenPlazosAfectados`; VEN-30-02 a 30-05, 30-90 a 30-92 | `CtrlAdicionarDiaNoHabil` | `DiaNoHabilDAO` → dia_no_habil (el trigger trg_plazos_dia recalcula los plazos) |
| CUS-31 Eliminar día no hábil | `Pnt3101EliminarDiaNoHabil` = PNT-31-01 | VEN-31-01 `VenPlazosAfectados`; VEN-31-02 a 31-05, 31-90 a 31-92 | `CtrlEliminarDiaNoHabil` | `DiaNoHabilDAO` → dia_no_habil (eliminación lógica) |

Clases comunes: `Pantalla` (base de las pantallas), `Formulario` (campos con su línea de error),
`Dialogos`, `Mensajes`, `Formato` (formatos de la sección 2.1), `CampoTexto` (también numérico: no deja
escribir letras), `AreaTexto` y `Contador` (contador de caracteres), `Tabla`, `TablaEditable` (tablas
repetibles del parte y señalamientos), `PanelDesplazable`, `Archivos`
(descargar y ver archivos), `Errores`, `ErrorSistema` (código E-NNxx de los mensajes de error del
sistema: 01 = operación principal del CUS, 02 = lecturas auxiliares), `Conexion` (transacción única con
el usuario en `app.usuario`, sección 2.4), `ReservaDAO` y `Reserva` (reserva de un parte o una objeción
mientras su pantalla está abierta). Documentos que genera el sistema: paquete `documentos`, con
`Pdf`, `Docx` y `Xlsx` (generadores propios) y una clase por documento DOC-NN-nn.

## Ventanas y mensajes de la especificación que no se usan

| Elemento | Por qué |
|---|---|
| VEN-22-01 | La especificación la da como alternativa al aviso en pantalla; se usa el aviso (MSG-22-01). |
| VEN-24-05, MSG-24-07 | Solo aplica a una «solicitud externa» de eliminar. La aplicación no ofrece eliminar entidades y el código no tiene ningún DELETE sobre entidad_productiva. |
| VEN-26-92 | PNT-26-01 no lee ni guarda datos, así que no puede fallar al prepararse. |
| VEN-30-06, VEN-31-06, MSG-26-94 a 31-94 | Revalidar el grupo con el Directorio Activo en cada operación; ver decisión 2. |
| MSG-26-93, MSG-27-93, MSG-29-93 | «Salir sin guardar» en pantallas de solo lectura: no hay nada que guardar. |
| MSG-20-01, MSG-20-02 | Ningún paso del flujo de CUS-20 los muestra; PNT-20-01 muestra su texto de ayuda (1.01). |
| MSG-12-04, MSG-12-05, MSG-12-11, VEN-12-03 | Son del ámbito consolidado de CUS-12, que usa CUS-14 (iteración 5). |
| MSG-05-03 | PNT-05-01 no lee ni guarda datos, así que no puede fallar al abrirse (como VEN-26-92). |
| MSG-12-09 | Compara las UGM con los pesos medios por categoría animal, que la base no guarda (decisión 23). |

## Decisiones donde los documentos no coinciden

Criterio acordado: en nombres y estructura de datos manda la base de datos (v1.5); en comportamiento y
pantallas, la especificación de casos de uso.

1. **Punto de entrada.** El paso 1 de CUS-32/33 dice «abre el sistema y elige la opción Autenticar
   especialista / coordinador» (en web era la dirección de acceso). En escritorio es `PntAccesoSistema`,
   con esos dos botones.
2. **Rol leído al autenticar.** CUS-20 dice que el grupo se lee «ya cargado al autenticar»; CUS-26 a 31
   piden volver a consultar el Directorio Activo en cada operación. Eso exigiría guardar una cuenta de
   servicio del dominio en cada PC, así que se usa el rol leído al autenticar. Un cambio de grupo en el
   Directorio Activo se aplica en el siguiente inicio de sesión.
3. **Traza de uso.** Varios pasos dicen «registra en la traza» (acceso al módulo, alta o cambio de una
   entidad, recálculo de un plazo). La base de datos no tiene una tabla de traza general: queda registrado
   lo que la base guarda (registro_acceso, historial de parámetros y de días no hábiles, historial de
   estados del parte).
4. **Usuario y fecha en las entidades.** Con el cambio C7 de la base v1.2, entidad_productiva guarda quién
   y cuándo la creó (creada_por, creada_en) y la última modificación, desactivación o reactivación
   (modificada_por, modificada_en). PNT-22-02 muestra los 8 datos con la «fecha de alta», y la versión que
   compara CUS-23 (VR-05) es modificada_en: si otro usuario modificó, desactivó o reactivó la entidad
   mientras se editaba, se muestra VEN-23-05.
5. **Código de entidad.** EP-NNNNN (cambio C4 de la base v1.1). MSG-21-13 dice «99 999 códigos (EP-99999)».
6. **Matriz de distribución.** La especificación la trata como un parámetro (MATRIZ_DIST); en la base son
   cinco claves (MATRIZ_PASTOS… MATRIZ_PIENSOS). La aplicación las muestra juntas en PNT-27-02, las edita
   juntas en PNT-28-03 (una transacción) y las agrupa en una fila del historial.
7. **Grupo «Sistema».** Existe en la base; se agrega a la lista «Grupo» de PNT-27-01 y PNT-28-01.
8. **Decimales y rangos de los parámetros.** La base no los guarda. Se aplican los de la especificación
   (kg/UGM/día, tn/ha, CUP/tn, plazos y matriz) y, para el resto, los propuestos en `ReglaParametro`:
   % 0,00–100,00; kg y ha 1–9 999; días del año 360–366; archivos 1–20; MB 1–10; minutos 1–120.
9. **Descripción de uso del parámetro** (PNT-27-02, 2.01). La base no la guarda; se muestran clave,
   nombre, grupo y unidad.
10. **De CUS-27 a CUS-28/29 con el parámetro elegido.** PNT-27-01 no tiene botones para eso en su
    diccionario de campos; no se agregaron.
11. **Partes que se recalculan.** La especificación dice Recibido, Objetado y En inspección; la base
    (trg_recalcular_plazos) recalcula Recibido y Objetado. Manda la base.
12. **Plazo con vigencia futura.** Si se cambia DIAS_PLAZO_ENTREGA con vigencia futura, los partes ya
    registrados no se recalculan solos ese día (no hay un proceso programado). Los partes nuevos sí usan el
    valor vigente.
13. **Nombres de parámetros de sesión.** SESION_MIN y SESION_AVISO_MIN de la especificación son
    TIMEOUT_SESION_MIN y AVISO_SESION_MIN en la base.
14. **Datos de instalación.** Servidor del Directorio Activo, nombres de los grupos y espera máxima van en
    `config.properties`: la base guarda valores numéricos y estos son datos de la instalación (C32.9).
15. **Sesión cerrada desde otro equipo.** Al aceptar VEN-32-05, la otra PC lo detecta en su siguiente
    acción (como máximo un minuto después) y muestra la ventana de sesión expirada; la especificación no
    define un mensaje propio para ese caso.
16. **Error de base de datos al autenticar.** La especificación no tiene MSG-32-92; se muestra el error
    del sistema con su código, como en los demás casos de uso.
17. **«Entrar» tras cuenta bloqueada (CA-03).** Queda deshabilitado hasta que se escribe otro usuario;
    si no, la pantalla quedaría bloqueada para siempre.
18. **Cerrar la ventana.** La X equivale a «Cerrar sesión» (VEN-32-03/33-03) con sesión abierta y a
    «Salir» sin sesión.
19. **Validación al salir de cada campo** (CUS-21 paso 7, CUS-23 paso 14). Se muestran solo los errores
    de los campos ya visitados; al guardar, todos.
20. **Directorio Activo simulado.** `DirectorioActivoSimulado` y `da.modo=SIMULADO` sirven para
    desarrollar y demostrar sin servidor de dominio. En la instalación real se usa `da.modo=LDAP`.

### Iteración 2 (CUS-01, CUS-02, CUS-12)

21. **Documentos generados** (acordado). El comprobante DOC-01-01 y la constancia DOC-02-01 se guardan
    tal como se entregaron en la tabla documento_generado (cambio C9 de la base v1.3), en la misma
    transacción que el registro o la verificación. La especificación dice que se pueden volver a descargar
    «desde la ficha del parte» o «desde PNT-02-01 (filtro Verificados)», pero ninguna pantalla de los
    diccionarios de campos tiene esa opción; quedan guardados para cuando la tenga.
22. **Advertencias aceptadas en el historial** (acordado). trg_historial_estado las toma de
    `app.advertencias`, y la observación del cambio de estado de `app.observaciones` (cambio C8), igual que
    el usuario. CUS-01 guarda las advertencias de V-08; CUS-02, la observación de la verificación.
23. **CUS-12 en el ámbito parte** (acordado). CUS-01 no captura totales declarados y la base no guarda
    pesos medios por categoría ni rangos de rendimiento por cultivo. Se aplican: V-B con el rango global
    0,01–500,00 tn/ha; V-C, que lo contratado cubra lo sembrado (≥ 100 %, como RN-05; la especificación de
    V-C dice «= 100,00 %», lo que rechazaría partes válidos según RN-05); V-D, la suma de la matriz; V-E,
    que PESO_UGM_KG y las normas 2030 existan y estén en rango. V-A y V-F se muestran como «No aplica».
24. **Generación de PDF** (acordado). Clase propia `documentos.Pdf`, sin bibliotecas: tamaño carta,
    fuentes Helvetica estándar, tablas y pie «Página n de m». El logotipo del MINAG se toma de
    `documentos.logo` en `config.properties` (la imagen la entrega la Delegación); sin ella, el documento
    sale sin logotipo.
25. **Maqueta de DOC-02-01.** La especificación da los «seis datos» solo en una figura. Se usan:
    1) encabezado; 2) n.º de constancia y fecha; 3) parte (registro, entidad, categoría, período);
    4) fecha de recepción e indicador de plazo; 5) lista de comprobación y observación; 6) quién verificó
    y cuándo.
26. **Puntos de la lista de comprobación (3.04).** La especificación no los enumera; se nombran por las
    columnas de la base: identificación, documentos, cifras y certificaciones (`CtrlVerificarParte.PUNTOS`).
27. **Reserva del parte** (CUS-02, paso 12). Bloqueo consultivo de PostgreSQL (`pg_try_advisory_lock`)
    sostenido por una conexión propia mientras PNT-02-02 está abierta. La lista no muestra los partes que
    otro especialista tiene abiertos; si dos lo eligen a la vez, el segundo ve VEN-02-04 con el estado
    «Recibido, en verificación por otro especialista». Se libera al salir, al verificar, al expirar la
    sesión o si la PC se apaga (el servidor cierra la conexión). No requiere cambios en la base.
28. **Sin permiso en CUS-02.** El paso 2 remite a VEN-02-05, que es la ventana de sesión expirada; se
    añadió VEN-02-07 «Sin permiso» con MSG-02-13.
29. **Error del sistema en lecturas.** CUS-01 solo tiene MSG-01-31 (VEN-01-11, «No se pudo registrar el
    parte…»); se muestra también si falla una lectura. CUS-02 usa MSG-02-11 (VEN-02-06) del mismo modo.
30. **Tolerancias W-01 a W-05.** C01.9 las nombra como parámetros (TOL_W01…), pero la base no los tiene:
    son constantes de `CtrlRegistrarParte` con los valores de V-08. El texto de cada advertencia lo arma
    la aplicación con los valores (la especificación solo da MSG-01-28 con la lista).
31. **Campos que gobierna una regla de categoría** (3.05, 3.07, 4.09, 5.09, 5.10, 6.07, 6.08). Si están
    vacíos se informa con el mensaje de la regla (MSG-01-17, 18, 20, 21, 22, 24) en VEN-01-04 a 07, como
    indica el paso 50, y no con «Campo obligatorio».
32. **Mensajes de archivo y de documento.** Nombre de archivo repetido: MSG-01-12. N.º de certificación
    o de contrato vacío o con caracteres no admitidos: MSG-01-37.
33. **Renglones de las siembras.** Yuca, boniato, maíz y soya se guardan siempre, con superficie 0 si no
    se sembró, para que el parte guarde lo que se escribió.
34. **Período de reporte.** «Máximo 12 meses atrás» incluye el mes de hace 12 meses (en 11/2026, desde
    11/2025). MSG-01-03, 25 y 27 dicen 12 meses, 10 MB y 5 archivos; la aplicación aplica los parámetros
    vigentes (MESES_RETRO_PERIODO, MAX_MB_ADJUNTO, MAX_ADJUNTOS) y muestra el texto de la especificación.
35. **PNT-12-01 es una pantalla** que vuelve a PNT-02-02 con lo marcado. «Volver» sin discrepancias se
    toma como «cancelado» (no «no cumple»), para no mostrar el estado 4 sin discrepancias que listar.
36. **Vista previa de adjuntos** (3.03): las imágenes se muestran en una ventana; los PDF se abren con el
    visor de la PC (Java no dibuja PDF); los XLSX se descargan.
37. **VEN-01-10** dice «(CUS-14)»; se usa el texto de MSG-01-35, que dice «(CUS-20)».
38. **Ventana principal de 1100 × 720.** Las pantallas del parte tienen más campos; las largas se
    desplazan en vertical.

### Iteración 3 (CUS-03 a CUS-08)

39. **Un aviso AIN por operación** (acordado, cambio C10 de la base v1.4). Todos los partes que se
    registran juntos en CUS-07 reciben el mismo número AIN-AAAA-NNNNNN (VR-04); la base lo asigna una vez
    por transacción. Se genera un solo DOC-07-01, guardado en documento_generado con la primera objeción
    de la operación; las demás lo encuentran por su numero_aviso.
40. **Rectificación después del incumplimiento** (acordado, cambio C11). La postcondición de CUS-07 dice
    que los recursos quedan paralizados «hasta que se registre la rectificación (CUS-04)», pero CUS-04
    solo listaba partes «Objetado». PNT-04-01 lista también los partes en «Incumplimiento», con el estado
    del plazo «VENCIDA · incumplimiento»; al registrar, el parte vuelve a «Recibido» y la objeción queda
    «Rectificada» (la base conserva cuándo se registró el incumplimiento). VR-05 de CUS-04 se amplía igual.
41. **Paralización de recursos** (VR-02 de CUS-07). No hay una marca aparte: una entidad está paralizada
    mientras tenga algún parte en «Incumplimiento». La consulta está en 02_consultas.sql.
42. **Opción «Solicitar rectificación de datos» del menú.** CUS-03 extiende CUS-02 (se objeta al
    verificar, paso 25 de CUS-02), así que la opción abre PNT-02-01; desde allí se elige el parte y,
    en PNT-02-02, el resultado «Objetar» abre PNT-03-01.
43. **Prórroga.** Guarda horas, observación, usuario y fecha-hora en la objeción, y la nueva fecha límite
    reemplaza a la vigente (es la que usan v_objeciones_vencidas y CUS-04). La fecha límite original sigue
    en la notificación DOC-03-01 guardada. La nueva fecha la calcula el servidor al guardar (ahora + horas):
    la de VEN-08-01 es la calculada en la PC y VEN-08-02 muestra la guardada.
44. **Reserva de objeciones** (CUS-07 paso 4, CUS-08 paso 5). Mismo mecanismo que la decisión 27, con
    otra clase de bloqueo (`ReservaDAO.OBJECION_EN_TRAMITE`); en CUS-07 se reservan todas o ninguna. Si
    otro especialista ya tiene una abierta, se informa con VEN-07-03 o VEN-08-04 y el estado «Objetado,
    en trámite por otro especialista».
45. **Datos de los documentos** (las maquetas son figuras). DOC-03-01, ocho datos: 1) encabezado,
    2) n.º NOB y fecha, 3) parte objetado, 4) motivos, 5) señalamientos, 6) explicación, 7) plazo de
    rectificación, 8) emisión. DOC-04-01, seis datos: 1) encabezado, 2) n.º ARE y fecha, 3) parte y
    objeción, 4) recepción de la planilla (fecha-hora, medio, en plazo o FUERA DE PLAZO), 5) correcciones
    por señalamiento, 6) registro. DOC-07-01: los seis datos que enumera VR-04 de CUS-07.
46. **Historial de estados.** La observación de cada cambio lleva el número del documento: «Objeción
    NOB-…», «Rectificación ARE-… (FUERA DE PLAZO)» y «Objeción NOB-… · aviso AIN-…: observación». La
    fecha-hora del registro de la rectificación es la del historial; rect_fecha_hora guarda la de
    recepción que se escribe en 2.02.
47. **Fecha de recepción** (CUS-04, VR-01): dd/mm/aaaa hh:mm, no anterior a la objeción (al minuto) ni
    posterior a ahora. Si es posterior a la fecha límite se avisa en la pantalla (MSG-04-10) y se pide
    confirmar con VEN-04-03; no impide registrar.
48. **PNT-05-01, botones 1.03 y 1.04.** Se habilitan al volver de PNT-06-01 con filas marcadas y actúan
    sobre esa selección, con las mismas comprobaciones que los botones 1.04 y 1.05 de PNT-06-01 (por eso
    muestran PNT-06-01 si hay algo que avisar).
49. **Selección en PNT-06-01.** Cada clic marca o desmarca una fila (paso 11), sin Ctrl. Los botones
    1.04 y 1.05 están deshabilitados mientras no hay filas marcadas (pasos 6 y 12), así que el aviso
    MSG-06-02 (estado 3) solo puede verse si se llega a esas acciones sin selección; el control lo
    comprueba igual (VR-03).
50. **Errores del sistema en lecturas** (como la decisión 29): CUS-03 usa VEN-03-06, CUS-04 VEN-04-08,
    CUS-07 VEN-07-05 y CUS-08 VEN-08-06, con el código E-NN02.
51. **Contador de caracteres** (CUS-07 paso 7, CUS-08 paso 10). Cuenta el texto sin espacios al
    principio ni al final, igual que la validación de 20 a 500 caracteres.

### Iteración 4 (CUS-09 a CUS-11)

52. **Superficie declarada de una parcela agregada a mano** (acordado). CUS-09 dice que queda en blanco,
    pero parcela_inspeccion.superficie_declarada_ha es NOT NULL. Se guarda 0: la entidad no declaró esa
    parcela. En PNT-09-01 se ve en blanco y en el acta «Dif. %» sale «n/a», como dice VR-05 de CUS-10.
53. **Tolerancia del acta** (acordado, cambio C12 de la base v1.5). Nuevo parámetro TOL_AJUSTE_PCT = 10 %,
    modificable en CUS-28; TOL_AJUSTE_MAYOR_PCT (20 %) ya existía. TAM_MAX_ARCHIVO_MB de CUS-10 es el
    MAX_MB_ADJUNTO de la base.
54. **Superficies que se inspeccionan y ajustan** (acordado). Las de la categoría del parte: vacuno, sus
    cultivos; porcino y avícola, sus siembras (yuca, boniato, maíz, soya); ganado menor, los bancos de
    proteína y de forraje; fuerza laboral, el incremento de hectáreas agrícolas (`SuperficiesParte`). La
    lista «Cultivo/uso» de una parcela agregada a mano es la de esa categoría (la de la especificación es la
    de vacuno). Se proponen las superficies mayores que 0, una parcela por cultivo.
55. **Histórico del valor declarado** (CUS-11, VR-03). En los renglones se guarda en
    superficie_original_ha la primera vez que se ajustan; en todas las categorías queda además en las
    parcelas del acta (declarada y medida) y en la orden (justificación, usuario y fecha del ajuste). Un
    cultivo medido que el parte no tenía se agrega con superficie original 0.
56. **Consistencia al ajustar** (CUS-11, VR-04, incluye CUS-12). V-A compara la suma de las superficies
    por cultivo después del ajuste con el total del parte, que es el total anterior más la diferencia de
    cada parcela; no coinciden si el acta reemplaza un cultivo sin haber medido todo lo declarado. Se
    comprueban también las restricciones del detalle que el ajuste puede romper (bancos locales usados en
    ganado menor; hectáreas o instalaciones en fuerza laboral). Si hay discrepancias no se guarda nada.
57. **Lugar propuesto** (6.05). La base no guarda la dirección de la entidad: se propone «nombre,
    municipio», editable.
58. **Orden que ya no está «Programada»** al reprogramarla o anularla desde PNT-09-02 (cambio
    concurrente): se informa con VEN-10-06 y MSG-10-22, que describen exactamente ese caso; CUS-09 no
    tiene una ventana propia para él.
59. **Fecha de la orden** (CUS-10, VR-01 y PNT-10-01). Es la fecha en que se emitió la orden
    (programada_en), no la fecha programada.
60. **Estado «Reprogramada».** Es el valor de la base para «Anulada por reprogramación»; el filtro
    «Anulada» de PNT-09-02 incluye las dos.
61. **Botones de PNT-09-02.** «Registrar acta», «Reprogramar» y «Anular inspección» se habilitan con una
    orden «Programada» elegida (paso 46), como la decisión 49; MSG-09-15 queda como comprobación.
62. **Cancelar en PNT-09-01** vuelve a PNT-02-02 con el parte todavía reservado por CUS-02 (la reserva es
    la de esa pantalla); se libera al salir de ella, al programar o si el parte ya no está disponible.
63. **Acta firmada** (2.08). Un solo archivo PDF, JPG o PNG; se guarda como adjunto de la orden y
    DOC-10-01 lo cita como anexo con su nombre y su huella (el generador propio no incrusta otros PDF). El
    error de archivo se muestra bajo 2.08 (CA-06 indica la pantalla, no una ventana).
64. **Documentos de la inspección.** DOC-09-01, DOC-10-01 y DOC-10-02 se guardan asociados a la orden,
    que pertenece al parte. Datos (las maquetas son figuras): DOC-09-01, los siete de C09.8; DOC-10-01,
    1) acta y fecha, 2) orden y parte, 3) mediciones, 4) resultado, 5) representante y firma,
    6) declaración del Especialista, 7) anexo; DOC-10-02, 1) constancia y fecha, 2) acta y orden,
    3) parte y entidad, 4) representante, 5) constancia de oficio, 6) Especialista.
65. **Reserva del acta** (CUS-11, paso 11). Mismo mecanismo que la decisión 27, clase
    `ReservaDAO.ACTA_EN_AJUSTE`; si otro especialista la tiene abierta se informa con VEN-11-05 y el estado
    «Pendiente de ajuste, en trámite por otro especialista». CUS-10 no reserva la orden: VR-09 se comprueba
    con la fila bloqueada al guardar.
66. **MSG-10-20** usa dos veces {número} (constancia y parte); se reemplazan en ese orden.
67. **Caminos sin botón en la especificación.** «Nueva inspección» en PNT-09-02 y la oferta de ajuste al
    final de CUS-10 no tienen botón en los diccionarios de campos (VEN-10-02 y VEN-10-03 solo ofrecen
    descargar y aceptar); no se programan.

### Iteración 5 (CUS-12 consolidado y CUS-13 a CUS-19)

68. **Parámetros de los balances** (cambio C13 de la base v1.6). Las fórmulas F-01 a F-08 y CUS-15/16 usan
    valores que la base no tenía: peso vivo medio por categoría animal (F-01), normas kg/UGM/día del período
    base (16 vacuno, 29 menor, de la presentación), rendimientos de residuos (168,9) y piensos (114,9) de la
    presentación, rendimientos de yuca, boniato, maíz y soya, ANIO_META (2030), DIAS_MAX_CONVOCATORIA (90) y
    PLAZO_DICTAMEN_H (48). Los pesos medios y los rendimientos de las siembras son valores propuestos,
    modificables en CUS-28.
69. **Período base** (PNT-14-01). «Promedio 5 años ant.» (3.03): los partes del año de inicio y los cuatro
    siguientes, sin pasar del año actual ni llegar al año meta. El valor base de cada indicador es la suma,
    entre entidades, del promedio de los partes incluidos de cada entidad.
70. **CUS-13 dentro de PNT-14-03.** PNT-13-01 y PNT-13-02 muestran lo mismo que la tabla elegida en 3.01;
    se presenta una sola vez. Los avisos de redondeo (MSG-13-05) y las normas (MSG-14-12) van en la pantalla.
71. **Indicadores de las tablas.** Tablas 1 y 2: UGM, alimento total, los 5 renglones de la matriz,
    superficie y valor; base con la norma del período base y las UGM de los partes; meta con 4.01/4.02 y
    4.03 (por defecto, las UGM base). Tablas 3 y 4: hectáreas y toneladas por cultivo, total y valor; base
    con el rendimiento declarado (o la producción declarada), meta con RENDIMIENTO_*. Tabla 5: plantilla
    declarada (base) y F-08 sobre las hectáreas meta de las Tablas 1 a 4. % según F-07: índice en Tablas 1,
    2 y obreros; (meta − base) ÷ meta en las demás. informe_balance guarda dos filas por indicador: la meta
    con su % y «… (base)».
72. **Estados del informe.** CUS-14 lo deja «Cerrado» (es el «informe borrador» que CUS-15 somete al CTA);
    CUS-16 Favorable → «Avalado», No favorable → «Borrador» (se ajusta en CUS-14 y conserva su IPP);
    CUS-18 → «Remitido»; CUS-19: todas las evaluaciones «Aprobado» → «Aprobado», alguna con otro resultado
    → «En ajuste». Solo el «Borrador» se edita; los demás se abren en consulta.
73. **Documentos reemitidos** (cambio C14). documento_generado guarda versiones: regenerar DOC-17-01
    (VR-03, «sustituye el contenido») o cerrar de nuevo un informe tras un No favorable guarda la versión
    siguiente con el mismo número; se descarga la última y las anteriores se conservan.
74. **Cobertura** (2.02). Las categorías que corresponden a una entidad son aquellas en las que alguna vez
    registró un parte.
75. **V-F consolidado.** Si quedan partes del período sin verificar (Recibido, Objetado o En inspección) en
    una categoría con partes incluidos, el consolidado no se supera (MSG-12-11). V-A compara la suma que hace
    el sistema parte a parte con el total por concepto que calcula la base; CUS-17 VR-02 usa la misma regla.
76. **Organismos que evalúan** (19.02). La evaluación se guarda en la remisión (informe_remision); se
    ofrecen los destinatarios del informe que aún no lo evaluaron, no la lista fija de 4 organismos.
77. **Anulación de la convocatoria.** La base guarda el motivo; el usuario y la fecha quedan en la traza
    general. VEN-15-07 no tiene mensaje en el catálogo: su texto es el de la tabla C15.5.
78. **Rangos fijos** (constantes de la especificación, no parámetros): palabras de PNT-14-04/05, quórum 3,
    5 archivos de 10 MB en CUS-16 y CUS-19.
79. **Menú.** Se añade «Convocatorias registradas del CTA» para PNT-15-02 (C15.2 la da como opción de menú).
80. **Generadores propios de DOCX y XLSX** (`Docx`, `Xlsx`), como el de PDF: no se añaden bibliotecas.
    DOC-14-02 lleva las fórmulas de diferencia y % de F-07.

