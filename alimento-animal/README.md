# Programa Alimento Animal — aplicación de escritorio

Aplicación Java Swing para el Grupo de Trabajo del Programa Alimento Animal (Delegación Provincial de la
Agricultura, Pinar del Río). Se ejecuta en cada PC de la red local y se conecta a un servidor PostgreSQL
de esa red; los usuarios entran con su cuenta del Directorio Activo de la empresa.

**Iteración 1:** autenticación (CUS-32, CUS-33), entidades productivas (CUS-20 a CUS-25), parámetros
normativos y calendario de días no hábiles (CUS-26 a CUS-31).

**Iteración 2:** registrar parte primario (CUS-01) con su comprobante PDF, verificar parte (CUS-02) con
su constancia PDF y validar datos en el ámbito parte (CUS-12).

**Iteración 3:** objeciones. Solicitar rectificación (CUS-03, desde la verificación) con su notificación
PDF, registrar la rectificación recibida (CUS-04) con su acuse PDF y controlar las objeciones vencidas
(CUS-05): consultarlas (CUS-06), registrar el incumplimiento (CUS-07) con su aviso PDF y conceder
prórroga (CUS-08).

**Iteración 4:** inspección técnica. Programar, reprogramar o anular la inspección (CUS-09, desde la
verificación) con su orden PDF, registrar el acta (CUS-10) con el acta y la constancia de negativa de firma
en PDF, y ajustar el parte según el acta (CUS-11).

**Iteración 5:** informe provincial. Elaborar el informe (CUS-14) con la validación consolidada (CUS-12)
y los balances técnicos (CUS-13), con el informe en Word y PDF y las tablas en Excel; convocar al CTA
(CUS-15) y registrar su dictamen (CUS-16); generar el informe oficial (CUS-17); registrar su remisión
(CUS-18) y la evaluación de los organismos superiores (CUS-19). Con esta iteración están programados todos
los casos de uso.

## Requisitos

- Java 17 o superior (JDK para compilar).
- Maven (incluido en NetBeans; en VS Code con el «Extension Pack for Java»).
- PostgreSQL 15 o superior con la base creada con `01_esquema_bd.sql` versión 1.6.

## Preparar la base de datos

```
createdb alimento_animal
psql -d alimento_animal -f bd/01_esquema_bd.sql
psql -d alimento_animal -f bd/03_pruebas_bd.sql   # opcional: comprueba restricciones y triggers
```

## Configurar

Copie `config.properties.ejemplo` como `config.properties` en la carpeta desde la que ejecutará la
aplicación y complete el servidor de la base de datos y el del Directorio Activo. Para probar sin un
servidor de dominio, ponga `da.modo=SIMULADO`: las cuentas de prueba están en el mismo archivo
(por ejemplo `coordinador1` / `clave` o `especialista1` / `clave`). Si la Delegación entrega la imagen
del logotipo del MINAG, ponga su ruta en `documentos.logo` para que salga en los documentos PDF.

## Compilar y ejecutar

```
mvn package
java -jar target/alimento-animal-1.0-final-jar-with-dependencies.jar
```

En NetBeans: *Abrir proyecto* y elegir esta carpeta (es un proyecto Maven); *Ejecutar* usa la clase
`alimentoanimal.App`. En VS Code: abrir la carpeta y ejecutar `App.java`.

## Organización del código

Las capas siguen las clases de análisis de RUP:

| Paquete | Capa | Qué contiene |
|---|---|---|
| `interfaz` | Interfaz | Una clase por pantalla (`PntNNnn…`) y por ventana con campos (`Ven…`). Las ventanas que solo tienen texto y botones usan `Dialogos` (JOptionPane) con el catálogo `mensajes.properties`. |
| `control` | Control | Una clase por caso de uso (`Ctrl…`). Los casos de uso abstractos CUS-05, CUS-20 y CUS-26 son clases abstractas de las que heredan sus especializaciones. Aquí están las reglas de validación (VR). |
| `entidad` | Entidad | Los datos que maneja el sistema (una clase por tabla o vista que se usa). |
| `datos` | Acceso a datos | Una clase por tabla (`…DAO`) con el SQL escrito a mano (JDBC). |
| `documentos` | Interfaz (salida) | Los documentos que genera el sistema (DOC-NN-nn) y los generadores `Pdf`, `Docx` y `Xlsx`, escritos sin bibliotecas. |
| `servicios` | Servicios | El Directorio Activo (LDAP real y simulado para desarrollo). |
| `app` | Aplicación | Arranque, configuración, ventana principal y sesión del usuario. |

`TRAZABILIDAD.md` relaciona cada caso de uso con sus pantallas, ventanas, clases y tablas, y lista las
decisiones tomadas donde los documentos no coinciden.
