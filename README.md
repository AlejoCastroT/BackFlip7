# BackFlip7

Backend Spring Boot para el juego BackFlip7.

Usa H2 en memoria como base de datos, asi que los datos se reinician cuando detienes la aplicacion.

## Scripts e instrucciones

### Levantar la aplicacion

```bash
mvn spring-boot:run
```

### Ejecutar pruebas

```bash
mvn test
```

### Generar el reporte de cobertura

```bash
mvn verify
```

El reporte HTML queda en `target/jacoco-report/index.html`.

### Abrir H2 Console

Con la aplicacion corriendo, abre:

```text
http://localhost:8080/h2-console
```

Usa estos datos:

- `JDBC URL`: `jdbc:h2:mem:flip7db`
- `User Name`: `sa`
- `Password`: vacio
- `Driver Class`: `org.h2.Driver`

## cURL de endpoints

### 1. Crear partida

```bash
curl.exe -X POST "http://localhost:8080/api/games" ^
  -H "Content-Type: application/json" ^
  -d "{\"playerNames\":[\"Alice\",\"Bob\",\"Charlie\",\"Diana\"]}"
```

### 2. Ver el estado de una partida

Reemplaza `GAME_ID` por el id que devuelve `POST /api/games`.

```bash
curl.exe -X GET "http://localhost:8080/api/games/GAME_ID"
```

### 3. Hacer una accion de juego

`action` puede ser `HIT`, `STAND` o `APPLY_ACTION`.

```bash
curl.exe -X POST "http://localhost:8080/api/games/GAME_ID/action" ^
  -H "Content-Type: application/json" ^
  -d "{\"playerId\":\"PLAYER_ID\",\"action\":\"HIT\"}"
```

Si la accion es `APPLY_ACTION`, agrega `targetId`:

```bash
curl.exe -X POST "http://localhost:8080/api/games/GAME_ID/action" ^
  -H "Content-Type: application/json" ^
  -d "{\"playerId\":\"PLAYER_ID\",\"action\":\"APPLY_ACTION\",\"targetId\":\"TARGET_ID\"}"
```

### 4. Forzar victoria

```bash
curl.exe -X POST "http://localhost:8080/api/games/GAME_ID/force-win"
```

### 5. Iniciar la siguiente ronda

```bash
curl.exe -X POST "http://localhost:8080/api/games/GAME_ID/next-round"
```

## Archivo de apoyo

Tambien tienes ejemplos adicionales en `requests.http`.
