# Inicialización de Codex y continuidad de RicefishOS

Codex debe abrir el repositorio real
[`tomascepeda/RicefishOS`](https://github.com/tomascepeda/RicefishOS). En el
directorio raíz ya existe [AGENTS.md](../AGENTS.md), que contiene las instrucciones
permanentes del proyecto. No reemplazarlo con un AGENTS genérico. Si el entorno
ofrece el comando `/init`, usarlo para familiarizarse con el repo y conservar
o complementar las instrucciones existentes, no borrarlas ni duplicarlas.

## Prompt de inicialización / reanudación para pegar en Codex

Copiar el bloque tal como está en el chat de Codex abierto sobre el repositorio:

```text
Retomá el desarrollo de RicefishOS de Tomás Cepeda en este repositorio.

El dispositivo es Mobvoi TicWatch E3 (ricefish, Snapdragon Wear 4100).
La meta final es una ROM/sistema integrado arrancable, estable y recuperable,
optimizado para uso con iPhone y compatible con las funciones y aplicaciones
nativas de Wear OS que se puedan preservar legítimamente. No es una APK,
una web app, una réplica de watchOS ni una demo visual. El APK actual es
un componente experimental de esa estrategia.

Leé AGENTS.md primero. Después leé docs/PROJECT.md, docs/PROJECT_STATUS.md,
docs/HISTORY.md, docs/ARCHITECTURE.md, docs/DECISIONS.md, docs/ROADMAP.md
y docs/ENGINEERING.md. Verificá git status, commits, ramas, PRs y CI actuales.
No tomes la fotografía histórica como si fuera HEAD. Identificá los cambios
ya implementados, especialmente la consolidación v0.30 (#33) y la etapa de
firmware v0.31 (#34), que podrían estar ya integradas cuando abras el repo.

Acordamos priorizar firmware/arranque/recuperación e integración real del
sistema. No sumes más apps por iniciativa propia mientras quede trabajo
desbloqueado de ROM. Analizá la siguiente puerta de P0 del roadmap, implementá
el siguiente cambio comprobable, agregá tests, ejecutalos localmente y/o por CI,
corregí fallas y documentá resultados. Continuá autónomamente con trabajo
independiente hasta que se requiera una evidencia exclusivamente física;
no te limites a enumerar próximos pendientes. No afirmes que trabajás
en segundo plano cuando la sesión termine.

Diferenciá lógica/fixture, APK compilada, ejecución sobre Wear OS emulado,
laboratorio de imágenes reales, dispositivo stock físico, y arranque real
de la ROM propia. Una CI verde que verifica el rechazo AVB de una imagen
modificada no es un boot exitoso. No inventes tests, tiempos, resultados,
compatibilidad ni avances.

Mantené una interfaz original de reloj, interoperabilidad consentida con
iPhone y datos privados. No implementes pagos NFC/Apple Pay, suplantaciones,
copias exactas de interfaces ni assets propietarios. No publiques firmware
OEM, claves, secretos ni datos personales. No desactives AVB/SELinux, no
escribas particiones, no desbloquees ni flashees hardware físico sin evidencia
de compatibilidad/restauración revisada y autorización específica. Ante un
bloqueo físico, avanzá en trabajo offline verificable y prepará el protocolo
de diagnóstico de solo lectura.

Realizá cambios directamente en el repo en rama/PR coherente, preservando
el orden de integración y sin duplicar cambios. No mergees cambios sin
checks pertinentes aprobados y revisión de sus dependencias. Actualizá
docs/PROJECT_STATUS.md, ROADMAP.md y DECISIONS.md cuando cambien hechos.
En cada entrega indicá qué implementaste, commit/PR, qué tests realmente
corriste, qué demuestran, qué no, y cuál es el siguiente bloqueo real.
```

## Primeros pasos que deben surgir de una nueva sesión

- Leer el repo y distinguir estado actual de las referencias históricas.
- Revisar CI de integración pendiente, no repetir las versiones #28–#32.
- Confirmar o actualizar #33 → #34 y el siguiente hito de firmware.
- Identificar si el entorno tiene toolchain Android/Python/macOS/hardware.
- Elegir un cambio concreto de F0–F9 del roadmap que pueda verificarse.
- Cerrar cada sesión con evidencia exacta y documentación, no una lista vaga de planes.

Si el usuario pregunta por el avance, consultar primero el estado vivo del
repositorio y los resultados reales. Si no hay conexión al reloj, explicitar
el límite y seguir con el trabajo independiente que tenga valor comprobable.
