# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/); versiones con [SemVer](https://semver.org/lang/es/). Los cambios de la app anteriores al 2026-12-28 están en el `CHANGELOG.md` del repositorio base `techstore`.

## [Sin publicar]

### Cambiado

- Jerarquía de color en la app (dirección visual v2.8): Inicio con encabezado grafito unido a la barra de estado, cinta amarilla con rayas grafito cuando no hay conexión, dibujos de las filas en grafito sobre gris claro y dibujo de error en rojo entero. Listas para las próximas pantallas: fila elegida en amarillo, estado con su palabra, botón que cobra en verde y menú inferior con el módulo abierto en una píldora amarilla. No cambian los pasos, los permisos ni los textos.
- El CI guarda por separado las librerías que descarga cada trabajo, incluidas las de Robolectric, y dice cuánto tuvo que bajar. Así depende menos de Maven Central, que a veces rechaza descargas.

### Seguridad

- Bouncy Castle 1.86 en las herramientas de compilación (CVE-2026-12860, CVE-2026-8763 y CVE-2026-13506). No entra en la app instalada. Salen las dos excepciones que tenía aceptadas.
