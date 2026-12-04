# SiloControl · Monitoreo de alimento en silos

App móvil Android (Kotlin + Jetpack Compose) con dos microservicios Spring Boot, para consultar desde terreno el nivel de alimento de los silos de granjas avícolas y ganaderas, registrar movimientos y recibir alertas de reposición.

**Asignatura:** DSY1105 · Desarrollo de Aplicaciones Móviles · Duoc UC, sede Melipilla · **Caso 3** · **Evaluación:** Parcial 4

- **Repositorio:** _pegar aquí la URL de GitHub_
- **Tablero Trello:** _pegar aquí la URL del tablero_

## Integrantes

| Nombre y apellido | Rol en el proyecto |
|---|---|
| _Completar_ | _Completar_ |
| _Completar_ | _Completar_ |

## Funcionalidades

- **Inicio de sesión** contra el microservicio de usuarios (JWT) con 3 perfiles: operario, supervisor y jefatura. La sesión se guarda en el celular.
- **Silos por granja** con porcentaje, estado (Normal / Advertencia / Crítico), filtro por estado y botón para sincronizar.
- **CRUD de silos** (supervisor): crear, editar y eliminar, siempre a través del microservicio.
- **Registro de movimientos** (carga, descarga, consumo) con validaciones y **foto de evidencia** (cámara).
- **Detalle del silo** con gráfico animado del historial y **clima de la granja** (API externa).
- **Alertas** al pasar a nivel crítico: pantalla de alertas + notificación del sistema.
- **Resumen** para supervisor/jefatura: existencias, estados y consumo de 7 días por granja.
- **Funciona sin conexión para consultar:** Room guarda una copia de lo último descargado.

| Perfil | Secciones | Puede |
|---|---|---|
| Operario | Silos | Consultar y registrar movimientos |
| Supervisor | Silos, Alertas, Resumen | Todo lo anterior + crear, editar y eliminar silos |
| Jefatura | Resumen, Silos | Solo consultar |

## Arquitectura

```
App Android (MVVM) ──HTTP+JWT──▶ usuarios-service   :8081  (H2: usuariosdb)
  Pantalla → ViewModel → Repository ──▶ inventario-service :8082 (H2: inventariodb)
                              │
                              └─ Room (caché local)         API externa: Open-Meteo (HTTPS)
```

Detalle y trazabilidad con las rúbricas en [`docs/ARQUITECTURA.md`](docs/ARQUITECTURA.md).

## Endpoints utilizados

### Microservicio `usuarios-service` (puerto 8081)

| Método | Ruta | Descripción |
|---|---|---|
| POST | `/api/auth/login` | Recibe `{email, password}` y devuelve `{token, email, nombre, rol}` (JWT) |

### Microservicio `inventario-service` (puerto 8082) · requiere `Authorization: Bearer <token>`

| Método | Ruta | Rol permitido | Descripción |
|---|---|---|---|
| GET | `/api/granjas` | todos | Lista de granjas con coordenadas |
| GET | `/api/silos` | todos | Lista de silos |
| GET | `/api/silos/{id}` | todos | Un silo |
| POST | `/api/silos` | SUPERVISOR | Crea un silo |
| PUT | `/api/silos/{id}` | SUPERVISOR | Edita granja, código y capacidad |
| DELETE | `/api/silos/{id}` | SUPERVISOR | Elimina el silo y sus movimientos |
| GET | `/api/movimientos?siloId=` | todos | Movimientos (todos o de un silo) |
| POST | `/api/movimientos` | OPERARIO, SUPERVISOR | Registra carga, descarga o consumo y actualiza el nivel |

### API externa (Retrofit, sin clave)

| Método | URL | Uso |
|---|---|---|
| GET | `https://api.open-meteo.com/v1/forecast?latitude=&longitude=&current=temperature_2m,relative_humidity_2m,precipitation,wind_speed_10m` | Clima actual de la granja en el detalle del silo |

## Pasos para ejecutar

**1. Microservicios** (requieren JDK 17+ y Maven 3.9+; cada uno en su propia terminal):

```bash
cd backend/usuarios-service   && mvn spring-boot:run     # http://localhost:8081
cd backend/inventario-service && mvn spring-boot:run     # http://localhost:8082
```

Al primer arranque crean sus bases H2 con datos ficticios. Consolas: `http://localhost:8081/h2-console` y `http://localhost:8082/h2-console` (JDBC URL `jdbc:h2:file:./data/usuariosdb` / `inventariodb`, usuario `sa`, sin clave).

**2. App Android**

1. Abrir la carpeta raíz (la que tiene `app/` y `settings.gradle.kts`) en Android Studio y esperar el *Gradle Sync*.
2. **Emulador:** ejecutar tal cual (usa `10.0.2.2` para llegar al PC).
   **Celular físico:** poner la IP del PC en `gradle.properties` (`apiHost=192.168.X.X`), conectar ambos a la misma red, permitir los puertos 8081 y 8082 en el firewall y ejecutar.
3. Ingresar con `supervisor@silos.cl` / `Supervisor1` (también `operario@silos.cl` / `Operario1` y `jefatura@silos.cl` / `Jefatura1`).

**3. Pruebas unitarias:** `./gradlew testDebugUnitTest`. Para ver la cobertura: clic derecho en `app/src/test` → *Run Tests in 'test' with Coverage*.

## APK firmado y llave `.jks`

- Llave: [`keystore/silocontrol.jks`](keystore/silocontrol.jks) · configuración: [`keystore.properties`](keystore.properties) y bloque `signingConfigs` de [`app/build.gradle.kts`](app/build.gradle.kts).
- Generar el APK: `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
- Paso a paso y verificación de la firma: [`docs/APK_FIRMADO.md`](docs/APK_FIRMADO.md).

**Captura del APK firmado y .jks:** _agregar aquí la imagen `docs/img/apk-firmado.png`_

> La llave es exclusiva de este curso (contraseña pública en el repositorio). No debe usarse para publicar apps reales.
