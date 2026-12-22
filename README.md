# techstore-app

App Android en Kotlin para ventas, inventario, garantías, proyecciones y comisiones. Forma parte de TechStore, que tiene tres repositorios: `techstore` (base, con documentos, contratos y backend), `techstore-web` y `techstore-app`.

## Cómo se trabaja
- Se clona dentro de la carpeta de la base, con el nombre `mobile/`. Claude se abre en la carpeta de la base.
- Las especificaciones, los contratos y los prototipos están en la base.
- `contrato/` guarda una copia sin editar de `mobile-api.yaml` y `sync-api.yaml`. De ahí se genera el cliente de la API.
- Una historia se integra primero en la base y después aquí, con la misma rama `feat/<historia>`.

Las reglas están en [CLAUDE.md](CLAUDE.md).

## Compilar y probar
Necesitas JDK 25 y el SDK de Android 37 (`ANDROID_HOME`). En Windows usa `gradlew.bat`.

| Qué | Comando |
|---|---|
| Pruebas, formato y análisis | `./gradlew testDebugUnitTest ktlintCheck detekt` |
| Todas las puertas de calidad (lint, límites, cobertura, duplicación) | `./gradlew check` |
| Instalar en un equipo o emulador | `./gradlew :app:installLocalDebug` |
| Pruebas en un equipo o emulador | `./gradlew :app:connectedLocalDebugAndroidTest :app:connectedStagingDebugAndroidTest` |
| Corregir el formato | `./gradlew ktlintFormat` |

- **Variantes:** `local` usa el servidor de tu equipo y es la única que permite tráfico sin cifrar, solo a `localhost`. `staging` exige HTTPS.
- **Contrato:** para actualizarlo, copia `contracts/openapi/mobile-api.yaml` de la base a `contrato/`. El cliente se genera solo al compilar.
- **Componentes:** el tema y las piezas compartidas están en `:core:designsystem`. Sus pruebas corren sin emulador, con Robolectric; la primera vez descarga la imagen de Android que usa.
- **Módulo nuevo:** agrégalo en `settings.gradle.kts` y aplica un plugin de `build-logic/` (`techstore.android.feature`, `techstore.android.library` o `techstore.kotlin.library`).
