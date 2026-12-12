# Sistema de gestión para comedores populares de Huancayo

Aplicación web con **impacto social** para que los comedores populares registren beneficiarios, raciones e insumos,
protegiendo los datos con la triada **CID** (Confidencialidad, Integridad, Disponibilidad).

Proyecto final del curso **Programación Web** (Universidad Continental). Trabajo individual.
Licencia: MIT (ver `LICENSE`).

## Tecnologías

| Capa | Tecnología |
|---|---|
| Backend | Java 21, Spring Boot 4.1.2 (Spring MVC, Spring Data JPA, Bean Validation, Actuator) |
| Seguridad | Spring Security (sesión + CSRF + roles), BCrypt, AES-256-GCM, HMAC-SHA-256 |
| Base de datos | MySQL 8.4 en Docker |
| Frontend | HTML, CSS, JavaScript, Bootstrap 5.3.3 (incluido localmente en `static/assets/vendor`) |
| Despliegue | Docker / Docker Compose |

## Cómo ejecutarlo (paso a paso)

**Requisitos:** Java 21, Docker Desktop. (No hace falta instalar Maven: se usa `mvnw`.)

1. **Crear tu archivo de configuración `.env`** (una sola vez; no se sube a Git)
   ```powershell
   copy .env.example .env
   ```
   El `.env` trae claves de **laboratorio** (base de datos y administrador `admin` / `Comedores#Admin2026`).
   Cámbialas si vas a usar datos reales. La aplicación y Docker leen este mismo archivo.

2. **Encender MySQL** (queda en el puerto **3307** de tu PC, para no chocar con otro MySQL en el 3306)
   ```powershell
   docker compose up -d
   ```
   Espera ~30 segundos hasta que `docker ps` muestre `comedores-mysql` como *healthy*.

3. **Arrancar la aplicación**
   ```powershell
   .\mvnw spring-boot:run
   ```
   Espera la línea `Started ComedoresApplication`. Si el puerto 8080 está ocupado, cierra la otra aplicación
   o usa `.\mvnw spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"`.

4. Abrir **http://localhost:8080** → *Ingresar* con `admin` y la clave de `APP_ADMIN_PASSWORD` de tu `.env`.
   Si dejaste esa variable vacía, la clave se genera al azar y se muestra **una sola vez** en la consola
   (recuadro `CUENTA DE ADMINISTRADOR CREADA`).

5. **Apagar:** `Ctrl + C` en la terminal y `docker compose down` (los datos se conservan en el volumen `mysql_data`;
   `docker compose down -v` los borra y vuelve a crear el administrador y los datos de prueba).

**Datos de prueba:** al primer arranque se crean 3 comedores de prueba (Huancayo, El Tambo y Chilca, direcciones
referenciales) y 5 insumos por comedor. No se crean personas. Pon `APP_DEMO_DATOS=false` para no crearlos.

### Ejecutar todo en contenedores
```powershell
copy .env.example .env        # si aún no lo hiciste
docker compose --profile app up -d --build
```

## Flujo de uso (qué probar)

1. Un responsable entra a **Registrarme** y crea su cuenta → queda **PENDIENTE**.
2. El **administrador** entra a *Usuarios* → **Aprobar** → le asigna el comedor.
3. El responsable ingresa, registra **beneficiarios** (con consentimiento), **raciones** e **insumos**.
4. El administrador revisa la **Auditoría** y pulsa **Verificar integridad**.

## Roles y permisos

| Acción | ADMIN | RESPONSABLE | CONSULTA |
|---|:-:|:-:|:-:|
| Ver comedores, beneficiarios, raciones, insumos | todos | **solo su comedor** | todos |
| Crear / editar / eliminar beneficiarios, raciones, insumos | sí | solo su comedor | no |
| Crear / editar / eliminar comedores | sí | no | no |
| Aprobar, editar, desbloquear usuarios; restablecer claves | sí | no | no |
| Ver auditoría y verificar su integridad | sí | no | no |

## API REST

| Método y ruta | Descripción | Acceso |
|---|---|---|
| `GET /api/auth/csrf` | Entrega la cookie del token CSRF | público |
| `POST /api/auth/registro` | Autoregistro (queda pendiente) | público |
| `POST /api/auth/login` · `POST /api/auth/logout` | Iniciar / cerrar sesión (Spring Security) | público / sesión |
| `GET /api/auth/yo` · `POST /api/auth/cambiar-password` | Mi perfil · cambiar contraseña | sesión |
| `GET/POST /api/comedores` · `GET/PUT/DELETE /api/comedores/{id}` | CRUD de comedores | lectura: todos · escritura: ADMIN |
| `GET/POST /api/beneficiarios` · `GET/PUT/DELETE /api/beneficiarios/{id}` | CRUD de beneficiarios (paginado, búsqueda `texto`) | por rol y comedor |
| `GET/POST /api/raciones` · `DELETE /api/raciones/{id}` | Raciones por fecha · registrar · anular | por rol y comedor |
| `GET/POST /api/insumos` · `GET/PUT/DELETE /api/insumos/{id}` | CRUD de insumos | por rol y comedor |
| `GET /api/reportes/resumen` | Indicadores del panel | sesión |
| `/api/admin/usuarios…` | Administración de usuarios | ADMIN |
| `GET /api/admin/auditoria` · `/verificar` | Bitácora y verificación de la cadena | ADMIN |
| `GET /actuator/health` | Estado del servicio (sin detalles) | público |

## Medidas de seguridad (resumen por pilar CID)

**Confidencialidad**
- Contraseñas con **BCrypt (costo 12)**; política: 10–72 caracteres, mayúscula, minúscula, número, sin el usuario ni claves comunes.
- **DNI cifrado con AES-256-GCM**; solo se muestra enmascarado (`*****678`). Búsqueda y duplicados con **HMAC-SHA-256**.
- **Control de acceso por rol y por objeto**: un responsable no puede ver ni tocar datos de otro comedor (OWASP A01).
- Sesión con cookie `HttpOnly` + `SameSite=Strict`, **protección CSRF**, cabeceras `Content-Security-Policy`, `X-Frame-Options`, `Referrer-Policy`.
- Sin secretos en el código: claves por **variables de entorno** (`.env` fuera de Git).
- Mensajes de error genéricos (no revelan si un usuario existe) y respuestas JSON sin trazas internas.
- Consentimiento obligatorio del beneficiario (Ley n.º 29733).

**Integridad**
- Validación de entradas en el servidor (Bean Validation) y en el navegador; el cliente **nunca** decide rol ni estado.
- Restricciones únicas en la base de datos (una ración por persona, tipo y día; DNI único por comedor).
- **Bitácora de auditoría de solo anexar** con **hashes encadenados (SHA-256)**: si se altera o borra un registro, `Verificar integridad` lo detecta. No guarda DNI ni nombres.
- Transacciones (`@Transactional`) y consultas parametrizadas (JPA): sin inyección SQL.
- Frontend sin `innerHTML`: los textos se insertan con `textContent` (sin XSS).

**Disponibilidad**
- **Bloqueo temporal** tras 5 intentos fallidos y **límite de peticiones** por IP en login y registro.
- `restart: unless-stopped`, *healthchecks* de Docker, `/actuator/health`, cierre ordenado (*graceful shutdown*).
- **Copias de seguridad** con rotación (`scripts/backup.ps1`, `scripts/backup.sh`) y restauración.
- Bootstrap incluido localmente: no depende de un CDN externo.
- Contenedor ejecutado con usuario sin privilegios; MySQL expuesto solo en `127.0.0.1`.

## Pruebas

```powershell
.\mvnw test                                   # pruebas unitarias (cifrado, hash, límites, contraseñas, control de acceso)
powershell -ExecutionPolicy Bypass -File scripts\pruebas_seguridad.ps1 -AdminClave "TU-CLAVE"   # con la aplicación encendida
```
La prueba `ComedoresApplicationTests` necesita MySQL encendido.

## Copias de seguridad

```powershell
powershell -ExecutionPolicy Bypass -File scripts\backup.ps1   # crea backups\comedores_AAAA-MM-DD_HHMM.sql
powershell -ExecutionPolicy Bypass -File scripts\restore.ps1 backups\comedores_...sql    # restaura (pide confirmar)
```

## Estructura (arquitectura MVC por capas)

```
src/main/java/com/example/comedores
├── controller/   # C: reciben peticiones HTTP (AuthController, AdminController, ...)
├── service/      # lógica de negocio y reglas (una clase por servicio), @Transactional
├── repository/   # acceso a datos (Spring Data JPA)
├── model/        # M: entidades JPA (Usuario, Comedor, Beneficiario, Racion, Insumo, Auditoria)
├── dto/          # objetos de entrada/salida con validaciones (records)
├── mapper/       # entidad → DTO (nunca expone hashes ni DNI)
├── seguridad/    # SecurityConfig, filtros, cifrado, contexto de acceso, auditoría
├── exception/    # errores de negocio y manejador global
└── config/       # datos iniciales (admin y ejemplos)
src/main/resources/static   # V: vistas HTML + CSS + JS
db/        # script.sql (esquema), seguridad.sql (mínimo privilegio)
scripts/   # respaldo, restauración y pruebas de seguridad
```

## Producción: lista de comprobación

- [ ] `APP_CLAVE_CIFRADO` propia (`openssl rand -base64 32`); **guardar una copia en lugar seguro: sin ella los DNI no se pueden descifrar**.
- [ ] `APP_ADMIN_PASSWORD` definida y cambiada tras el primer ingreso.
- [ ] HTTPS (proxy inverso) y `SESSION_COOKIE_SECURE=true`.
- [ ] Usuario de base de datos con `db/seguridad.sql` y `ddl-auto=validate`.
- [ ] Respaldos programados (Tareas programadas de Windows / `cron`) guardados fuera del servidor.
- [ ] `APP_DEMO_DATOS=false`.

## Créditos y licencias de terceros

Spring Boot, Spring Security, Spring Data, Hibernate (Apache 2.0 / LGPL 2.1), Bootstrap 5.3.3 (MIT),
MySQL Community Server (GPL v2) y MySQL Connector/J (GPL v2 con excepción FOSS), Docker (Apache 2.0).
El texto de la licencia de Bootstrap está en `src/main/resources/static/assets/vendor/BOOTSTRAP-LICENSE.txt`.

## Cambiar las imagenes por fotos reales del comedor
La portada (inicio e ingreso) usa `src/main/resources/static/images/portada.jpg`. Reemplaza ese archivo por una foto de tu
comedor (misma nombre, formato JPG, ideal 1600x900 px y con permiso de las personas que salgan). El sistema la usa sola.
