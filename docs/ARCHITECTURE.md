# Arquitectura técnica y datos de referencia

## 1. Arquitectura actual vs. final

```text
ESTADO ACTUAL (prototipo)
  Wear OS stock / emulador Wear OS
    └── Ricefish APK (ar.ricefish.bridge)
          ├── Dashboard / esferas / apps / utilidades / salud
          ├── ANCS / AMS / servicios BLE experimentales
          └── datos locales y servicios externos opt-in
                   ⇅ enlace BLE autorizado / importación seleccionada
              Ricefish Companion iOS (ar.ricefish.companion)
                   └── HealthKit y APIs iOS con permiso

FUERA DEL DISPOSITIVO
  OTA E3 original + APK construido por CI
    → reconstrucción stock → copia ext4 modificada
    → inventario + verificación AVB + hashes → reportes de investigación
  No se distribuyen ni flashean las imágenes del laboratorio.

ARQUITECTURA OBJETIVO (aún no lograda)
  Bootloader + recuperación compatible y verificados
    → kernel/vendor/drivers compatibles + sistema Android/Wear autorizado
    → Ricefish integrado como entorno de sistema
    → aplicaciones y servicios compatibles + enlace iPhone
    → actualizaciones/restauración probadas
```

El prototipo depende del Wear OS ya funcional. La futura base y mecanismo de
integración definitiva se decidirán con la evidencia de arranque, compatibilidad
y licencias. No se promete acceso a servicios propietarios en una ROM modificada.

## 2. Repositorio y responsabilidades

| Ruta | Función |
|---|---|
| `watch/` | Módulo Android Gradle; APK de reloj |
| `watch/src/main/java/ar/ricefish/bridge/` | Implementación Java/Kotlin: interfaz, servicios, sensores, BLE, almacenamiento y utilidades |
| `watch/src/main/AndroidManifest.xml` | Componentes, permisos y puntos de entrada |
| `watch/build.gradle` | SDK, versión, plugins y dependencias en la rama actual |
| `ios/App/` | Aplicación iPhone en Swift: UI, BLE, escritura HealthKit y herramientas consentidas |
| `ios/RicefishCore/`, `ios/Tests/` | Modelos/protocolos compartidos y tests Swift |
| `ios/project.yml` | Proyecto XcodeGen, configuración y permisos del companion |
| `tools/` | Diagnóstico ADB, manifiestos, firmware, extracción, verificación y pruebas |
| `tests/` | Regresiones Java puro y Python; datos sintéticos |
| `firmware-sources/` | Referencias y catálogo de OTA; ningún binario propietario |
| `firmware/` | Descargas y copias temporales locales, ignoradas por Git; no distribuir |
| `.github/workflows/` | CI de prototipo, iOS y laboratorios (comprobar según rama) |
| `docs/` | Evidencia, procedimientos, límites, visión y roadmap |

### Componentes Android observados

Namespace/package `ar.ricefish.bridge`. El módulo usa Java 17 y Kotlin, Android
SDK 35 para compilar, Gradle 8.9 en CI, Jetpack Wear Watch Face, WorkManager,
ML Kit traducción y ZXing según rama. `main` v0.24 declara minSdk 26; la
consolidación v0.30 requiere Android 11 (minSdk 30) para las funciones
Wear Health Services. Consultar el Gradle actual en vez de mezclar mínimos.

Clases representativas de la rama v0.30: `DashboardActivity`, `MainActivity`,
`BridgeService`, `RicefishFaceService.kt`, `DailyHealthService`,
`PlatformHealthService`, `HealthBatch`, `AmsActivity`, `FlightCountdown`,
`SmartStackActivity`. Los componentes y datos concretos están en el código.

### Companion iOS

Swift, XcodeGen, objetivo iOS 16.0 según `ios/project.yml` v0.30; namespace
`ar.ricefish.companion`. `HealthWriter`, `BatchHealthSync`, `PhoneLink`,
`PhoneFrames` y `PhoneToolsView` en esa rama. Se compila para simulador sin
firma; instalación física requiere firma/equipo y capabilities correspondientes.

- ANCS: categorías y acciones que iOS anuncie, con control de sesión y permisos.
- AMS: metadata y comandos realmente soportados, no transmite audio.
- BLE: selección de peer enlazado, ventanas limitadas y transferencias cifradas según soporte.
- HealthKit: revisión y aprobación antes de escritura; IDs y recibos para deduplicar.
- Contactos/calendario/cámara/sonido: herramientas seleccionadas por el usuario;
  no acceso indiscriminado a aplicaciones o servicios Apple.
- Audio de llamadas HFP no está implementado; su viabilidad depende del stack y hardware.

### Datos y privacidad

Los datos de salud y notificaciones se mantienen privados, con visualización y
transferencias acotadas. No exportar pasos diarios superpuestos a sesiones.
No almacenar ubicación precisa, secretos, datos de Salud, contactos ni notificaciones
del usuario en fixtures o reportes públicos. Las consultas online de vuelos
requieren gateway privado y credenciales; no guardar credenciales en APK/Git.
Referir antigüedad/fuente de tasas, vuelos y clima; no prometer exactitud en tiempo real.

## 3. Referencia de hardware y firmware investigado

| Campo | Información |
|---|---|
| Target | Mobvoi TicWatch E3; codename `ricefish`, Snapdragon Wear 4100 |
| Firmware de investigación | RMKB.240228.004, build 239, Android 11/API 30 |
| Fingerprint de OTA | `Mobvoi/ricefish/ricefish:11/RMKB.240228.004/239:user/release-keys` |
| OTA SHA-256 observada | `4c7cd55592b2e90523f3b6fee37e709e579db27b374ab3c5dc30dc5f70eb0156` |
| Pin de certificado de catálogo (investigación) | `fb071680698dc784f0382d557eae5bca169ba6d895a848e59e33d0f50e7e6d1d` |
| Tipo | OTA BLOCK completa; reconstrucción de datos nuevos/zero/erase para análisis |
| Boot | Header v1, kernel 12.815.778 bytes, ramdisk inspeccionado de longitud 0; la OTA no contiene recovery.img separado |
| AVB | Metadatos inspeccionados: algorithm type 2, flags 0, rollback index 0. No prueban la política ni el estado del E3 real. |
| Operación | Laboratorio offline, no ROM instalable, imágenes no publicadas |

Estos datos se refieren a **la muestra original investigada**, no a la
unidad del usuario. Una versión Wear OS declarada por el usuario no sustituye
la huella exacta medida mediante diagnóstico.

| Partición | Bytes observados en imágenes/rangos OTA |
|---|---:|
| system | 1.610.612.736 |
| vendor | 536.870.912 |
| boot | 33.554.432 |
| dtbo | 8.388.608 |
| vbmeta | 4.096 |

No interpretar estas cifras como capacidades físicas garantizadas. Los rangos
ausentes de una reconstrucción de laboratorio se rellenan con ceros; el resultado
no está certificado como imagen exacta para flashear.

## 4. Pipeline de firmware

1. `tools/fetch_stock.py`: descarga local temporaria del candidato original
   registrado; comprueba procedencia esperada, hash fijado y metadatos.
2. Verificación de firma OTA frente al pin de catálogo, que no equivale a una
   cadena de confianza independiente del OEM.
3. `tools/reconstruct_lab.py` (referencia v0.30): extracción de `system` y
   `vendor` en archivos de laboratorio con manifiesto.
4. `tools/patch_ext4_lab.py`: comprueba el APK, inserta en copia de ext4
   (destino observado `/system/app/RicefishBridge/RicefishBridge.apk`), verifica
   los bytes y la integridad local. No significa app de sistema ejecutable:
   quedan pendientes identidad/firma y contextos SELinux compatibles.
5. `tools/verify_stock_avb.py`: avbtool AOSP fijado por SHA-256, comparación con
   metadatos embebidos stock; hashes de entradas antes/después en v0.31.
6. `tools/verify_lab_evidence.py` (v0.31): validación cruzada de insumos, salidas,
   tamaños y resultados AVB. **Éxito esperado: stock coincide, copia modificada
   no coincide.** Herramienta de investigación fail-closed.
7. `tools/firmware_preflight.py` (v0.31): mide propiedades/capacidades observables
   del E3 autorizado sin escrituras, reporta desconocidos. No lee particiones crudas.
8. `tools/release_gate.py`: checklist de evidencia, no es un certificador ni
   autoriza flashear. Verificar manualmente todos los requisitos físicos y legales.

Los reportes JSON se guardan como artefactos CI; los binarios propietarios se
eliminan. Referencias detalladas: [laboratorio](firmware-lab.md),
[arranque verificado](verified-boot.md),
[evidencia stock v0.30](https://github.com/tomascepeda/RicefishOS/blob/feature/consolidated-health-ui-v30/docs/stock-evidence.md),
[preflight v0.31](https://github.com/tomascepeda/RicefishOS/blob/feature/firmware-preflight-v31/docs/firmware-preflight.md).

## 5. Límites de pruebas

Una prueba Java/Python/Swift comprueba lógica, no firmware. Una APK compilada y
firmada para debug no acredita privilegios de sistema. El emulador comprueba
ejecución en Wear OS genérico, no drivers/bootchain E3. Una imagen ext4 coherente
no está autenticada para arrancar. Una firma verificada contra claves embebidas
no demuestra que el bootloader de un dispositivo confíe en esas claves.

El camino final requiere evidencia específica en hardware, recuperación y
restauración verificadas, además de pruebas de integración y estabilidad.
