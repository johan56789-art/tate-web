# tate-web

Aplicación web desarrollada con **Java / Spring Boot** y **PostgreSQL** (`tate_db`), configurada bajo el contexto `/tate-modern` y el puerto `8081`.

## Arquitectura y módulos principales
- **Controladores:** `com.tate.web.controller` (`TateController`)
- **Modelos:** `com.tate.web.model` (`Bitacora`, `ItemTate`, `Transaccion`, `Usuario`)
- **Repositorios:** `com.tate.web.repository`
- **Servicios:** `com.tate.web.service` (`AuthService`, `BitacoraService`, `CatalogoService`, `TransaccionService`, `UsuarioService`)
- **Base de datos:** Script inicial en `database/tate_db.sql`

## Requisitos y ejecución local
1. Contar con una versión compatible de Java y **PostgreSQL** con la base de datos `tate_db` creada.
2. Revisar `src/main/resources/application.properties` (`server.port=8081`, `server.servlet.context-path=/tate-modern` y credenciales de conexión a PostgreSQL).
3. Ejecutar `TateWebApplication.java` desde Eclipse IDE o iniciar con Maven (`mvn spring-boot:run`).
4. Abrir en el navegador `http://localhost:8081/tate-modern/`.
