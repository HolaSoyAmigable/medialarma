# MediAlarma — app Android

App para recordar y registrar la toma de medicamentos. Tiene dos roles: **paciente** (registra sus medicamentos,
horarios y tomas) y **cuidador** (se vincula con pacientes y recibe un aviso si omiten u olvidan una toma).
Funciona sin conexión: todo se guarda primero en el teléfono (Room) y se sincroniza con la API en segundo plano.

API: proyecto `medialarma-api` (Ktor). Contrato en `medialarma-api/src/main/resources/openapi/documentation.yaml`.

## Requisitos

- Android Studio con AGP 9.4, JDK 17+ y el SDK de Android 37 (`compileSdk`/`targetSdk` 37, `minSdk` 26).
- La API corriendo (local o en el servidor).

## URL de la API

| Compilación | URL | Dónde se cambia |
|---|---|---|
| `debug` | `http://10.0.2.2:8080/api/v1/` (la laptop vista desde el emulador) | `app/build.gradle.kts` → `buildTypes.debug` |
| `release` | `https://medialarma.duckdns.org/api/v1/` | `app/build.gradle.kts` → `buildTypes.release` |

En un **teléfono físico** cambia la URL de debug por la IP de la laptop en tu Wi-Fi (por ejemplo
`http://192.168.1.50:8080/api/v1/`); la API debe escuchar en `0.0.0.0` y el firewall de Windows permitir el puerto 8080.

**HTTP en pruebas locales:** solo la variante `debug` permite tráfico sin cifrar, mediante
`app/src/debug/res/xml/network_security_config.xml` (referenciado desde `app/src/debug/AndroidManifest.xml`).
`release` no incluye ese archivo y exige HTTPS.

**Red local (Android 17):** con `targetSdk` 37, Android bloquea por defecto las conexiones a direcciones de la red
local (como `10.0.2.2` o `192.168.x.x`) si la app no tiene el permiso `ACCESS_LOCAL_NETWORK`. El fallo aparece como
un *timeout* al conectar, no como error de HTTP. La variante `debug` declara ese permiso en
`app/src/debug/AndroidManifest.xml` y lo pide al abrir la app: hay que **permitirlo** ("Dispositivos cercanos").
Si lo negaste, actívalo en Ajustes → Apps → MediAlarma → Permisos. `release` usa el dominio público y no lo necesita.

## Cómo ejecutar

1. Levanta la API (ver el README de `medialarma-api`). Comprueba en el navegador `http://localhost:8080/api/v1/health`.
2. Abre esta carpeta en Android Studio y espera el *Gradle Sync*.
3. Elige un emulador (o teléfono) y pulsa **Run** sobre la configuración `app` (variante `debug`).
4. Para probar sin escribir credenciales, usa **Entrar como tester** (solo en debug): entra como paciente
   y, si la cuenta no existe, la crea.
5. Pruebas unitarias: `.\gradlew.bat testDebugUnitTest` (o clic derecho en `app/src/test` → *Run Tests*).

## Arquitectura (MVVM + capas)

```
com.medialarma.app
├── data/           Implementaciones: Room, Retrofit, DataStore, WorkManager, alarmas, push y hardware
│   ├── alarm/      Alarmas exactas por horario, notificación con botones y reprogramación al reiniciar
│   ├── hardware/   Cámara (CameraX), biometría (BiometricPrompt) y acelerómetro (SensorManager)
│   ├── local/      Room (caché sin conexión), DataStore de sesión y de ajustes
│   ├── photo/      Fotos de medicamentos en el almacenamiento interno, pendientes de subir
│   ├── push/       Firebase Cloud Messaging: registro del dispositivo, canal y servicio
│   ├── remote/     Retrofit 3 + kotlinx.serialization + OkHttp (interceptor del token y renovación en 401)
│   ├── repository/ Implementaciones de los repositorios del dominio
│   ├── session/    Entrar y salir de una cuenta (limpieza de datos, alarmas y sincronización)
│   └── sync/       Sincronización en dos fases con la API (WorkManager)
├── di/             Módulos de Hilt (red, datos, repositorios, hardware)
├── domain/         Kotlin puro: modelos, interfaces de repositorio y de hardware, casos de uso, reglas
│   ├── hardware/   Interfaces CameraRepository, BiometricRepository, MotionRepository
│   ├── model/      Medication, Schedule, Intake, Role, LinkedUser, …
│   ├── repository/ Interfaces que implementa data/
│   ├── schedule/   Cálculo de tomas del día, cumplimiento, ventana de "agitar para confirmar"
│   └── usecase/    Un caso de uso por acción (los ViewModels solo usan estos)
└── presentation/   Compose + ViewModels con @HiltViewModel, por pantalla
```

- **Inyección de dependencias:** Hilt (`@HiltAndroidApp`, `@AndroidEntryPoint`, `@HiltViewModel`, módulos en `di/`).
  `SyncWorker` y los `BroadcastReceiver` piden sus dependencias con un `@EntryPoint`.
- **ViewModels:** solo reciben casos de uso (`domain/usecase`), nunca repositorios.
- **Sin conexión:** Room guarda medicamentos, horarios y tomas; cada cambio queda pendiente hasta que
  `SyncManager` lo envía. Las fotos se guardan como archivo y se suben (PUT `/medications/{id}/photo`) al sincronizar.
- **Versiones:** todas en el catálogo `gradle/libs.versions.toml`.

## Diseño de la interfaz (Figma)

Las pantallas siguen el archivo de Figma del proyecto (páginas "📱 Pantallas", "🧩 Componentes" y
"📘 Guía de estilo"), pensado para personas mayores: Diseño Centrado en el Usuario, accesible y ergonómico.

- **Tema** (`presentation/theme/`): paleta fija de Figma (primario `#00696D`, fondo `#F4F7F7`, estados tomada,
  atrasada, omitida y olvidada), sin colores dinámicos ni modo oscuro porque los contrastes (AA/AAA) se
  verificaron solo con esa paleta. Escala tipográfica ampliada: texto base de 18 sp y nunca menos de 16 sp.
- **Componentes** (`presentation/common/DesignSystem.kt`): `MaTopBar` (título de 28 sp y Atrás de 56 dp),
  `MaDateField` (en `DateField.kt`: campo que abre un calendario y muestra la fecha como 30/11/2026),
  `MaButton` (56 dp de alto; Primario, Secundario, Tonal, Texto y Peligro), `MaTextField` (etiqueta arriba,
  caja de 60 dp, borde de 3 dp al enfocar o con error y mensaje con icono), `MaCard`, `MaBanner`, `StatusChip`
  (estado con icono + texto + color), `SwitchRow`, `Avatar`, `ConfirmDialog` y la barra inferior con iconos de
  28 dp y etiquetas siempre visibles.
- **Iconos:** `material-icons-extended` (medicina, cámara, vibración, deshacer, sincronizar…).
- Las barras del sistema usan iconos oscuros siempre, aunque el teléfono esté en modo oscuro.

Diferencias con Figma que se dejaron a propósito:

- Los días de la semana usan **X** para miércoles (Figma muestra "M M"), para no confundirlo con martes.
- La lista de medicamentos no muestra los horarios de cada uno, la tarjeta de paciente no muestra "1 toma omitida
  hoy" y "Sincronizar ahora" no muestra la hora de la última sincronización: esos datos no llegan a esas pantallas.
- En el detalle del paciente no está el botón "Llamar": la app no tiene el teléfono del paciente.

## Roles y navegación

| Rol | Pestañas | Qué puede hacer |
|---|---|---|
| Paciente | Hoy · Medicinas · Historial · Perfil | Medicamentos con foto, horarios, instrucciones e inventario; medicamentos "solo cuando lo necesito"; alarmas con re-aviso; registrar tomas (botones, notificación o agitando); historial, cumplimiento y reporte PDF para el médico; teléfono en el perfil; generar código para su cuidador |
| Cuidador | Pacientes · Perfil | Vincular pacientes con su código de 6 caracteres; ver su cumplimiento y sus tomas de 7 días; recibir push cuando omiten u olvidan una toma; llamar al paciente (desde la lista, el detalle o el propio push) |

La navegación se elige según el rol guardado en la sesión. Cada rol tiene su propio `NavHost`: al iniciar o
cerrar sesión (o si la API responde 401 y no se puede renovar el token) la pila anterior desaparece, así que
**Atrás** no regresa a pantallas de otra sesión. Al cerrar sesión se borran tokens, datos locales, fotos,
alarmas y la sincronización programada, y se da de baja el dispositivo para push.

**Contáctame** está en el login y en Perfil: envía el formulario a la API (`POST /contact`) y además abre
correo (`mailto:`), marcador (`tel:`) o WhatsApp (`wa.me`) con Intents implícitos. Cambia los datos de
contacto en `res/values/strings.xml` (`contact_email`, `contact_phone`, `contact_whatsapp`).

## Funciones de seguimiento

- **Re-aviso.** Si una toma no se confirma, la alarma vuelve a sonar a los **15 y 30 minutos** ("Recordatorio: …").
  A los **45 minutos** se registra como olvidada (`MISSED`); al sincronizar, la API avisa a los cuidadores. Si la
  toma se registra antes, los re-avisos se cancelan solos. Lógica en `domain/schedule/ReminderPlanner.kt`; el
  `AlarmScheduler` programa siempre lo más próximo entre el siguiente re-aviso y la siguiente toma.
- **Inventario.** Opcional por medicamento: pastillas que quedan y umbral de aviso (5 por defecto). Cada toma
  marcada como tomada descuenta una (deshacer la devuelve) y, al llegar al umbral, sale una notificación en el canal
  "Inventario". En el detalle, **Compré más** suma unidades. Las tarjetas muestran "Quedan N" cuando hay pocas.
- **Solo cuando lo necesito.** Medicamentos sin horario ni alarmas (por ejemplo, para el dolor), con máximo diario
  opcional. Aparecen en **Hoy** con "Tomé una ahora", la última hora y aviso al llegar al máximo. No cuentan para
  el cumplimiento (ni en el teléfono ni en la API).
- **Instrucciones.** Chips fijos: con alimentos, en ayunas, antes de dormir, con agua, sin lácteos. Se muestran en
  la tarjeta de Hoy, en el detalle y en la notificación de la alarma.
- **Reporte para el médico.** En **Historial**, "Reporte para el médico (PDF)" genera en el teléfono (sin
  internet) un PDF del rango elegido: cumplimiento, medicamentos con horarios e instrucciones, y tomas no
  realizadas. Se comparte con el menú del sistema (WhatsApp, correo, Drive) mediante un `FileProvider`.
- **Llamar al paciente.** El paciente puede guardar su teléfono en Perfil (opcional, 7 a 15 dígitos). El cuidador
  ve un botón para llamar en la lista de pacientes y en el detalle, y el push de toma no realizada trae la acción
  **Llamar**. Se abre el marcador (`ACTION_DIAL`), así que no hace falta el permiso `CALL_PHONE`.

La base de datos Room está en la versión 3 (`MIGRATION_2_3` agrega las columnas nuevas sin borrar datos).

## Hardware

Cada sensor está detrás de una interfaz del dominio (`domain/hardware`), con su implementación en
`data/hardware`, inyectada por Hilt y usada a través de casos de uso.

| Hardware | Proceso de negocio | Permiso | Liberación |
|---|---|---|---|
| Cámara (CameraX) | Foto de la caja al registrar o editar un medicamento ("Guardar y tomar foto" o "Agregar foto"); se sube al servidor | `CAMERA` en tiempo de ejecución, pedido en la pantalla de la cámara; si se niega para siempre se ofrece **Abrir ajustes** | `unbindAll()` al salir de la pantalla |
| Biometría (BiometricPrompt) | Bloqueo de la app del paciente o cuidador (Perfil → *Bloqueo con huella o rostro*); vuelve a pedirse tras 1 min en segundo plano | `USE_BIOMETRIC` (normal); si no hay huella registrada se manda a Ajustes | El diálogo se cancela si se sale de la pantalla |
| Acelerómetro (SensorManager) | En **Hoy**, agitar el teléfono marca como tomada la toma pendiente más cercana (±60 min), con opción de deshacer | No requiere | El sensor solo escucha con la pantalla en primer plano (`repeatOnLifecycle(RESUMED)`) |

Notificaciones (`POST_NOTIFICATIONS`, Android 13+): se piden en contexto (paciente en **Hoy**, cuidador en
**Pacientes**), con el mismo manejo de negación permanente.

## Notificaciones push (Firebase)

La app ya está lista, pero **compila y funciona sin Firebase**. Para activarlo:

1. En la [consola de Firebase](https://console.firebase.google.com/) crea un proyecto y agrega una app Android
   con el paquete `com.medialarma.app`.
2. Descarga `google-services.json` y colócalo en `app/` (no lo subas a un repositorio público).
3. Haz *Gradle Sync*: el plugin `com.google.gms.google-services` se aplica solo si el archivo existe.
4. En la API configura `FIREBASE_CREDENTIALS` con la cuenta de servicio (ver `medialarma-api/docs/DESPLIEGUE.md`).
   **La cuenta de servicio nunca va en la app.**

Flujo: al iniciar sesión la app registra su token (`POST /devices`); al cerrar sesión lo da de baja
(`DELETE /devices/{token}`). Cuando un paciente registra una toma como omitida u olvidada, la API envía un push a
sus cuidadores en el canal propio `caregiver_alerts` ("Avisos de pacientes"). Al tocarlo se abre el detalle de
ese paciente.

## Uso sin conexión

- Todo se lee y se guarda en Room. Crear, editar, borrar, registrar tomas y tomar fotos funciona sin internet.
- Los cambios quedan pendientes y **WorkManager** los envía en cuanto hay conexión (y cada hora); luego trae lo
  que cambió en el servidor con `updatedSince` = última sincronización − 5 s, como pide el contrato.
- Si la API rechaza un cambio de forma definitiva (por ejemplo, una toma duplicada desde otro teléfono o una foto
  inválida), se descarta el cambio local y se vuelve a descargar ese recurso.
- Las estadísticas usan la API; sin conexión o con tomas sin enviar se calculan en el teléfono con la misma fórmula.
- Perfil, vínculos con cuidadores/pacientes y Contáctame necesitan conexión. Solo las cuentas de paciente se
  sincronizan (el cuidador consulta a sus pacientes en línea).
- Al cerrar sesión se borran los datos locales, incluidos los cambios sin sincronizar. Si se entra con otra
  cuenta, los datos de la anterior se borran antes de mostrar nada.

## Permisos

| Permiso | Para qué |
|---|---|
| `POST_NOTIFICATIONS` | Avisos de las tomas (paciente) y de los pacientes (cuidador). Se pide en contexto (Android 13+). |
| `SCHEDULE_EXACT_ALARM` | Que el aviso suene a la hora exacta (Ajustes > Alarmas y recordatorios; la pantalla Hoy lleva ahí). |
| `CAMERA` | Foto del medicamento. Se pide al abrir la cámara. |
| `USE_BIOMETRIC` | Bloqueo con huella o rostro (permiso normal, no se pide). |
| `RECEIVE_BOOT_COMPLETED` | Reprogramar las alarmas al reiniciar el teléfono. |
| `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE` | Vibración del aviso y sincronización. |

## Cuenta de tester (solo debug)

En el login de las compilaciones debug aparece **Entrar como tester**, con la cuenta de `app/build.gradle.kts`
(`TESTER_EMAIL` y `TESTER_PASSWORD`, por defecto `tester@medialarma.test`). Si no existe, se registra como
paciente. En release esos valores están vacíos y el botón no aparece.

## Compatibilidad con la API

- La contraseña se valida igual que en la API: de 8 a 72 bytes en UTF-8 (la ñ y los acentos cuentan como 2).
- Al registrarse se envían el rol y la zona horaria del teléfono (solo si es un identificador IANA válido).
- La sesión (tokens y rol) se guarda en DataStore. Una sesión guardada por una versión sin roles pide volver a entrar.
- Todos los textos están en `res/values/strings.xml`; los ViewModels los preparan con `UiText`.

## Pruebas

`app/src/test` (JVM, sin emulador), con repositorios falsos en `testutil/Fakes.kt`:

- `domain/usecase/UseCasesTest`: tomas del día, registrar/omitir, ventana de agitar, máximo de horarios,
  tester, rol en el registro, normalización del código, contacto.
- `domain/schedule/*`: cálculo de tomas, cumplimiento, días de la semana, plan de hoy, re-aviso
  (`ReminderPlannerTest`) e inventario, "según necesidad" e instrucciones (`AsNeededAndStockTest`).
- `domain/usecase/NewFeaturesUseCasesTest`: "Tomé una ahora" y su máximo, deshacer, "Compré más", armado del
  reporte PDF y validación del teléfono.
- `presentation/*`: Login, formulario de medicamento (incluye "Guardar y tomar foto"), horario, Hoy (agitar),
  pacientes, contacto y sesión (bloqueo biométrico).
