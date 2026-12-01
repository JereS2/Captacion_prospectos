# Captación de Prospectos – Duoc UC

App Android que digitaliza el **cupón de captación** que Duoc UC usa en ferias y colegios.
Un interesado llena el cupón en 6 pasos en una tablet o teléfono en **modo kiosco**. Cada cupón se
guarda primero en el equipo y después se envía a los microservicios del proyecto. El personal de
Duoc tiene un panel de administración para manejar eventos y prospectos y ver reportes.

Proyecto de la asignatura **DSY1105 – Evaluación Parcial 4**.

**Integrantes:** Jeremias Salinas · Valeria Bustos · Fernando Perez

---

## Funcionalidades

**Kiosco (6 pasos + pantalla final)**
1. Autorización de uso de datos (Ley 19.628).
2. Datos personales: RUT validado con módulo 11, nombre, apellidos, fecha de nacimiento (17 a 100 años), género, comuna, celular y correo.
3. Actividad actual, establecimiento y jornada.
4. Sedes de interés.
5. Hasta 3 carreras en orden de prioridad, con buscador.
6. Nivel de interés y afirmación con la que se identifica.
7. Pantalla de agradecimiento: limpia el formulario y vuelve sola al inicio a los 5 segundos.

**Funciona sin internet:** el cupón se guarda en Room (`PENDIENTE`) y se intenta enviar al servidor
sin hacer esperar al interesado. Si no hay red, queda pendiente para "Sincronizar pendientes".

**Administración** (ícono de engranaje en el primer paso)
- **Eventos:** CRUD contra `ms-eventos`, deslizar para actualizar y elegir el *evento activo* al que quedan asociados los cupones nuevos.
- **Prospectos:** lista desde `ms-prospectos` filtrada por evento, detalle, edición (con las mismas validaciones del kiosco) y eliminación con confirmación.
- **Reporte:** carreras más elegidas, en total y como primera opción.
- **Feriados:** feriados de Chile desde una **API externa** (Nager.Date) para planificar eventos. El formulario de evento avisa si la fecha elegida es feriado.
- **Sincronizar pendientes:** envía todos los cupones guardados solo en el equipo (`POST /batch`).

---

## Arquitectura

MVVM con inyección de dependencias manual (`AppContainer` en la clase `Application`).

```mermaid
flowchart LR
    subgraph App Android
        UI[Pantallas Compose] --> VM[ViewModels<br/>UiState Loading/Success/Error]
        VM --> RP[ProspectoRepository]
        VM --> RE[EventoRepository]
        VM --> RF[FeriadosRepository<br/>caché en memoria]
        RP --> ROOM[(Room<br/>cupones locales)]
    end
    RP -- Retrofit --> MSP[ms-prospectos :8081]
    RE -- Retrofit --> MSE[ms-eventos :8082]
    RF -- Retrofit --> NAGER[date.nager.at<br/>API externa]
    MSP --> DB1[(MySQL)]
    MSE --> DB2[(MySQL)]
```

| Paquete (`com.example.estudiante`) | Contenido |
|---|---|
| `view` | Pantallas del kiosco y componentes visuales comunes |
| `view.admin` | Pantallas de administración |
| `viewmodel` | `FormularioViewModel` (validaciones compartidas), ViewModels de cada pantalla y `UiState` |
| `repository` | Repositorios, mapeo app ↔ servidor y evento activo (`SharedPreferences`) |
| `model` | Entidad y DAO de Room, migraciones y catálogos de sedes, carreras y afirmaciones |
| `remote` | APIs Retrofit de los microservicios, DTOs y traducción de errores a español |
| `data.external` | API externa de feriados: Retrofit propio, repositorio y caché |

**Detalles importantes**
- **El id del cupón es un UUID generado en el teléfono:** reenviar a `POST /batch` no duplica nada.
- **Estados de sincronización:**
  - `PENDIENTE`: sin red, se reintenta después.
  - `SINCRONIZADO`: el servidor lo aceptó.
  - `RECHAZADO`: el servidor lo rechazó por sus datos, por ejemplo un RUT ya registrado.
- **Un 409 del servidor** se muestra como **"ESTE RUT YA ESTÁ REGISTRADO"**.
- **Android 17 (API 37):** la app pide el permiso `ACCESS_LOCAL_NETWORK` al abrir. Sin él, el sistema bloquea las conexiones a la red local. Si se rechaza, la app sigue funcionando sin conexión.
- **HTTP sin cifrar** se permite **solo** hacia el host de los microservicios (`network_security_config` generado al compilar). La API externa usa HTTPS.

---

## Tecnologías

| | Versión |
|---|---|
| Kotlin / Android Gradle Plugin | 2.2.10 / 9.4.1 |
| compileSdk / targetSdk / minSdk | 37 / 37 / 33 |
| Jetpack Compose (BOM) + Material 3 | 2026.02.01 |
| Navigation Compose | 2.10.2 |
| Room | 2.8.5 |
| Retrofit + kotlinx.serialization | 3.0.0 + 1.9.0 |
| OkHttp (log solo en debug) | 4.12.0 |
| Pruebas | JUnit 4, MockK, coroutines-test, Turbine, Robolectric, Kover |

---

## Cómo ejecutar

### 1. Backend (microservicios)
El backend está en el repositorio **`captacion-backend`**: dos proyectos Spring Boot, `ms-prospectos` (puerto 8081) y `ms-eventos` (puerto 8082). Para la demo se pueden levantar con H2, sin instalar MySQL:

```bash
cd captacion-backend/ms-prospectos && ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
cd captacion-backend/ms-eventos    && ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2
```
Con MySQL: `docker compose up -d` en la raíz del backend y luego `./mvnw spring-boot:run`. Los detalles y endpoints están en los README del backend.

### 2. App en el emulador
Abrir el proyecto en Android Studio y ejecutar. Por defecto la app busca los microservicios en
`10.0.2.2`, que en el emulador apunta al computador.

### 3. App en un teléfono físico (misma red Wi-Fi)
1. Ver la IP del computador (`ipconfig` en Windows), por ejemplo `192.168.1.50`.
2. Compilar con esa IP, de cualquiera de estas dos formas:
   - descomentar `API_HOST=192.168.1.50` en `gradle.properties`, o
   - `./gradlew assembleRelease -PAPI_HOST=192.168.1.50`
3. Permitir Java en el Firewall de Windows (redes privadas) o abrir los puertos 8081 y 8082.
4. Al abrir la app, aceptar el permiso de "dispositivos cercanos" (es el de red local en Android 17).

---

## APK release firmado

- **Keystore:** `keystore/captacion-release.jks` (alias `captacion`). Las claves están en `keystore.properties`.
  > En un proyecto real el `.jks` y las claves **no** se suben a git. Aquí se incluyen porque lo exige la evaluación. También se pueden pasar con las variables de entorno `FIRMA_STORE_FILE`, `FIRMA_STORE_PASSWORD`, `FIRMA_KEY_ALIAS` y `FIRMA_KEY_PASSWORD`.
- **APK incluido:** `apk/captacion-prospectos-1.0-release.apk`, compilado para el **emulador**
  (`API_HOST=10.0.2.2`). Para un teléfono físico hay que generarlo de nuevo con la IP del computador:

```bash
./gradlew assembleRelease -PAPI_HOST=192.168.1.50
# resultado: app/build/outputs/apk/release/app-release.apk (ya firmado)
```

### Android App Bundle (.aab) y conversión a APK
- **AAB incluido:** `apk/captacion-prospectos-1.0-release.aab`, firmado con el mismo keystore. Es el formato que se sube a Google Play.
- **APK obtenido desde el AAB:** `apk/captacion-prospectos-1.0-desde-aab.apk`, generado con [bundletool](https://github.com/google/bundletool) (APK universal). Se probó en el emulador y abre igual que el APK release.

```bash
./gradlew bundleRelease
# resultado: app/build/outputs/bundle/release/app-release.aab (ya firmado)

java -jar bundletool.jar build-apks --bundle=apk/captacion-prospectos-1.0-release.aab \
  --output=app.apks --mode=universal \
  --ks=keystore/captacion-release.jks --ks-key-alias=captacion \
  --ks-pass=pass:CaptacionDuoc2026 --key-pass=pass:CaptacionDuoc2026
# app.apks es un .zip: adentro está universal.apk, instalable con adb install
```

---

## Pruebas unitarias y cobertura

**264 pruebas** (JUnit 4, MockK, coroutines-test, Turbine y Robolectric para las pantallas Compose).

| Meta (Kover) | Mínimo | Resultado |
|---|---|---|
| Gate A – lógica (ViewModels, repositorios, mapeos, validaciones) | 85 % | **99,26 %** |
| Gate B – módulo app completo, incluidas las pantallas | 80 % | **97,03 %** |

```bash
./gradlew testDebugUnitTest      # ejecuta las pruebas
./gradlew koverHtmlReportDebug   # reporte: app/build/reports/kover/htmlDebug/index.html
./gradlew koverVerify            # exige ambas metas
```

Solo se excluye código generado por herramientas (`BuildConfig`, `R`, clases `*_Impl` de Room,
serializadores) y el tema visual. La explicación completa está en **[docs/PRUEBAS_UNITARIAS.md](docs/PRUEBAS_UNITARIAS.md)**.

---

## API externa

**Nager.Date** – `GET https://date.nager.at/api/v3/PublicHolidays/{año}/CL` (pública, sin clave).
Está aislada en `data/external`, con su propia instancia de Retrofit, repositorio y caché de sesión, y no se mezcla con los datos locales ni con los microservicios.

---

## Estructura del repositorio

```
Captacion_prospectos/
├── app/                      Código de la app y pruebas (src/test)
├── apk/                      APK y AAB release firmados, y APK convertido desde el AAB
├── docs/                     Documentación (guía de pruebas unitarias)
├── keystore/                 Keystore de firma
├── keystore.properties       Claves de firma (académico)
└── gradle/libs.versions.toml Versiones de dependencias
```
