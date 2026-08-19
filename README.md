# SmartFactory Simulator

Simulador en tiempo real de una pequena fabrica automatizada. Incluye una linea de cinco estaciones, un robot industrial, fallas aleatorias y manuales, estadisticas de produccion, OEE simplificado, persistencia H2 y un dashboard web responsive.

## Linea de produccion

```text
RAW MATERIAL
     |
     v
    CNC
     |
     v
   ROBOT
     |
     v
 INSPECTION
     |
     v
 PACKAGING
```

## Arquitectura

```text
Browser (HTML/CSS/JS)
          |
          v
REST Controllers -> DTOs
          |
          v
FactorySimulationService <- Scheduled tick / RandomProvider
          |
          +-> Runtime state: stations, queues and work in progress
          |
          +-> Spring Data JPA -> H2 file database
```

Paquetes principales:

| Paquete | Responsabilidad |
|---|---|
| `controller` | API REST, sin logica de simulacion |
| `service` | Ciclo de vida, pipeline, metricas y persistencia |
| `simulation` | Estado de estacion y abstraccion de aleatoriedad |
| `model` | Enums, piezas y entidades JPA |
| `repository` | Repositorios Spring Data JPA |
| `dto` | Contratos JSON inmutables |
| `exception` | Errores HTTP controlados |

El estado operativo vive en memoria porque cambia cada segundo y representa la fabrica activa. H2 persiste los datos historicos que tienen valor despues del instante actual:

- `factory_events`: trazabilidad cronologica de operaciones y alarmas.
- `factory_failures`: tipo, estacion, fecha y origen manual/automatico de cada falla.
- `production_snapshots`: contadores acumulados al completar/rechazar piezas y al detener la fabrica.

La base se crea en `./data/smartfactory.mv.db`. `RESET` elimina el historial de la simulacion y registra un nuevo evento de reset. La consola H2 esta disponible en `/h2-console` con JDBC URL `jdbc:h2:file:./data/smartfactory`, usuario `sa` y password vacio.

## Simulacion

Un scheduler ejecuta un tick cada segundo. Las estaciones tienen colas intermedias y una pieza solo avanza cuando termina el ciclo de su estacion:

| Estacion | Ciclo nominal | Funcion |
|---|---:|---|
| Raw Material Feeder | 2 s | Crea y alimenta piezas |
| CNC Machine | 4 s | Mecanizado |
| Industrial Robot R-01 | 2 s | Carga y descarga |
| Vision Inspection | 2 s | Acepta o rechaza |
| Packaging Cell | 2 s | Completa piezas buenas |

La probabilidad de falla automatica es `0.8%` por tick de fabrica, aproximadamente una cada dos minutos en promedio. Una inspeccion rechaza una pieza con probabilidad de `8%`. Las fallas pausan solo la estacion afectada y siguen la recuperacion `ERROR -> MAINTENANCE -> RUNNING` en 6 a 10 ticks.

Los tipos de falla son sensor bloqueado, sobretemperatura, parada de robot, falta de material y mantenimiento requerido. `INJECT FAILURE` usa el mismo mecanismo, pero marca la falla como manual.

El OEE simplificado se calcula como:

```text
OEE = Availability x Performance x Quality
```

`Availability` descuenta ticks con estaciones en error o mantenimiento, `Performance` compara la salida con el ciclo ideal del alimentador y `Quality` usa piezas buenas sobre piezas terminadas.

## API REST

| Metodo | Endpoint | Descripcion |
|---|---|---|
| `GET` | `/api/factory/status` | Estado general, uptime y WIP |
| `POST` | `/api/factory/start` | Inicia o reanuda la fabrica |
| `POST` | `/api/factory/stop` | Detiene la fabrica y guarda snapshot |
| `POST` | `/api/factory/reset` | Detiene y limpia estado e historial |
| `POST` | `/api/factory/failure` | Inyecta una falla; requiere fabrica activa |
| `GET` | `/api/machines` | Estado y contadores de las cinco estaciones |
| `GET` | `/api/robot` | Telemetria especifica del robot |
| `GET` | `/api/events?limit=50` | Eventos recientes, maximo 200 |
| `GET` | `/api/production/stats` | Produccion, tasa, calidad, fallas y OEE |

Ejemplo:

```bash
curl -X POST http://localhost:8080/api/factory/start
curl http://localhost:8080/api/production/stats
curl -X POST http://localhost:8080/api/factory/failure
curl -X POST http://localhost:8080/api/factory/stop
```

Una falla solicitada con la fabrica detenida responde `409 Conflict`.

## Ejecucion local

Requisitos: Java 21 y Maven 3.9 o superior.

```bash
mvn spring-boot:run
```

Abrir `http://localhost:8080`. Tambien se puede generar y ejecutar el JAR:

```bash
mvn clean package
java -jar target/smart-factory-simulator-1.0.0.jar
```

## Tests

```bash
mvn test
```

Las pruebas unitarias usan JUnit 5 y Mockito para controlar la aleatoriedad y aislar JPA. Las pruebas de integracion levantan el contexto Spring con MockMvc y H2 en memoria. Se cubren inicio, parada, pieza buena, rechazo, falla automatica, estadisticas/OEE, error de negocio y endpoints/dashboard.

## Docker

El Dockerfile realiza un build multi-stage y ejecuta la aplicacion con un usuario sin privilegios.

```bash
docker build -t smart-factory-simulator .
docker run --name smart-factory-simulator -p 8080:8080 \
  -v smart-factory-data:/app/data smart-factory-simulator
```

Para detenerlo sin eliminar datos:

```bash
docker stop smart-factory-simulator
```

Docker no estaba disponible en el entorno donde se desarrollo el proyecto, por lo que el Dockerfile fue creado pero no se pudo construir localmente.

## Decisiones de diseno

- Los controllers son delgados y nunca modifican el estado directamente.
- Los metodos del servicio que leen o mutan el runtime estan sincronizados para evitar carreras entre HTTP y scheduler.
- `RandomProvider` permite pruebas deterministas sin acoplar el dominio a `ThreadLocalRandom`.
- Los DTOs evitan exponer entidades JPA o estructuras mutables internas.
- Las estaciones conservan la pieza actual durante una falla y continuan el ciclo al recuperarse.
- Las acciones start/stop son idempotentes; inyectar una falla con la fabrica detenida es un error explicito.
- El frontend usa polling de un segundo. Para una sola celda evita la complejidad de WebSocket sin perder sensacion de tiempo real.
