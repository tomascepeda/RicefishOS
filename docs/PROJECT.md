# RicefishOS — intención, producto y alcance

**Responsable:** Tomás Cepeda · **Repositorio:** [tomascepeda/RicefishOS](https://github.com/tomascepeda/RicefishOS) · **Dispositivo objetivo:** Mobvoi TicWatch E3 (`ricefish`).

## 1. Problema que queremos resolver

El propietario de un TicWatch E3 con plataforma Qualcomm Snapdragon Wear 4100
describió una integración insuficiente con iPhone, especialmente tras el paso
a Wear OS 3.5. Quiere conservar su hardware y las aplicaciones útiles del reloj,
pero obtener una experiencia cotidiana mucho mejor con su iPhone. El modelo del
reloj está identificado; la versión y fingerprint actualmente instaladas en su
unidad deben medirse, no inferirse a partir de la OTA investigada.

La iniciativa nació el 16/12/2026 como investigación de un sistema para ese reloj.
Su orientación quedó aclarada explícitamente cuando se comprobó que el primer
resultado era una aplicación sobre Wear OS: **el entregable final debe ser una ROM
arrancable y recuperable para el hardware real**, no solamente la interfaz de una app.

## 2. Visión

Un reloj cuyo entorno RicefishOS se pueda usar como sistema principal, con una
interfaz original, consistente y rápida para pantallas pequeñas, herramientas de
uso diario y viaje, una integración práctica y consentida con iPhone y conservación
de las capacidades de hardware y ecosistema Android que sean legal y técnicamente
viables.

La estrategia de base es firmware Wear OS/Android compatible con el E3 para
aprovechar los drivers y la infraestructura del fabricante donde sea posible.
La decisión exacta entre modificar una distribución stock autorizada, una base
compatible de código abierto u otra vía depende de evidencia sobre boot,
particiones, licencias, servicios y recuperación. No se ha elegido una imagen
flasheable ni se ha demostrado una vía de arranque alternativa.

## 3. Requisitos de producto

| Área | Intención final | Límites / validación |
|---|---|---|
| Sistema | Arrancar RicefishOS como entorno del reloj, no abrirlo manualmente como app | Imagen propia compatible, instalación/actualización/recuperación probadas |
| Interfaz | Esfera, navegación, apps, accesos rápidos, widgets, notificaciones, animación fluida | Diseño original, accesible y visualmente diferenciado; sin assets propietarios |
| iPhone | Emparejamiento fiable, notificaciones, música, acciones y herramientas entre dispositivos | Solo protocolos/APIs soportados; no afirmar compatibilidad universal |
| Salud y actividad | Pasos, ejercicio, pulso, GPS y otros sensores reales; exportación consentida a Salud | Datos reales, permiso explícito, sin duplicados; detectar capacidades y limitaciones |
| Ecosistema | Preservar acceso a Google Play, Maps, Spotify y otras apps compatibles | Comprobar tienda, descarga, apertura y funcionamiento en firmware real; no suplantar certificación |
| Utilidades | Calculadora, reloj mundial dual, divisas y herramientas para viajar | Offline cuando sea viable, información de antigüedad/fuente, sin falsas actualizaciones en tiempo real |
| Privacidad | Datos privados en el dispositivo, transferencia explícita y por canal protegido | Nada personal en repositorio, logs o artefactos; permisos mínimos |
| Experiencia | Preparación sencilla, sistema estable, batería/sensores y recuperación | Medir en hardware, no extrapolar del emulador |

### Utilidades de viaje previstas

El prototipo incluye, con distintos grados de implementación y validación,
calculadora decimal, reloj mundial dual, divisas con caché, consultas y seguimiento
de vuelos (gateway y credenciales necesarios), pronóstico/AQI, traducción con
modelos descargables y frases offline, pasajes/QR privados, gastos multicurrency,
brújula, ubicación de hotel, itinerario, tarjeta de emergencia configurada,
conversión de unidades, propinas/cuentas, jet lag y Travel Mode. Algunas dependen
de Internet o permisos/sensores reales. Son capacidades de producto, **no sustituyen
el desarrollo del sistema base**.

## 4. Qué no es RicefishOS

- No es watchOS de Apple ni un port binario de watchOS. La referencia original del
  usuario era la experiencia de uso de Apple Watch; la implementación será propia,
  no idéntica ni basada en assets propietarios.
- No es un Apple Watch emparejado como tal ni garantiza paridad con sus servicios.
- **Pagos NFC y Apple Pay están excluidos** por decisión del usuario. No forman parte
  de la hoja de ruta.
- No pretende saltarse certificaciones, firmas, controles de seguridad, licencias
  ni permisos del fabricante/plataformas.
- No es una ROM general para otros TicWatch ni autoriza flashear imágenes de otro modelo.
- No es un dispositivo médico ni una garantía de detección de caídas/emergencias.

## 5. Qué significa éxito

1. Build reproducible, identidad de dispositivo y procedencia de cada insumo verificadas.
2. Ruta de instalación autorizada y recuperación a stock comprobada, con gestión
   correcta de AVB, SELinux y rollback.
3. Arranque real del sistema RicefishOS en E3 con entorno de sistema integrado.
4. Pruebas verificables de pantalla, táctil, botones, Bluetooth/Wi-Fi, sensores,
   carga, suspensión, estabilidad, temperatura y batería; sin regresiones críticas.
5. iPhone y apps compatibles comprobados en dispositivos reales, con límites publicados.
6. Entrega documentada de componentes propios, versión, hashes y procedimiento
   de instalación/actualización/recuperación validado.

La APK es una etapa razonable de prototipado, la integración offline una etapa de
investigación, y un build verde una evidencia específica. Ninguna, aislada, cumple
estos criterios de release.

## 6. Prioridad acordada

Continuar mientras sea posible sin el reloj físico y trabajar de manera autónoma.
Una vez que el prototipo resultó suficientemente amplio, se priorizó avanzar hacia
la ROM y no seguir agregando aplicaciones. Si una tarea requiere el E3 conectado,
registrar exactamente qué evidencia falta y avanzar con trabajo independiente
que reduzca ese bloqueo. No prometer un firmware funcionando hasta demostrarlo.

## 7. Documentación canónica

| Documento | Contenido |
|---|---|
| [AGENTS.md](../AGENTS.md) | Instrucciones de trabajo para Codex y otros agentes |
| [PROJECT_STATUS.md](PROJECT_STATUS.md) | Estado fechado, ramas, resultados y límites |
| [HISTORY.md](HISTORY.md) | Historia, fases y decisiones de evolución |
| [ARCHITECTURE.md](ARCHITECTURE.md) | Componentes, datos técnicos, firmware y límites de integración |
| [ROADMAP.md](ROADMAP.md) | Pendientes priorizados y criterios de aceptación |
| [DECISIONS.md](DECISIONS.md) | Registro de decisiones y alternativas |
| [ENGINEERING.md](ENGINEERING.md) | Entorno, validación, integración y reglas de entrega |
| [CODEX_INIT.md](CODEX_INIT.md) | Prompt para inicializar/retomar el trabajo en Codex |

Los documentos específicos existentes (por ejemplo, `docs/hardware.md`,
`docs/firmware-lab.md`, `docs/verified-boot.md`, `docs/travel-suite.md`) siguen
siendo referencia de implementación de su rama. Consultar siempre la rama real.
