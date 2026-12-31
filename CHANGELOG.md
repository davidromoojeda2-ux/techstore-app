# Changelog

Formato basado en [Keep a Changelog](https://keepachangelog.com/es-ES/1.1.0/); versiones con [SemVer](https://semver.org/lang/es/). Los cambios de la app anteriores al 2026-12-28 están en el `CHANGELOG.md` del repositorio base `techstore`.

## [Sin publicar]

### Agregado

- Registro del equipo antes del ingreso (CU-08, historia 1, T037 a T043): se escribe el código de 8 letras y números o se lee su cuadro QR, la app muestra tres palabras para dictar al administrador y, al aprobarlo, deja iniciar sesión. Dice qué hacer si el código no sirve, si hay que esperar, si no hay internet o si lo rechazaron. Cada solicitud va firmada con una clave que nace en el equipo y no puede salir de él. Cerrar la sesión no quita el registro.
- Mi cuenta en la app (CU-08, historia 5, T114 a T116): la persona ve su nombre, sus perfiles y sus sucursales, también sin internet, y cambia su contraseña en la página de ingreso sin tener que entrar otra vez. Sus demás sesiones se cierran. Si en el navegador hay otra persona, no cambia nada y dice qué hacer. El PIN y la huella llegan con el ingreso por PIN.

### Cambiado

- Jerarquía de color en la app (dirección visual v2.8): Inicio con encabezado grafito unido a la barra de estado, cinta amarilla con rayas grafito cuando no hay conexión, dibujos de las filas en grafito sobre gris claro y dibujo de error en rojo entero. Listas para las próximas pantallas: fila elegida en amarillo, estado con su palabra, botón que cobra en verde y menú inferior con el módulo abierto en una píldora amarilla. No cambian los pasos, los permisos ni los textos.
- El CI guarda por separado las librerías que descarga cada trabajo, incluidas las de Robolectric, y dice cuánto tuvo que bajar. Así depende menos de Maven Central, que a veces rechaza descargas.

### Seguridad

- Bouncy Castle 1.86 en las herramientas de compilación (CVE-2026-12860, CVE-2026-8763 y CVE-2026-13506). No entra en la app instalada. Salen las dos excepciones que tenía aceptadas.
- Guava 33.7.2 en las herramientas de compilación (CVE-2026-102554). No entra en la app instalada. Sale la excepción que tenía aceptada.
