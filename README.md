# techstore-app

App Android en Kotlin para ventas, inventario, garantías, proyecciones y comisiones. Forma parte de TechStore, que tiene tres repositorios: `techstore` (base, con documentos, contratos y backend), `techstore-web` y `techstore-app`.

## Cómo se trabaja
- Se clona dentro de la carpeta de la base, con el nombre `mobile/`. Claude se abre en la carpeta de la base.
- Las especificaciones, los contratos y los prototipos están en la base.
- `contrato/` guarda una copia sin editar de `mobile-api.yaml`, `sync-api.yaml` y el ejemplo de la firma del equipo. De ahí se genera el cliente de la API.
- Una historia se integra primero en la base y después aquí, con la misma rama `feat/<historia>`.

Las reglas están en [CLAUDE.md](CLAUDE.md).

## Compilar y probar
Necesitas JDK 25 y el SDK de Android 37 (`ANDROID_HOME`). En Windows usa `gradlew.bat`.

| Qué | Comando |
|---|---|
| Pruebas, formato y análisis | `./gradlew testDebugUnitTest ktlintCheck detekt` |
| Todas las puertas de calidad (lint, límites, cobertura, duplicación) | `./gradlew check` |
| Instalar en un equipo o emulador | `./gradlew :app:installLocalDebug` |
| Pruebas en un equipo o emulador | `./gradlew connectedDebugAndroidTest :app:connectedLocalDebugAndroidTest :app:connectedStagingDebugAndroidTest` |
| Corregir el formato | `./gradlew ktlintFormat` |

Cada PR corre `./gradlew check` y las pruebas de equipo en un emulador con Android 10, el más antiguo que admite la app ([`verificar.yml`](.github/workflows/verificar.yml)). Cada trabajo reutiliza las librerías que ya descargó; el paso «Qué hubo que descargar» dice cuánto volvió a bajar.

## Usar la app con el servidor de tu equipo
1. Inicia Keycloak, las bases y el servidor con los pasos 1 a 3 de `docs/manual-comandos.md`, en la carpeta de la base.
2. Enciende el emulador o conecta un celular con la depuración USB activada.
3. Conecta los dos puertos. El equipo Android llega así al `localhost` de tu PC. Repítelo cada vez que lo enciendas o lo conectes:

   ```powershell
   adb reverse tcp:8080 tcp:8080
   ```

   ```powershell
   adb reverse tcp:18080 tcp:18080
   ```

4. Instala la app desde `mobile/`:

   ```powershell
   .\gradlew.bat :app:installLocalDebug
   ```

5. Abre Tech Solutions y registra el equipo: en la web, entra a Dispositivos, genera un código y escríbelo en la app. Después apruébalo ahí mismo, si las tres palabras coinciden, y en la app toca «Comprobar ahora». Se hace una vez por equipo; se repite si borras los datos de la app.
6. Toca «Iniciar sesión». Las cuentas de prueba están en `infra/keycloak/README.md`, en la base.

| Qué ves | Qué hacer |
|---|---|
| «No se pudo abrir el lector» | El equipo no tiene Google Play, como algunos emuladores, o todavía no descarga el lector. Escribe el código |
| «No se puede entrar ahora» | Keycloak está apagado o falta el puerto 18080 |
| «El sistema no responde» | El servidor está apagado o falta el puerto 8080 |
| «Sin conexión» con datos | El equipo no tiene red. Son los últimos guardados y se actualizan solos cuando vuelve |
| «Cierra la sesión anterior» | Quedó abierta la de alguien en ese navegador. Toca «Cerrar sesión» y entra con tu cuenta |
| «Cerramos tu sesión» | Pasaron 12 horas desde el ingreso o la hora del equipo retrocedió más de 5 minutos |
| «No pudiste entrar» después de escribir bien tu contraseña | Revisa la hora del equipo: con más de 10 minutos de diferencia no deja entrar |

## Detalles
- **Variantes:** `local` usa el servidor de tu equipo y es la única que permite tráfico sin cifrar, solo a `localhost`. `staging` exige HTTPS.
- **Contrato:** para actualizarlo, copia `contracts/openapi/mobile-api.yaml` y `contracts/examples/device-signature.json` de la base a `contrato/`. El cliente se genera solo al compilar.
- **Componentes:** el tema y las piezas compartidas están en `:core:designsystem`. Sus pruebas corren sin emulador, con Robolectric; la primera vez descarga la imagen de Android que usa.
- **Registro del equipo:** `DeviceSigner` firma con la clave de Android Keystore (`contracts/device-signature.md`, en la base) y `contrato/device-signature.json` es su ejemplo comprobado. El registro va en un archivo cifrado y no depende de la sesión.
- **Datos sin conexión:** Inicio lee siempre de la base cifrada de `:core:database`; el servidor solo la actualiza. Si cambias una entidad, sube la versión, agrega su migración y guarda en git el esquema nuevo de `core/database/schemas/`.
- **Cierre de sesión:** `DeviceSessionRepository` borra la base, sus claves y los tokens. Al vencer las 12 horas (`SessionLimit`) solo termina la sesión: los datos quedan ocultos hasta que entre la misma persona, y se borran si entra otra.
- **Mi cuenta:** la contraseña se cambia en el navegador (`AccountChangeFlow`) y la app se queda con los tokens que recibe al volver, si son de la misma persona. Si cambió lo dice el servidor, nunca la página. `:feature:session` no conoce esta pantalla: `:app` se la pasa.
- **Módulo nuevo:** agrégalo en `settings.gradle.kts` y aplica un plugin de `build-logic/` (`techstore.android.feature`, `techstore.android.library` o `techstore.kotlin.library`).
