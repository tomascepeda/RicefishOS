# Roadmap de RicefishOS

Este backlog está ordenado por dependencia y riesgo. Los identificadores ayudan
a retomar el trabajo, no son una estimación de esfuerzo. El objetivo es avanzar
hasta que solo resten verificaciones realmente dependientes del E3 físico.

Leyenda: **hecho** = evidencia indicada; **pendiente** = hay trabajo concreto;
**bloqueado por hardware** = necesita dispositivo real o evidencia independiente
del fabricante. Una prueba con fixture no convierte un gate físico en hecho.

## P0 — ruta crítica de la ROM

| ID | Estado al 17/12/2026 | Hito / siguiente acción | Criterio de aceptación |
|---|---|---|---|
| F0 | Hecho en ramas, integración pendiente | Revisar #33 y #34, consolidar en orden | Tests verde en commits integrados; sin duplicados de #28–#32; historia de cambios trazable |
| F1 | Hecho en lab (#34) | Reproducir pipeline con OTA fijada y copia separada | Hashes y firma de catálogo, ext4 y evidencia cruzada de insumos; stock pasa contra AVB embebido y modificado falla |
| F2 | Probe hecho; datos físicos pendientes | Identificar exactamente unidad, fingerprint, SDK, slot, capacidades y estado boot con ADB read-only | Reporte saneado, sin ambigüedad; comparación con OTA conocida; no confundir tamaño lógico con layout físico |
| F3 | Pendiente de investigación + hardware | Establecer confianza de firmware, política OEM de arranque y ruta compatible autorizada | Evidencia verificable de claves/políticas y opciones soportadas por ese E3; recuperación disponible; no deshabilitar controles a ciegas |
| F4 | Bloqueado por hardware | Obtener y validar restauración a stock y rollback | Imagen de restauración correcta y confiable, dependencias e instrucciones revisadas; prueba recuperable documentada en el dispositivo correcto |
| F5 | Pendiente | Convertir inserción ext4 de APK en integración de sistema legítima | Paquete con identidad/firma propia coherente, ubicación/contextos SELinux apropiados verificados por política y compatibilidad de API; sin otorgar privilegios innecesarios |
| F6 | Pendiente | Construir candidato de firmware reproducible según ruta escogida en F3 | Artefactos propios legales, manifiesto con hashes/versiones, layout verificado, firma aceptada por política autorizada; no publicar binario propietario |
| F7 | Bloqueado por hardware y F4–F6 | Comprobar arranque real del candidato en E3 | Evidencia de sistema RicefishOS integrado iniciado, arranque estable, sin pérdida de recuperación, logs saneados; no emulador de APK |
| F8 | Bloqueado por hardware y F7 | Validar instalación/actualización y vuelta a stock | Pruebas documentadas, repetibles, restauración y rollback; no bootloop en el plan validado |
| F9 | Pendiente | Release alfa para dispositivo objetivo | Todos los gates de `tools/release_gate.py` documentados con evidencia revisada; aprobaciones específicas, criterios de estabilidad y limitaciones publicados |

### Trabajo que se puede hacer sin reloj

- Revisar y consolidar PRs, CI, reproducibilidad y documentación; reforzar
  procedencia, parser, fixtures, comprobaciones de integridad y política fail-closed.
- Investigar documentación pública del fabricante/AOSP, diseños compatibles,
  licencias, estructura de boot/AVB, análisis de políticas SELinux en laboratorio,
  y requisitos de evaluación de una eventual ruta de recuperación.
- Probar identidades de paquetes, recursos, configuración/selección de launcher,
  ciclo de vida, permisos, compatibilidad de API y errores con APK y fixtures.
- Diseñar plan de integración y de pruebas de arranque, recuperación y actualización
  sin emitir un instalador que afirme compatibilidad antes de validar hardware.
- Preservar separación entre insumos OEM y componentes propios; mantener builds y
  reportes deterministas en la medida de lo posible.

No son válidas como sustituto: construir otro launcher aislado, instalar el APK
en un emulador y anunciar una ROM, desactivar AVB/SELinux para obtener un falso
éxito, forzar un resultado en los reportes ni extrapolar firmware de otros modelos.

## P1 — validación de hardware y sistema

Estas tareas se prueban primero sobre stock donde sea viable y luego sobre el
candidato integrado cuando la ruta de firmware esté aprobada. Registrar el build
y entorno de cada ensayo.

| ID | Acción | Aceptación |
|---|---|---|
| H1 | Matriz de periféricos | Pantalla, táctil, botones, carga, Wi-Fi, Bluetooth, GPS, sensores y altavoz/micrófono según capacidades, sin regresiones críticas |
| H2 | Estado del sistema | Suspensión/reativación, reinicios, almacenamiento, recuperación, lifecycle de apps y launcher, accesibilidad |
| H3 | Energía/rendimiento | Comparación documentada con stock en reposo y uso, temperaturas, respuesta y consumo; no inventar objetivos medidos |
| H4 | iPhone físico | Enlace, permisos, estabilidad, ANCS/AMS, desconexión/reconexión, acciones anunciadas, transferencias BLE |
| H5 | HealthKit | Companion firmado e instalado, autorización real, muestras válidas sin duplicados, privacidad, exportación opt-in |
| H6 | Play/Maps/Spotify | Presencia, inicio, instalación/actualización legítima y funcionamiento real donde la certificación/stock lo permita |
| H7 | Herramientas viaje | Gateway vuelos operativo con secretos fuera del APK, datos horarios/moneda correctos, caché/errores offline, sensores físicos en brújula/GPS |

No validar funciones que requieran un sensor inexistente. Caídas, sueño,
SpO2, estrés y audio de llamadas permanecen limitados a capacidades realmente
soportadas; no garantizar funciones clínicas ni emergencias.

## P2 — refinamiento posterior al sistema base

- Pulir interacción, navegación, accesibilidad y personalización con diseño propio.
- Optimizar batería, BLE, latencia, cachés y multimedia después de métricas reales.
- Mejorar integración iPhone dentro de APIs y permisos, según los resultados del
  hardware. HFP/audio solo si se demuestra viabilidad legítima del stack.
- Documentar actualizaciones, migración de datos de usuario y recuperación robusta.

No sumar nuevas apps hasta que no se desplace trabajo de F0–F9. Pagos NFC/Apple Pay,
port de watchOS, suplantación de servicios y copias exactas de diseño están fuera
de alcance.

## Cuándo pedir el reloj físico

Cuando el trabajo offline deje de producir una decisión concreta y comprobable
sobre los gates, pedir únicamente los datos o la prueba específica requerida.
La primera intervención debe ser no destructiva: comprobar una conexión ADB
autorizada; obtener fingerprint, SDK, boot state, slot y capacidades mediante
el diagnóstico. No solicitar que el usuario desbloquee o flashee para poder
seguir investigando. Una vez documentados los requisitos de recuperación,
explicar impactos y pedir autorización específica para cualquier prueba
que escriba un dispositivo.

## Definición de terminado por tarea

- Cambio en repositorio y/o reporte reproducible con SHA/PR.
- Tests pertinentes y evidencia asociada; limitaciones honestas.
- Documentación y estado actualizados; sin regresiones de seguridad o privacidad.
- Si está bloqueado: identificar qué dato/prueba falta, por qué no se puede
  obtener offline, qué se puede hacer en paralelo y qué desbloquea el avance.

El checklist de release incluye confianza independiente del OEM, fingerprint,
layout, runtime APK, SELinux enforcing, AVB, recovery, restauración, arranque
modificado y rollback. Los registros de evidencia son declaraciones que requieren
revisión independiente. No sirven como autorización automática de flash.
