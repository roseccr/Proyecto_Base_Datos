# Sistema de Gestión de Biblioteca (Java + Swing + PostgreSQL)

Aplicación de escritorio desarrollada en **Java (Swing)** con **Gradle** en IntelliJ IDEA y **PostgreSQL** mediante **JDBC**, diseñada para gestionar el catálogo de libros, préstamos, devoluciones, multas e informes con control transaccional e integridad de datos.

## Estructura del repositorio
- `src/` — Código fuente de la aplicación Java/Swing (E08).
- `scripts/` — Scripts de esquema, datos semilla y pruebas de integridad/transacciones (`03_test.sql` - E07).
- `docs/` — Documentación del proyecto, modelo/esquema, evidencias de pruebas funcionales (E10).
- `informes` — Capturas de pantalla de los tres informes (E11).
- `build.gradle` — Configuración de dependencias (incluyendo el driver JDBC de PostgreSQL).

## Requisitos previos
- **JDK** instalado y configurado en IntelliJ IDEA.
- **PostgreSQL** en ejecución y una base de datos creada para el proyecto.
- **Driver JDBC de PostgreSQL** disponible en las dependencias de Gradle.

## Configuración y ejecución
1. **Base de datos:** Ejecuta en orden los scripts SQL de creación de tablas, datos iniciales y pruebas en PostgreSQL.
2. **Conexión JDBC:** Configura la URL, usuario y contraseña de PostgreSQL en tu clase/configuración de conexión (evitando dejar contraseñas reales fijas si el repo es compartido o público).
3. **Aplicación:** Abre el proyecto en IntelliJ IDEA, sincroniza Gradle y ejecuta la clase principal (`main`).

## Funcionalidades e informes principales
- Gestión de libros y disponibilidad de ejemplares.
- Registro transaccional de préstamos (`COMMIT` / `ROLLBACK`) y validación de estado de usuario.
- Devoluciones, control de multas y generación de informes (E11).
