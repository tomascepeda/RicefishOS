# Historia del proyecto

## 16/12/2026 — origen y primera etapa

El usuario quería una mejor experiencia de iPhone en su Mobvoi TicWatch E3
(`ricefish`, Qualcomm Snapdragon Wear 4100). Se discutió usar una base compatible
con Wear OS y preservar aplicaciones nativas y drivers, en lugar de pretender
instalar watchOS binario de Apple. La meta fue una ROM y no una mera aplicación.
Se creó el proyecto público [RicefishOS](https://github.com/tomascepeda/RicefishOS).

### Prototipo hasta v0.24

El desarrollo incremental cubrió:

- Investigación de firmware original, inventario, extracción BLOCK y herramientas de
  validación.
- ANCS y enlace BLE experimental con iPhone, notificaciones y vistas privadas.
- Companion en iOS, exportación seleccionada de registros y HealthKit, controles de música.
- Dashboard, launcher opcional, esferas, anillos y aplicaciones de sistema a nivel app.
- Captura de pasos, ejercicio, pulso, GPS opcional e historial.
- Compatibilidad preliminar con Play Store, Maps y Spotify desde el stock.
- Herramientas de uso diario y de viaje, incluidos vuelos, cálculo, hora mundial,
  divisas, traducción, clima, agenda y otros servicios.

Las funciones se construyeron como prototipo ejecutable, sin modificar firmware
de un reloj real. La implementación de la UI se orientó a una experiencia
de smartwatch fluida con diseño propio. El usuario excluyó expresamente pagos
NFC/Apple Pay.

### v0.25–v0.30 — consolidación de integración iPhone y salud

Las propuestas #28–#32 abarcaron herramientas iPhone (v0.25), reconexión ANCS y
acciones (v0.26), acciones de notificaciones y lotes HealthKit (v0.27), AMS nativo
(v0.28) y salud diaria/capacidades de sensores (v0.29). La
[PR #33](https://github.com/tomascepeda/RicefishOS/pull/33) las consolidó
junto a controles de sistema de la app, widgets/esferas y capacidades de salud
v0.30. Se corrigieron problemas de compilación, registros simultáneos de pasos/pulso
y falsas alertas de vuelos.

Un APK firmado se instaló y abrió en un emulador Wear OS; se compiló el companion
para simulador de iPhone. La comprobación no equivalía a arrancar el sistema.
El usuario señaló que esperaba una ROM; se reafirmó el objetivo y se priorizó
el nivel de firmware.

### Investigación de la OTA real

La OTA RMKB.240228.004 (Android 11, SDK 30, build 239) se descargó y se verificó
contra el hash observado y un certificado fijado en el catálogo de investigación.
Se reconstruyeron imágenes de sistema y proveedor para laboratorio, se
comprobó ext4 y se insertó el APK en una copia de `system`.

La comparación usando AOSP avbtool confirmó dos hechos críticos:

1. La imagen stock reconstruida pasa contra metadatos AVB y claves embebidas
   de la muestra.
2. La copia modificada deja de coincidir con el hashtree autenticado.

Esto fue registrado en los reportes de [la corrida 49811248833](https://github.com/tomascepeda/RicefishOS/actions/runs/49811248833)
y [la corrida 49908977601](https://github.com/tomascepeda/RicefishOS/actions/runs/49908977601).
No establece confianza independiente del dispositivo, restauración ni arranque
físico. Las imágenes propietarias se eliminaron tras la investigación.

## 17/12/2026 — hito v0.31 de firmware y traspaso a Codex

Se abrió [PR #34](https://github.com/tomascepeda/RicefishOS/pull/34), apilada
sobre #33, con:

- Inventario ADB de solo lectura y comparación del fingerprint y SDK contra
  OTA conocida, capacidades observadas de las cinco particiones y datos de boot sin serial.
- Hashes de archivos presentados al verificador AVB y detección de mutación.
- Validación cruzada de OTA, manifiesto de reconstrucción, APK, imagen modificada
  y reportes; fallar si evidencia inconsistente, stock rechazado o modificado aceptado.
- Pruebas de regresión y CI del laboratorio reforzada.

Se ejecutaron 20 pruebas Python focalizadas y aprobaron. Android CI, smoke
del emulador, laboratorio real e iOS CI tras reintento aprobaron en sus respectivas
revisiones. La inversión de esfuerzo apunta ahora a recuperar, integrar y arrancar
firmware, no a acumular apps.

El mismo día se documentaron visión, arquitectura, historia, decisiones,
estado, backlog y reglas para que Codex pueda retomar el trabajo con contexto real.
Consultar [estado](PROJECT_STATUS.md) para refs exactas y limitaciones.
