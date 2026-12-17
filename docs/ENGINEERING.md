# Guía de ingeniería y validación

## 1. Entorno

| Requisito | Uso |
|---|---|
| Git + acceso al repositorio | Ramas, PRs y CI |
| JDK 17, Gradle 8.9 | Módulo Android; CI configura versiones |
| Android SDK 35, build-tools 35.0.0 | Compilar y comprobar APK. SDK mínimo depende de versión |
| Python 3.11+ | Herramientas firmware (file_digest en las ramas recientes), tests |
| `requirements-firmware.txt`, e2fsprogs | Dependencias y análisis ext4 offline (debugfs/e2fsck) |
| Emulador Wear OS compatible | Smoke test de aplicación; no emula bootchain E3 |
| macOS + Xcode + XcodeGen | Generar y compilar companion iOS; Swift tests |
| ADB y TicWatch E3 autorizado | Diagnóstico real, pruebas de app y, bajo gates separados, hardware |
| iPhone compatible y cuenta de desarrollo | Firma, permisos, pruebas reales BLE/HealthKit |
| Gateway de vuelos | Opcional para proveedor; credenciales en servidor, no en cliente |

## 2. Arranque de trabajo reproducible

```sh
git status --short --branch
git log -5 --oneline
git remote -v
python3 -m pip install -r requirements-firmware.txt
bash tools/test.sh
gradle --no-daemon :watch:assembleDebug
```

No asumir que todos los comandos estarán disponibles en un entorno remoto:
si falta Gradle/SDK/macOS/hardware, ejecutar tests independientes posibles y
usar CI para los restantes. Reportar qué no se pudo ejecutar. Evitar
descargar dependencias de fuentes desconocidas; usar configuración del repo.

La suite `tools/test.sh` ejecuta Java puro y unittest de Python. Los cambios
recientes añaden regresiones de firmware. Para ejecutar Python:

```sh
python3 -m unittest discover -s tests -p 'test_*.py' -v
```

El output de build es `watch/build/outputs/apk/debug/watch-debug.apk`.
El workflow Android publica APK y manifiesto de build con SHA/versión.
Un APK debug no equivale a una ROM ni a un APK firmado como sistema.

### iOS

```sh
swift test --package-path ios
(cd ios && xcodegen generate)
xcodebuild -project ios/RicefishCompanion.xcodeproj -scheme RicefishCompanion -sdk iphonesimulator -configuration Debug CODE_SIGNING_ALLOWED=NO build
```

Para dispositivo real usar firma/capabilities apropiadas y pruebas consentidas,
no usar el resultado de simulador como evidencia de BLE, HealthKit o sensores.

## 3. Pruebas de aplicación

En la rama que incluya el helper, usar un emulador Wear OS ya ejecutándose:

```sh
bash tools/wear_emulator_smoke.sh watch/build/outputs/apk/debug/watch-debug.apk emulator-5554
```

Verificar serial de emulador y tipo Wear (helper rechaza dispositivo físico).
El smoke compara/usa el APK del build, inicia dashboard y comprueba actividad
resumida. Añadir pruebas específicas cuando se modifique una función;
no ampliar claims sobre integración del sistema.

Para pruebas manuales sobre stock seguir [hardware.md](hardware.md). Solo
instalaciones/acciones ordinarias de aplicación con autorización del usuario;
no resetear emparejamientos funcionales innecesariamente. Todo test físico debe
tener build, procedimiento, resultado y salida saneada.

## 4. Laboratorio de firmware

Usar flujo existente en `.github/workflows/stock-image-lab.yml` cuando esté
disponible en la rama, en vez de improvisar descarga/paquete. Trabaja con
archivos locales desechables y reportes de investigación, sin escritura al reloj.

- **Prototype CI:** lógica, APK y, en revisiones correspondientes, smoke de app.
- **iOS companion CI:** Swift y build para simulador.
- **Real stock image lab:** OTA fijada, firma frente a catálogo, reconstrucción
  offline, ext4, inserción de APK en copia, comparación AVB y binding de hashes.
  Un lab verde documenta el rechazo de autenticación stock sobre la copia modificada.
- **Gate de release:** `tools/release_gate.py` evalúa evidencia declarada de
  varios requisitos; plantilla intencionalmente incompleta.

Seguir los reportes y logs de cada workflow; no inferir éxito a partir del nombre
del artefacto o un indicador aislado. Las evidencias están ligadas a commits y
pueden expirar. Guardar reportes saneados y referencias, no imágenes de terceros.

### Diagnóstico físico (solo lectura) en v0.31

Primero comprobar que se dispone de la implementación de #34. Con exactamente un
E3 autorizado y no conectando otros dispositivos:

```sh
python3 tools/firmware_preflight.py > ricefish-preflight.json
```

Revisar el JSON local antes de compartir; no transmitir serial ni datos de usuario.
Código 0 significa observaciones limitadas completas, 1 desconocido/mismatch,
2 diagnóstico inválido. Comparar con el fingerprint y capacidades de la muestra
investigada. Un resultado completo NO autoriza flash ni establece layout de
partición definitivo. Si se usa una rama anterior, el diagnóstico básico
`tools/device_report.py` documentado en hardware.md lee seis propiedades.

## 5. PRs y continuidad

- Comprobar el branch y las instrucciones vigentes antes de trabajar. No abrir
  nuevas versiones artificiales ni duplicar PR ya consolidadas.
- Separar cambios pequeños por propósito, describir documentación/implementación
  y resultado, incluir tests/repro.
- Integrar #33 antes que #34 y revisar la base tras cada merge. Si la rama ya
  fue integrada, partir de main actualizado; cerrar PRs redundantes solamente
  tras confirmar que contienen exactamente los cambios consolidados.
- Tests, firmware y compatibilidad se mantienen como checks independientes. Una
  CI cancelada debe reintentarse o explicarse, no considerarse prueba verde.
- No afirmar que un cambio está en main sin verificar Git/PR mergeado.
- Antes de merge: diff revisado, CI pertinente aprobada, no secretos/binarios
  OEM, dependencias integradas, documentación de límites. No force-push.
- Antes de release ROM: cumplir todos los gates del roadmap y review explícito.
  No tratar la autorización previa de desarrollo como permiso irreversible para hardware.

## 6. Formato de evidencia recomendado

Para cada ejecución o handoff, registrar:

```text
Fecha y zona:
Commit / PR / run:
Objetivo y target:
Entorno: fixture | local | CI | emulador Wear OS | simulador iOS |
         stock físico | ROM física
Inscripciones de build: versión / SDK / fingerprint (cuando corresponda)
Comando o caso de prueba:
Resultado: aprobado | fallo | cancelado | pendiente | desconocido
Evidencia saneada: enlace, hash o reporte
Qué demuestra:
Qué NO demuestra:
Bloqueador y siguiente cambio comprobable:
```

No publicar datos personales ni salidas ADB completas. Utilizar reportes JSON
saneados; evitar imprimir secretos y preservar permisos mínimos.
Actualizar [estado de proyecto](PROJECT_STATUS.md), [roadmap](ROADMAP.md) y
[decisiones](DECISIONS.md) al cambiar un hecho relevante.
