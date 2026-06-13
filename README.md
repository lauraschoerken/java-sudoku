# java-sudoku

Backend Spring Boot para mover la logica principal del Sudoku fuera de React.

## Arquitectura

- `controllers`: API REST para sudokus, partidas, usuarios, calendario, estadisticas, sudoku diario e impresion.
- `services`: reglas de negocio de generacion, validacion, partidas, diario, estadisticas y packs.
- `repositories`: persistencia JPA.
- `models`: entidades y enums del dominio.
- `dto`: contratos de entrada/salida de la API.
- `mappers`: conversion de entidades a respuestas.
- `exceptions`: errores controlados de API.
- `config`: CORS y configuracion web.

## Logica migrada en la fase 1

- Generacion de tableros completos por backtracking para subcuadriculas 2, 3 y 4.
- Ocultacion por dificultad: `EASY`, `MEDIUM`, `HARD`, `EXPERT`.
- Creacion y recuperacion de partidas.
- Validacion de celda en backend.
- Insercion/borrado de valores.
- Conteo de errores y derrota por limite configurado.
- Notas por celda.
- Pistas.
- Finalizacion y guardado de resultados.
- Base de usuarios preparada para autenticar mas adelante.
- Registro/login con contrasenas BCrypt y JWT firmado.
- Estadisticas agregadas y calendario mensual.
- Sudoku diario unico por fecha.
- Endpoint preparado para generar packs imprimibles.

## Endpoints principales

- `POST /api/sudokus/generate`
- `POST /api/auth/register`
- `POST /api/auth/login`
- `POST /api/games`
- `GET /api/games/{id}`
- `PATCH /api/games/{id}/cell`
- `PATCH /api/games/{id}/notes`
- `POST /api/games/{id}/hint`
- `POST /api/games/{id}/finish`
- `POST /api/users`
- `GET /api/users/{id}/stats`
- `GET /api/users/{id}/calendar?year=&month=`
- `GET /api/daily-sudoku/today`
- `GET /api/daily-sudoku/{date}`
- `POST /api/daily-sudoku/{date}/start?userId=`
- `GET /api/daily-sudoku/{date}/result?userId=`
- `POST /api/print/sudokus`

## Fases siguientes

1. Sustituir el fallback local de React por llamadas completas cuando todas las pantallas existan.
2. Crear pantallas React para login/registro y asociar partidas al usuario autenticado.
3. Crear paginas React para calendario, estadisticas y sudoku diario.
4. Implementar generacion PDF real para impresion/descarga.
5. Ampliar tests de integracion para partidas, notas, pistas, diario y estadisticas.

## Desarrollo

```bash
mvn.cmd spring-boot:run
```

La configuracion por defecto usa H2 en memoria y expone la API en `http://localhost:8080/api`.
