# MediSalud — Sistema de Agendamiento de Citas Médicas

API REST para registro de médicos y pacientes, reserva, cancelación, reprogramación y consulta de citas médicas con control de disponibilidad por franjas de 30 minutos y penalizaciones por cancelación tardía.

## Requisitos

- Docker y Docker Compose instalados

## Ejecución

Crea un archivo `docker-compose.yaml` con el siguiente contenido:

```yaml
services:
  db:
    image: postgres:18
    container_name: postgres-medical-salud
    environment:
      POSTGRES_DB: ${POSTGRES_DB:-medisalud}
      POSTGRES_USER: ${POSTGRES_USER:-root}
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-sasa1234}
    ports:
      - "${POSTGRES_PORT:-5432}:5432"
    volumes:
      - pgdata:/var/lib/postgresql
    healthcheck:
      test:
        [
          "CMD-SHELL",
          "pg_isready -U ${POSTGRES_USER:-root} -d ${POSTGRES_DB:-medisalud}"
        ]
      interval: 5s
      timeout: 5s
      retries: 10
      start_period: 15s

  app:
    image: docker.io/aalesrs14/medisalud:v1
    container_name: app-medical-salud
    ports:
      - "${APP_PORT:-8080}:8080"
    environment:
      SPRING_PROFILES_ACTIVE: ${SPRING_PROFILES_ACTIVE:-docker}
      DB_HOST: ${DB_HOST:-db}
      DB_PORT: ${DB_PORT:-5432}
      DB_NAME: ${POSTGRES_DB:-medisalud}
      DB_USER: ${POSTGRES_USER:-root}
      DB_PASSWORD: ${POSTGRES_PASSWORD:-sasa1234}
    depends_on:
      db:
        condition: service_healthy
    restart: on-failure

volumes:
  pgdata:
```

Luego ejecuta:

```bash
docker compose up
```

La aplicación quedará disponible en `http://localhost:8080`.

Las variables de entorno tienen valores por defecto, pero puedes sobreescribirlas creando un archivo `.env` en la misma carpeta:

```env
POSTGRES_DB=medisalud
POSTGRES_USER=root
POSTGRES_PASSWORD=sasa1234
POSTGRES_PORT=5432
APP_PORT=8080
```

## Documentación de la API

Toda la información de los endpoints, parámetros, ejemplos de request/response y códigos de error está disponible en Swagger UI una vez la aplicacion este en ejecucion:

```
http://localhost:8080/swagger-ui.html
```