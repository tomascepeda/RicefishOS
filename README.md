# RicefishOS — 0.1.0-dev

Proyecto experimental de ROM basada en el firmware original de Mobvoi TicWatch E3 (`ricefish`), orientado a iOS. **No hay una ROM completa ni imagen de arranque lista para instalar.** Este repositorio contiene código propio de un puente ANCS, una herramienta de inspección de OTA y un generador de overlay systemless. No distribuye firmware propietario.

## Estrategia

Conservar el kernel, HAL y controladores de fábrica. Primero probar la app sin root; solo después evaluar su integración en firmware. El overlay Magisk es opcional y requiere root compatible ya instalado; no desbloquea, flashea ni modifica particiones físicas. No se recomienda instalarlo hasta comprobar el APK y un procedimiento de recuperación en el reloj concreto.

## Qué implementa esta versión

- Cliente GATT experimental: selecciona un dispositivo ya vinculado, intenta descubrir ANCS y suscribirse a Notification Source. Muestra categorías y altas/bajas de eventos en primer plano; no muestra texto de WhatsApp ni remitentes.
- Codec ANCS de ocho bytes y pruebas JVM sin SDK.
- Inspección offline de metadata OTA y SHA-256; **no** verifica firma criptográfica ni confirma autenticidad.
- Empaquetado reproducible de un APK como módulo Magisk, con comprobación exacta de dispositivo y fingerprint al instalar. No verifica firma del APK; usar solo compilaciones propias y revisadas.
- CI para pruebas y compilación del APK de depuración, no para generar una ROM completa.

## Requisitos de desarrollo

JDK 17, Python 3, Gradle 8.9, Android SDK 35. En Linux/macOS:

```sh
bash tools/test.sh
gradle :watch:assembleDebug
```

El APK queda en `watch/build/outputs/apk/debug/`. Para un ensayo de bajo riesgo con ADB autorizado y el reloj en su firmware original, revisar primero `docs/hardware.md`. Instalar solo el APK (sin root) con `adb install watch/build/outputs/apk/debug/watch-debug.apk`. Si ANCS no aparece, no implica que el hardware sea incompatible: falta validar publicidad BLE, enlace seguro, descubrimiento tardío y permisos del iPhone.

## OTA / overlay

```sh
python3 tools/firmware.py firmware/stock.zip
```

Para generar un overlay **experimental, no recomendado todavía para instalación**, después de comprobar un APK propio:

```sh
python3 tools/build_overlay.py --apk watch/build/outputs/apk/debug/watch-debug.apk \
  --fingerprint "$(adb shell getprop ro.build.fingerprint | tr -d '\r')" \
  --output ricefish-overlay.zip
```

No ejecutar fastboot ni instalar el ZIP como si fuera una ROM de recovery. No se incluyen instrucciones de desbloqueo o flasheo mientras no haya respaldo y compatibilidad verificados.

## Fuentes públicas

- [ONE-WearOS device_mobvoi_ricefish](https://github.com/ONE-WearOS/device_mobvoi_ricefish): árbol de recovery, no un device tree Android completo.
- [OneOS Wear E3](https://wear.onetm.ovh/en/OneOSWear/downloads/ricefish/): referencia histórica de ROM basada en stock.
- [Mobvoi E3](https://www.mobvoi.com/products/ticwatche3): referencia del hardware.
- [Especificación ANCS de Apple](https://developer.apple.com/library/archive/documentation/CoreBluetooth/Reference/AppleNotificationCenterServiceSpecification/): protocolo de notificaciones.

## Pendientes para una ROM completa

1. Obtener firmware original exacto, verificar procedencia/firma y documentar particiones, AVB, slots, kernel y recuperación.
2. Validar APK en reloj físico e iPhone, implementar publicidad BLE, bonding, Service Changed, reintentos y segundo plano.
3. Implementar Control Point / Data Source para atributos ANCS, privacidad y consentimiento; Apple Health necesita una app iOS separada con HealthKit.
4. Diseñar e implementar launcher y ajustes; preservar funciones Mobvoi críticas.
5. Construir una imagen stock modificada reproducible para un fingerprint concreto y probar arranque y restauración antes de publicar.

No promete Apple Pay, iMessage, llamadas ni vinculación como Apple Watch. No afiliado a Apple, Google ni Mobvoi.
