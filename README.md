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
- Usuarios con registro/login, contrasenas BCrypt y JWT firmado.
- Endpoints autenticados `me` para sesion, estadisticas, calendario y partidas propias.
- Estadisticas globales, por dificultad y por tamano.
- Calendario mensual con partidas completadas, pendientes y sudoku diario completado.
- Sudoku diario unico por fecha y compartido por todos los usuarios.
- Packs imprimibles de sudokus con soluciones opcionales.

## Endpoints principales

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/auth/me`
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
- `POST /api/users`
- `GET /api/users/me/stats`
- `GET /api/users/me/calendar?year=&month=`
- `GET /api/users/me/games`
- `GET /api/users/{id}/stats`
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

La configuracion por defecto usa H2 en memoria y expone la API en `http://localhost:8080/api`.

Para produccion se incluye el driver de PostgreSQL; ajusta `spring.datasource.*` y `app.jwt.secret` mediante variables o perfil externo.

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
- `APP_JWT_SECRET`
- `APP_CORS_ALLOWED_ORIGINS_0`
