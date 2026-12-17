# Registro de decisiones (ADR ligeros)

Estas decisiones reflejan requisitos expresos y conclusiones técnicas hasta
17/12/2026. Cuando un cambio legítimo las invalide, añadir nueva entrada con
fecha, alternativa, razón, riesgos y evidencia. No reescribir la historia.

## D-001 — El resultado final es una ROM real para el E3
**Origen:** requisito aclarado por el usuario.

Se aceptó prototipar con APK en Wear OS, pero no entregar solamente ese
prototipo. El objetivo es arranque físico del sistema, integración,
instalación y recuperación. Permite separar capas de UX/BLE de la
investigación de firmware. **Consecuencia:** un demo de interfaz o
emulador de APK no es aceptación de la ROM.

## D-002 — Base compatible con Wear OS; ruta de firmware abierta
**Origen:** conservar funciones del hardware y apps nativas.

Se prefiere una estrategia stock-based compatible con el E3 para aprovechar
drivers/vendor y servicios donde sean soportados y legalmente utilizables.
No se afirma que la OEM permita redistribuir o firmar variantes.
Alternativas de base de código abierto requieren un análisis de soporte
real y licencias. La ruta de arranque y base definitiva siguen abiertas.
No usar firmware de otros modelos ni confundir el stock estudiado con
la versión instalada en la unidad.

## D-003 — Experiencia de reloj original
**Origen:** preferencia del usuario por una experiencia tipo Apple Watch.

Se busca facilidad de uso, widgets, esferas, apps y animaciones orientadas
a muñeca, con identidad gráfica propia, iconos originales, patrones
accesibles y sin reproducción exacta de interfaces ni assets de Apple.
No se afirma que RicefishOS sea watchOS ni tenga la marca/certificación Apple.

## D-004 — Interoperabilidad real con iPhone
**Origen:** problema original del proyecto.

Usar interfaces legítimas del stack de iOS/Android: ANCS, AMS, BLE y
HealthKit con consentimiento. Un soporte anunciado por plataforma no es
soporte validado en E3. No usar funciones de Apple no disponibles ni
representar un TicWatch como un Apple Watch. La companion es parte de la
estrategia, no sustituto de una buena UX en el reloj.

## D-005 — Pagos excluidos
**Origen:** instrucción expresa del usuario del 16/12/2026.

NFC/Apple Pay y mecanismos alternativos de pago no forman parte de
RicefishOS. No investigar ni implementar suplantación de Wallet,
certificaciones o almacenamiento seguro de credenciales de pago.

## D-006 — Laboratorio sin redistribución propietaria
**Origen:** estrategia de desarrollo y gestión de riesgos.

OTA original se obtiene temporalmente desde la referencia aprobada,
se identifica por SHA y se analizan imágenes en copias. Publicar únicamente
herramientas, fuentes propias y reportes de evidencia saneados; no binarios
propietarios, llaves ni tokens. Cualquier release exige revisión de licencias
y procedencia.

## D-007 — AVB negativo en modificado es evidencia, no error a ocultar
**Origen:** ensayos de firmware real del 16/12/2026 y CI de v0.31.

La imagen modificada no coincide con autenticación stock. Un resultado
negativo esperado y ligado a bytes exactos indica que la investigación
aisló el cambio; no autoriza ejecutar esa imagen. No deshabilitar la
verificación ni reutilizar firmas stock. Necesitamos una ruta de arranque
legítima que el hardware soporte y restauración comprobada.

## D-008 — Conservar privacidad y capacidades reales
**Origen:** integración de salud y datos de iPhone.

Permisos explícitos y minimización, no registros personales en logs/Git.
Usar sensores reales y gates por capacidades; exportar registros sin
duplicados y con aprobación. No presentar diarios subjetivos como
mediciones clínicas, alertas como garantías ni APIs de simulador como
compatibilidad física.

## D-009 — Priorizar firmware y autonomía responsable
**Origen:** usuario pidió avanzar sin detenerse en listas de pendientes,
sin reloj físico mientras sea posible; el objetivo se corrigió hacia ROM.

Resolver el trabajo desbloqueado, implementar, probar y documentar;
no añadir más apps para simular progreso hacia la ROM. Aceptar trabajo
autónomo en el repositorio, pero separar permisos de desarrollo de
acciones irreversibles en un reloj real. PRs integrables tras revisión,
tests y dependencias. Reportar bloqueos reales y evidencia.

## D-010 — Fuente de verdad por nivel de validación
**Origen:** diferencia demostrada entre aplicación, emulador y arranque.

Los estados son: objetivo, implementado sin prueba, probado con fixtures,
compilado, probado en emulador, probado offline con firmware original,
probado físicamente sobre stock, probado físicamente con ROM integrada,
release validado. No ascender el nivel sin una evidencia verificable
para el mismo dispositivo/build/revisión.
