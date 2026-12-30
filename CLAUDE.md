# mobile/, reglas para agentes

App Android en Kotlin para POS, inventario, garantías, proyecciones y comisiones (`docs/02` §8). Lo hace el agente `android-implementer` con la skill `/feature-android`. Las reglas de la raíz (`CLAUDE.md`) también aplican.

Este es el repositorio `techstore-app`, clonado dentro de la carpeta de la base `techstore` (ADR-019). Las rutas `docs/`, `contracts/`, `prototipos-v2/` y `tests/` son de la base.

## Estructura (módulos Gradle)
```text
mobile/
├── contrato/             copia de los contratos y del ejemplo de la firma, de la base; nunca se edita a mano
├── app/                  arranque, navegación e inyección (Hilt)
├── core/
│   ├── domain/           Kotlin puro: montos, IGV, reparto, garantías, validadores, casos de uso e interfaces de repositorio
│   ├── designsystem/     tema Material 3 con tokens v2 y componentes compartidos
│   ├── data/             implementa los repositorios; DataStore
│   ├── network/          cliente generado desde contrato/
│   ├── database/         Room + SQLCipher
│   ├── sync/             cola de operaciones, WorkManager, idempotencia y conflictos
│   ├── security/         AppAuth, Android Keystore, clave del equipo, PIN
│   └── voice/            reconocimiento y parser de comandos de voz
├── feature/
│   ├── device/           registro del equipo antes del ingreso (CU-08)
│   ├── session/          ingreso e Inicio (H1)
│   └── pos/  inventory/  warranty/  forecast/  commissions/
├── build-logic/          plugins de convención y límites entre módulos
└── tools/detekt-rules/   regla que prohíbe textos escritos en el componente
```

Cada módulo se crea cuando tiene contenido.

## Reglas
- Capas (`docs/02` §8): cada feature usa solo `:core:domain` y `:core:designsystem` (`:feature:pos` también `:core:voice`), nunca otra feature ni `:core:data`, `:core:network` o `:core:database`. `:core:domain` no depende de Android. `:app` une todo con Hilt y el plugin de convención hace fallar el build si se rompe.
- Offline-first: la UI lee de Room; toda escritura de negocio es una operación sincronizable con `idempotencyKey`; los conflictos se muestran al supervisor (`docs/02` §4).
- Las features no definen colores ni estilos: usan `:core:designsystem`, cuyos componentes tienen Compose Preview y prueba de UI.
- Cada venta exige la autenticación de cada vendedor atribuido. El PIN se verifica contra un hash Argon2id, sin eco, nunca se dicta por voz, nunca se guarda en claro ni va a los logs.
- Claves en Android Keystore, base con SQLCipher y certificado fijado.
- Dinero con `BigDecimal` o céntimos `Long`, IGV incluido, formato `es-PE`. Las acciones sensibles piden confirmación táctil aunque vengan por voz.
- Lo que la app ve y hace depende de los permisos del perfil sincronizados; nunca se comparan nombres de perfil.

## Calidad (`docs/02` §11.1, RNF-24)
ktlint, Detekt y Android Lint; pruebas con JUnit, Turbine, Compose UI y sincronización contra servidor simulado.

## Antes de terminar
`./gradlew testDebugUnitTest ktlintCheck detekt` (o `gradlew.bat` en Windows) en verde para los módulos tocados.
