# Estado verificable y handoff — 2026-12-17

Este documento registra la fotografía del proyecto al consultar GitHub el
17/12/2026. Antes de continuar, verificar Git, ramas, PR y Actions actuales.
No asumir que la fotografía describe HEAD ni que los resultados se trasladan
automáticamente a commits posteriores.

## Conclusión principal

**No existe una ROM instalable ni un arranque físico comprobado de RicefishOS.**
Se dispone de una aplicación Wear OS y companion iOS experimentales, más un
laboratorio reproducible que reconstruye firmware E3, modifica una copia de
sistema y comprueba la invalidación de la autenticación stock por AVB.

## Ramas y versiones observadas

| Ref / revisión | Estado al consultar | Qué representa |
|---|---|---|
| `main` — `a60a9e106bf129418e04d7c61444d9123ca54158` | v0.24.0-dev antes de esta documentación | Prototipo de reloj y herramientas de viaje |
| [PR #33](https://github.com/tomascepeda/RicefishOS/pull/33) — `feature/consolidated-health-ui-v30` | Abierta, 85 commits, 82 archivos modificados, 2.483 líneas agregadas | Consolida v0.25–v0.29 y v0.30, incluida investigación de firmware |
| `f7c93483444cf9117b4a0274fea13d6e25e52f37` | Head observado de #33 | APK v0.30.0-dev, Android mínimo 30 |
| [PR #34](https://github.com/tomascepeda/RicefishOS/pull/34) — `feature/firmware-preflight-v31` | Abierta y apilada sobre #33; 8 commits, 8 archivos, 549 líneas agregadas | Hito v0.31 de firmware; el APK sigue siendo v0.30, no un release v0.31 |
| `3d1a8e7f14a2568c59b67bc066073c83bac08fa7` | Head observado de #34 | Diagnóstico de solo lectura, evidencia AVB ligada a hashes, lab ampliado |

PR #28–#32 eran propuestas de los cambios v0.25–v0.29 consolidados en #33.
No aplicarlos de nuevo sin comprobar el diff y su relación con #33.
La documentación de proyecto se creó como cambio independiente de código.

## Evidencia y resultados

| Evidencia | Estado comprobado | Interpretación |
|---|---|---|
| [Prototype CI #33](https://github.com/tomascepeda/RicefishOS/actions/runs/49940029600) | Success | Pruebas y build Android de esa revisión |
| [iOS companion CI #33](https://github.com/tomascepeda/RicefishOS/actions/runs/49940029610) | Success tras reintentar job inicialmente cancelado | Swift tests, generación XcodeGen y build sin firma para simulador; no iPhone físico |
| [Prototype CI #34 — push](https://github.com/tomascepeda/RicefishOS/actions/runs/50062225469) | Success | Tests y APK Android en la revisión de la rama |
| [Prototype CI #34 — PR](https://github.com/tomascepeda/RicefishOS/actions/runs/50062266019) | Success; pasos de tests, APK y Wear emulator smoke aprobados | Wear OS del emulador inició y abrió el dashboard de la APK; no arrancó una ROM RicefishOS |
| [Real stock image lab #34](https://github.com/tomascepeda/RicefishOS/actions/runs/50062225533) | Success, incluidos reconstrucción, cambio de copia, comparación AVB y binding a hashes | El stock pasó contra metadatos embebidos y el modificado fue rechazado; evidencia de integridad, no de arranque |
| Pruebas locales de #34 | 20 tests Python focalizados aprobados | 16 nuevas pruebas/regresiones más 4 existentes; fixtures sintéticos, no hardware |

Fuentes de laboratorio: [stock-evidence.md en v0.30](https://github.com/tomascepeda/RicefishOS/blob/feature/consolidated-health-ui-v30/docs/stock-evidence.md),
[firmware-preflight.md en v0.31](https://github.com/tomascepeda/RicefishOS/blob/feature/firmware-preflight-v31/docs/firmware-preflight.md).
Los artefactos CI pueden expirar; usar run ID, checkout SHA y reportes actuales.

## Matriz de capacidad (no equivalencia a validación física)

| Componente | Implementado / investigado | Pendiente |
|---|---|---|
| Shell de reloj, dashboard, esferas, lista/grid, widgets | APK y arranque de dashboard en emulador; UI de sistema no reemplazada | Comportamiento sistema, rendimiento físico y accesibilidad |
| ANCS | Descubrimiento, sesiones, categorías, acciones anunciadas y reconexión acotada | Emparejamiento/acciones fiables con iPhone real |
| AMS / música | Cliente experimental, metadata/controles según soporte; fallback HID | Compatibilidad real, audio HFP no implementado |
| iOS companion | Swift, transferencias autorizadas, herramientas seleccionadas y HealthKit | Firma, dispositivo real y sincronización física |
| Actividad | Sesiones, anillos, GPS/pulso opcional, diario, reportes y soporte por capacidades | Precisión, consumo, sensores, sueño/caídas de plataforma, registros HealthKit reales |
| Viajes/utilidades | Funciones v0.24, vuelos y gateway configurables | Proveedor de vuelos, actualizaciones, servicios externos y sensores físicos |
| Play Store, Maps y Spotify | Panel de presencia/acceso sobre stock | Compatibilidad/certificación, instalación y uso real tras integración |
| OTA stock E3 | Descarga, hash y pin de catálogo; reconstrucción de `system`/`vendor` | Confianza OEM independiente y compatibilidad con unidad del usuario |
| Integración de APK | Archivo agregado a copia ext4 y verificado | Etiquetas/política SELinux, firma/integración correcta y arranque |
| AVB | Verificador AOSP fijado por hash; stock coincide, modificado no | Política/clave de arranque que acepte una imagen legítima y recuperable |
| Capacidad de particiones | Probe read-only implementado y probado con fixtures (#34) | Datos del dispositivo E3 conectado |
| Boot/recovery/OTA de RicefishOS | No generado ni probado | Evidencias y aceptación del roadmap completo |

## Qué falta en el siguiente handoff

1. Revisar PR #33 y su CI Android+iOS, resolver conflictos si existen y conservar la
   secuencia de integración. #34 depende de #33; retargetear/actualizar tras merge si hace falta.
2. Reproducir el lab en el commit integrado y conservar reportes saneados que
   vinculen OTA, APK e imágenes revisadas.
3. Trabajar sobre política de arranque autorizada, etiquetas del sistema,
   procedencia y recuperación, distinguiendo ensayos offline de pruebas físicas.
4. Al conectar un E3 autorizado, capturar preflight sin escrituras; luego
   comprobar compatibilidad exacta, recuperación y restauración antes de considerar
   cambios de firmware. **No hay permiso implícito para modificar un reloj físico.**
5. Solo después de superar los gates físicos y de firmware, validar la ROM y las
   integraciones de aplicación en el dispositivo. Ver [roadmap](ROADMAP.md).
