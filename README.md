# java-sudoku

Backend Spring Boot para mover la logica principal del Sudoku fuera de React y exponerla como API REST.

## Arquitectura

- `controllers`: API REST para sudokus, partidas, usuarios, calendario, estadisticas, sudoku diario e impresion.
- `services`: reglas de negocio de generacion, validacion, partidas, diario, estadisticas, autenticacion y packs.
- `repositories`: persistencia JPA.
- `models`: entidades y enums del dominio.
- `dto`: contratos de entrada/salida de la API.
- `mappers`: conversion de entidades a respuestas.
- `exceptions`: errores controlados de API.
- `config`: CORS, seguridad JWT y configuracion web.

## Funcionalidades implementadas

- Generacion de tableros completos por backtracking para subcuadriculas 2, 3 y 4.
- Ocultacion por dificultad: `EASY`, `MEDIUM`, `HARD`, `EXPERT`.
- Creacion, recuperacion, pausa, reanudacion y finalizacion de partidas.
- Validacion de celdas sin mutar la partida.
- Insercion/borrado de valores y registro de movimientos.
- Conteo de errores y derrota por limite configurado.
- Modo normal y modo cuenta atras con derrota automatica al agotar tiempo.
- Notas/candidatos por celda.
- Pistas.
- Resultados idempotentes para evitar duplicados.
- Usuarios creados por quien administra y entrada (con nombre de usuario o correo), contrasenas BCrypt y JWT firmado.
- Sesiones de un ano por dispositivo que se pueden ver y cerrar. Cambiar la contrasena cierra las demas.
- Administracion: ver y crear cuentas, y cambiar el usuario o la contrasena de otra persona.
- Limite de intentos de entrada: 10 por cuenta y 50 por direccion cada 5 minutos.
- Cada partida con usuario solo responde a ese usuario. Las de invitado no piden cuenta.
- Endpoints autenticados `me` para sesion, estadisticas, calendario y partidas propias.
- Estadisticas globales, por dificultad y por tamano.
- Calendario mensual con partidas completadas, pendientes y sudoku diario completado.
- Sudoku diario unico por fecha y compartido por todos los usuarios.
- Packs imprimibles de sudokus con soluciones opcionales.

## Endpoints principales

- `POST /api/auth/register` (solo la primera cuenta, que administra)
- `POST /api/auth/login`
- `POST /api/auth/logout`
- `GET /api/auth/me`
- `PATCH /api/auth/me/profile`
- `PATCH /api/auth/me/password`
- `GET /api/auth/sessions`
- `DELETE /api/auth/sessions` (cierra las demas)
- `DELETE /api/auth/sessions/{id}`
- `GET /api/admin/users`
- `PUT /api/admin/users/{id}/access`
- `POST /api/sudokus/generate`
- `POST /api/games`
- `GET /api/games/{id}`
- `PATCH /api/games/{id}/cell`
- `PATCH /api/games/{id}/notes`
- `POST /api/games/{id}/validate`
- `POST /api/games/{id}/hint`
- `POST /api/games/{id}/pause`
- `POST /api/games/{id}/resume`
- `POST /api/games/{id}/finish`
- `POST /api/users` (solo administracion)
- `GET /api/users/me/stats`
- `GET /api/users/me/calendar?year=&month=`
- `GET /api/users/me/games`
- `GET /api/users/{id}/stats` (solo la propia cuenta, igual que las dos siguientes)
- `GET /api/users/{id}/calendar?year=&month=`
- `GET /api/users/{id}/games`
- `GET /api/daily-sudoku/today`
- `GET /api/daily-sudoku/{date}`
- `POST /api/daily-sudoku/{date}/start`
- `GET /api/daily-sudoku/{date}/result`
- `POST /api/print/sudokus`

## Desarrollo

```bash
mvn.cmd test
mvn.cmd spring-boot:run
```

La API usa PostgreSQL (por defecto `localhost:5432/sudoku`) y se expone en `http://localhost:8080/api`. H2 solo se usa en las pruebas.

Para arrancar hace falta `APP_JWT_SECRET`, un valor privado de al menos 32 caracteres. La cuenta mas antigua administra si no hay otra que lo haga.

Ramas: el dia a dia va en `develop`. Solo `master` publica imagen, `latest` y version (la de `pom.xml`).

## Docker

Construir imagen local:

```bash
docker build -t ghcr.io/lauraschoerken/java-sudoku:latest .
```

Publicar en GitHub Container Registry:

```bash
docker login ghcr.io
docker push ghcr.io/lauraschoerken/java-sudoku:latest
```

Variables principales para contenedor:

- `SPRING_DATASOURCE_URL`
- `SPRING_DATASOURCE_USERNAME`
- `SPRING_DATASOURCE_PASSWORD`
- `SPRING_JPA_HIBERNATE_DDL_AUTO`
- `APP_JWT_SECRET` (obligatoria)
- `APP_JWT_EXPIRATION_MINUTES` (por defecto, un ano)
- `APP_CORS_ALLOWED_ORIGINS_0`
