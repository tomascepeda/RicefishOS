# RicefishOS — instrucciones del proyecto para agentes

## Misión

Construir un sistema operativo/ROM personalizada y recuperable para **Mobvoi TicWatch E3**
(`ricefish`), optimizada para usar con iPhone, sobre una base compatible con el firmware
Wear OS del dispositivo. El objetivo final NO es una APK, un launcher aislado, un clon web
ni un emulador visual. La APK actual es un prototipo y un componente de la futura ROM.
No es una instalación de watchOS ni un producto afiliado a Apple, Google o Mobvoi.

## Antes de cambiar el código

1. Leer [visión y requisitos](docs/PROJECT.md), [estado](docs/PROJECT_STATUS.md) y
   [roadmap](docs/ROADMAP.md). Para la estructura y las pruebas, consultar
   [arquitectura](docs/ARCHITECTURE.md) y [guía de ingeniería](docs/ENGINEERING.md).
2. Comprobar `git status --short --branch`, `git log -5 --oneline` y remoto/PR/CI
   disponibles. **PROJECT_STATUS.md es una fotografía fechada, no la fuente de Git en vivo.**
   Revisar archivos e instrucciones adicionales en el árbol de trabajo.
3. Determinar si la rama tiene v0.24, v0.30 o los avances de firmware v0.31 antes
   de trabajar. No duplicar implementación ya existente en una PR apilada.
4. Elegir el siguiente hito desbloqueado de mayor prioridad. La prioridad actual
   es firmware, arranque, recuperación e integración de sistema; no sumar funciones
   de aplicación por iniciativa propia mientras existan esas puertas pendientes.

## Reglas de implementación

- Mantener Java/Kotlin Android, Swift iOS y Python para herramientas de firmware, con
  los entornos definidos realmente en Gradle/CI. Conservar compatibilidad con el E3
  y las aplicaciones nativas de la base (objetivo Google Play, Maps, Spotify).
- Diseñar una UX propia para reloj inspirada en patrones de interacción de smartwatches;
  no copiar interfaces exactas, iconos, marcas, fuentes o arte propietario de Apple.
- Integración iPhone experimental mediante interfaces documentadas (ANCS, AMS,
  BLE, HealthKit con aprobación). Capacidades detectadas en ejecución, errores
  visibles, permisos mínimos, sin resultados ficticios ni promesas de paridad.
- Quedan excluidos pagos NFC y Apple Pay. No investigar vías para simular certificaciones,
  desactivar seguridad, obtener claves propietarias, suplantar identidad de aplicaciones
  o modificar credenciales.
- No introducir datos médicos ficticios, diagnósticos clínicos, falsas alertas de
  emergencia ni promesas de medición sin sensores validados. No registrar notificaciones,
  contactos, ubicación, identificadores o datos de Salud reales en logs, tests o Git.
- Mantener código y tests juntos. Agregar regresiones para defectos. Evitar cambios
  innecesarios a otras áreas. Actualizar documentación cuando cambie la capacidad real.

## Límites de firmware y hardware

- Solo target `ricefish`. No reutilizar imágenes de TicWatch Pro 3 ni otros relojes.
- Verificar huellas, firmas, layout, política AVB/SELinux, integridad y recuperación.
  La validación contra una clave embebida/pin de catálogo NO establece confianza
  independiente del dispositivo. No reutilizar autenticación OEM en bytes modificados.
- Hasta contar con evidencia y recuperación verificadas, trabajar en APK/emulador,
  investigación offline, imágenes desechables y diagnóstico de solo lectura.
  No flashear, desbloquear, reemplazar bootloader/recovery, deshabilitar AVB/SELinux
  ni escribir particiones de un dispositivo físico sin autorización específica,
  plan de recuperación y revisión de evidencia.
- No subir OTA, imágenes del fabricante, claves privadas, secretos, tokens ni datos
  personales al repositorio o artefactos públicos. Solo herramientas, reportes
  saneados (hashes/metadatos) y componentes propios legalmente distribuibles.
- No declarar una ROM arrancable si solo inició Wear OS de Google o instaló una APK.
  El laboratorio puede pasar precisamente porque AVB rechazó la imagen modificada.

## Compilación y pruebas

Desde la raíz; ajustar a la rama y dependencias reales, sin fingir resultados:

```sh
python3 -m pip install -r requirements-firmware.txt
bash tools/test.sh
gradle --no-daemon :watch:assembleDebug
```

Para iOS (macOS/Xcode y XcodeGen):

```sh
swift test --package-path ios
(cd ios && xcodegen generate)
xcodebuild -project ios/RicefishCompanion.xcodeproj -scheme RicefishCompanion -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

El APK se prueba sobre un emulador Wear OS; seguir `docs/hardware.md` y, donde exista,
`tools/wear_emulator_smoke.sh`. Una compilación de simulador iOS no verifica HealthKit
ni Bluetooth físico. La CI de firmware usa la OTA original en almacenamiento temporal.
Ver [guía de ingeniería](docs/ENGINEERING.md) para checks y puertas de release.

## Forma de trabajo y entrega

- Trabajar de manera autónoma sobre tareas desbloqueadas, implementar y corregir en
  vez de devolver reiteradamente planes. Registrar bloqueadores físicos reales y
  avanzar en trabajo independiente que reduzca incertidumbre.
- Preferir commits/PR pequeños, con pruebas y evidencia. Respetar el orden de PR
  apiladas, evitar duplicaciones y resolver conflictos de forma consciente.
- No hacer force-push ni mergear cambios con pruebas requeridas fallidas, canceladas
  o sin verificar. El permiso de desarrollo no sustituye la validación de hardware.
- En cada avance informar: commit/PR, alcance, tests ejecutados y su resultado,
  entorno (local/CI/emulador/stock físico/firmware físico), pendientes y bloqueos.
  Si una afirmación no fue comprobada, etiquetarla como objetivo, experimental,
  pendiente o desconocida. Actualizar `docs/PROJECT_STATUS.md` y el roadmap cuando
  cambie una puerta de verificación; no presentar una foto histórica como estado vivo.
