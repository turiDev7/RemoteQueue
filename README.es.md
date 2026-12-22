# RemoteQueue

Controla la sala y la elección de campeones o agentes de **League of Legends** y **VALORANT** desde Android. RemoteQueue conecta el móvil con el cliente del PC mediante un puente local de Windows.

[Read in English](README.md)

Consulta [Seguridad](SECURITY.md) para conocer las medidas de vinculación, actualización y revisión antivirus.

La aplicación está diseñada para la fase previa a la partida. El cliente del juego sigue ejecutándose en el PC y determina qué acciones están disponibles.

**Versión 0.8.4** · Android 8 o posterior · Windows x64

## Capturas

### Windows

#### Conexión

<img src="docs/screenshots/v084-windows-es-connection.png" width="850" alt="Conexión">

#### Ajustes

<img src="docs/screenshots/v084-windows-es-settings.png" width="850" alt="Ajustes">

#### Desarrollador

<img src="docs/screenshots/v084-windows-es-developer.png" width="850" alt="Desarrollador">

### Android

| Inicio y vinculación |
| --- |
| <img src="docs/screenshots/v084-es-start.png" width="230" alt="Inicio y vinculación"> |

#### League of Legends

| Sala | Menú de modos | Confirmación |
| --- | --- | --- |
| <img src="docs/screenshots/v084-es-league-lobby.png" width="230" alt="Sala"> | <img src="docs/screenshots/v084-es-league-modes.png" width="230" alt="Menú de modos"> | <img src="docs/screenshots/v084-es-league-ready.png" width="230" alt="Confirmación"> |

| Selección de campeón | Campeones | Páginas de runas |
| --- | --- | --- |
| <img src="docs/screenshots/v084-es-league-draft-sequential.png" width="230" alt="Selección de campeón"> | <img src="docs/screenshots/v084-es-league-champions.png" width="230" alt="Campeones"> | <img src="docs/screenshots/v084-es-league-runes.png" width="230" alt="Páginas de runas"> |

| Crear página de runas | Editor de runas |
| --- | --- |
| <img src="docs/screenshots/v084-es-league-create-rune.png" width="230" alt="Crear página"> | <img src="docs/screenshots/v084-es-league-rune-editor.png" width="230" alt="Editor de runas"> |

#### VALORANT

| Sala | Menú de modos | Búsqueda |
| --- | --- | --- |
| <img src="docs/screenshots/v084-es-valorant-lobby.png" width="230" alt="Sala"> | <img src="docs/screenshots/v084-es-valorant-modes.png" width="230" alt="Menú de modos"> | <img src="docs/screenshots/v084-es-valorant-queue.png" width="230" alt="Búsqueda"> |

| Elección de agente | Colección | Aspectos |
| --- | --- | --- |
| <img src="docs/screenshots/v084-es-valorant-select.png" width="230" alt="Elección de agente"> | <img src="docs/screenshots/v084-es-valorant-collection.png" width="230" alt="Colección"> | <img src="docs/screenshots/v084-es-valorant-skins.png" width="230" alt="Aspectos"> |

Las capturas de Android proceden de las demos locales en el emulador. Windows muestra el estado conectado, sin códigos de vinculación activos.

## Qué puedes hacer

- **Historial y rango** — Consulta partidas recientes y el rango competitivo de League o VALORANT. Las demos incluyen datos de ejemplo.
- **Widget de Android** — Añade RemoteQueue desde los widgets de la pantalla de inicio. Puedes cambiar su tamaño y abrir el diagnóstico de conexión.
- **Reconexión** — La app reintenta conectar al PC guardado cuando cambia la red e informa de problemas de red, respuesta o vinculación. Android puede suspender el trabajo en segundo plano.
- **Conexión** — Vincula Android al puente de Windows mediante QR o PIN en la red privada. Reconecta un PC guardado o desconecta el móvil y genera códigos nuevos.
- **League** — Crea salas, invita amigos, busca partidas y responde a confirmaciones. Busca campeones, preselecciona, veta y fija cuando la fase lo permita. Consulta turnos, chat e intercambios disponibles de rol y orden.
- **Modos de League** — Swiftplay configura campeones y hechizos en la sala. Classic utiliza su catálogo y preferencias de posición. ARAM y ARAM Mayhem muestran las elecciones y la reserva para intercambiar campeones, sin filtros de rol ni equipo rival.
- **Configuración de League** — Cambia hechizos, consulta la página de runas equipada, crea o edita páginas y selecciona aspectos disponibles. Los favoritos del cliente se marcan cuando hay datos disponibles.
- **Avisos** — Activa los avisos de League para recibir notificaciones al encontrar partida y durante la Selección de campeón. Se retiran al salir de cada fase. Puedes aceptar o rechazar manualmente. Android puede limitar la actividad en segundo plano.
- **VALORANT** — Elige una cola disponible, invita amigos, busca o cancela y selecciona y fija agentes manualmente. Consulta los agentes elegidos por tus aliados y equipa variantes de armas que poseas cuando el cliente lo permita.
- **Windows** — Consulta el estado de conexión, desconecta dispositivos, cambia el idioma y gestiona las actualizaciones. Minimizar a la bandeja al cerrar está activado por defecto y se puede desactivar.
- **Idioma** — Android y Windows recuerdan por separado la elección entre español e inglés.

Las acciones dependen del cliente, la región y la fase de la sesión. Las demos reproducen los controles localmente sin modificar cuentas.

Pulsa la bandera en Android para cambiar de idioma. En Windows, usa el selector de la barra lateral o de Ajustes. En la bandeja puedes activar o desactivar las actualizaciones automáticas. Android solicita confirmación del sistema para instalar una actualización.

## Cómo conectar

1. Descarga `DraftLink.apk` y `DraftLink-Windows.zip` desde [Releases](https://github.com/turiDev7/RemoteQueue/releases) cuando haya una versión publicada. Si todavía no hay releases, compila ambos paquetes siguiendo las instrucciones de desarrollo.
2. Extrae **todo** `DraftLink-Windows.zip` y ejecuta `DraftLink.exe` desde la carpeta portable. Abre el juego elegido en el PC.
3. Haz doble clic en el icono de la bandeja de Windows para ver el QR y el PIN.
4. Instala el APK en Android y permite la instalación desde esa fuente si se solicita. Escanea el QR o introduce el PIN de ocho cifras. Ambos dispositivos deben estar en la misma red privada.
5. Con la opción de bandeja activada, cierra la ventana de Windows para dejar el puente en la bandeja. Hacer clic fuera de la ventana no la minimiza. Android reconecta cuando es posible.

Si falla el PIN, prueba el QR y comprueba la red privada y el firewall. Los códigos caducan. Generar códigos nuevos invalida la vinculación anterior. No abras puertos en el router ni compartas códigos activos.

Para una instalación de League personalizada, configura `LEAGUE_LOCKFILE` con la ruta del lockfile. No publiques ese archivo ni sus credenciales.

## Jugar con League of Legends

1. Abre League en el PC, vincula Android y elige **League of Legends**.
2. Selecciona modo y posiciones. Invita amigos o responde a invitaciones. El rombo azul indica una posición prioritaria comunicada por el cliente.
3. Pulsa **Buscar partida**. Puedes cancelar la búsqueda o responder manualmente.
4. En la Selección de campeón, elige un campeón y confirma el veto o la elección. El reloj muestra la fase y los jugadores activos. Los picks rivales aparecen en rojo, incluso cuando eligen dos a la vez.
5. Usa los controles para cambiar hechizos y runas. Tras fijar un campeón, elige un aspecto o chroma disponible. Abre el chat o solicita un intercambio cuando el cliente lo permita.

Swiftplay configura dos campeones, posiciones y hechizos en la sala y entra directamente en partida. Classic usa su catálogo y tres preferencias de posición. En ARAM y ARAM Mayhem puedes elegir entre los campeones iniciales, intercambiar con aliados o tomar uno de la reserva. El intercambio con la reserva respeta un tiempo de espera.

La vigilancia en segundo plano requiere que Android siga conectado. Android puede cerrar la aplicación en segundo plano. La aceptación depende de que el cliente del PC y la red estén disponibles.

## VALORANT

1. Abre VALORANT e inicia sesión en Riot Client en el PC. Tras vincular Android, elige **VALORANT**.
2. Abre **Modos de juego** y selecciona una cola disponible. Invita amigos, inicia la búsqueda o cancélala.
3. Preselecciona y fija manualmente un agente disponible. Los agentes elegidos por tus aliados se actualizan mientras la pantalla está abierta.
4. Abre **Colección de aspectos**, elige un arma y equipa una variante que poseas cuando el cliente lo permita.

La colección muestra aspectos disponibles según los datos de propiedad del cliente, con imágenes del catálogo público. Puedes cambiar el aspecto equipado desde la sala o durante la búsqueda cuando Riot acepte la operación.

La integración utiliza interfaces no oficiales de Riot y el registro local de VALORANT para detectar la región. Riot puede cambiar o restringir estas interfaces. Consulta las políticas de Riot antes de usar integraciones de terceros con una cuenta.

## Probar sin PC

En Android pulsa **Probar sin PC** y elige League o VALORANT. La demo de League simula salas, búsqueda, confirmaciones, Selección de campeón, vetos, intercambios, chat, runas y aspectos. Pulsa ⇄ junto al reloj de fase para simular una solicitud entrante. También puedes probar los flujos de Swiftplay, Classic, ARAM y ARAM Mayhem. La demo de VALORANT incluye modos, búsqueda, elección de agentes, invitaciones y una colección con propiedad simulada. Los cambios son temporales y no afectan a las cuentas.

## Desarrollo

### Windows

Requisitos de compilación: PowerShell, .NET Framework 4.8 y Node.js 24 x64.

```powershell
./windows/build.ps1
```

El script prepara el entorno portable y genera `build/DraftLink-Windows.zip`.

### Android

Instala el SDK Android 36.1 y Gradle 9.3.1. Desde la raíz:

```sh
node artwork.mjs
gradle :app:assembleDebug
```

El script de recursos obtiene retratos de Data Dragon y CommunityDragon. El repositorio no incluye el wrapper de Gradle. Para actualizar una instalación existente, firma el APK con la misma clave que la versión instalada.

El APK de depuración se guarda en `app/build/outputs/apk/debug/app-debug.apk` y el paquete de Windows en `build/DraftLink-Windows.zip`. Estas compilaciones locales sirven para probar la aplicación cuando no hay una release publicada.

### Canal privado para otros PC

Al finalizar una tarea Dev se prepara `outputs/RemoteQueue-Private-Setup.zip`. Compártelo por un medio privado con tu hermano junto con `outputs/RemoteQueue-Dev.apk`. Debe extraer el ZIP, cerrar otras instancias de RemoteQueue y ejecutar `Instalar.cmd`. Después puede vincular su móvil al PC desde la bandeja.

Ambos PC deben estar en la misma red privada y el PC de origen debe estar encendido. Windows comprueba cambios cada cinco minutos y Android los recibe desde su PC vinculado. Android solicita confirmar la instalación. Permite TCP 18791 y UDP 18792 en el firewall privado si es necesario.

El ZIP contiene una credencial de lectura. Para revocarla ejecuta `scripts/revoke-dev-feed.ps1`. Para generar una nueva, ejecuta `scripts/publish-dev-feed.ps1 -Enable` y comparte la nueva invitación. El canal funciona sin publicar releases en GitHub.

### Actualización local durante el desarrollo

El conector de producción también puede entregar un APK más reciente por la conexión local vinculada y con certificado verificado. Android comprueba el hash, el paquete, la versión y la firma antes de abrir el instalador del sistema. Ambos dispositivos deben estar en la misma red y el conector debe estar abierto. Android solicita permiso y confirmación para instalar.

Para preparar una versión portable de Windows que también entregue actualizaciones Android, firma el APK con la clave de la app instalada y pásalo al script.

```powershell
./windows/build.ps1 -AndroidApk <ruta-del-apk-firmado>
```

Para probar la actualización local de Windows, añade `-StageLocalUpdate`. El ZIP queda en `%LOCALAPPDATA%\DraftLink\updates\incoming` para que el conector instalado lo compruebe automáticamente. Incrementa primero la versión. El actualizador verifica el hash del ZIP y la versión del ejecutable. Las actualizaciones de GitHub requieren una release estable publicada.

La firma de Android se configura mediante las variables de entorno `DRAFTLINK_KEYSTORE`, `DRAFTLINK_KEY_ALIAS`, `DRAFTLINK_STORE_PASSWORD` y `DRAFTLINK_KEY_PASSWORD`. Mantén privadas la clave y las contraseñas.

### Vigilancia durante el desarrollo

Desde PowerShell, en la raíz del proyecto:

```powershell
./scripts/dev.ps1
```

El script vigila los cambios, recompila Windows y Android y reinicia RemoteQueue Dev en Windows. Con un dispositivo Android autorizado por ADB mediante USB o depuración inalámbrica, instala la versión Dev y la reabre si estaba activa. Vincula ambas versiones Dev por QR o PIN la primera vez.

Windows Dev usa los puertos 18787 y 18788 y puede convivir con el conector de producción. Android Dev usa el identificador `dev.draftlink.dev` y se conecta al conector Dev. Windows Dev guarda su vínculo por separado. Ctrl+C detiene la vigilancia y deja la aplicación de Windows abierta.

Después de instalar una vez una versión Dev compatible y vincularla por QR o PIN, puedes actualizarla por Wi-Fi desde **Buscar actualizaciones**. El PC debe ejecutar RemoteQueue Dev y estar accesible en la red local. La app también comprueba nuevas compilaciones cada minuto mientras está abierta en la pantalla principal. Android solicita permiso para instalar y confirmar la actualización. Cada APK Dev debe conservar la misma firma.

Para crear el acceso directo del escritorio, ejecuta `./scripts/create-dev-shortcut.ps1`. Abre **RemoteQueue Dev** para iniciar la vigilancia. Mantén su consola abierta para compilar e instalar los cambios locales mediante ADB.

Requiere .NET Framework 4.8, Node.js 24, SDK Android 36.1, Gradle 9.3.1 y ADB. Si faltan los recursos gráficos, ejecuta `node artwork.mjs` una vez. La primera compilación puede descargar dependencias. El script reutiliza las dependencias de Windows de `build/Windows` o del ZIP local disponible en `outputs/`.

Opciones disponibles

- `./scripts/dev.ps1 -Once` compila y despliega una vez.
- `./scripts/dev.ps1 -BuildOnly -Once` solo compila.
- `./scripts/dev.ps1 -SkipWindows` o `-SkipAndroid` limita el flujo.
- `./scripts/dev.ps1 -Serial <id>` selecciona un dispositivo si hay varios conectados.
- `./scripts/dev.ps1 -Gradle <ruta-a-gradle.bat>` indica la instalación de Gradle.

Este flujo es local y no publica releases ni modifica las actualizaciones de la versión normal.

Los cambios del cliente conectado deben reflejarse también en las demos de League y VALORANT. Consulta las [pautas de desarrollo](CONTRIBUTING.md).

### Emulador Android de desarrollo

Abre **RemoteQueue Android Dev** desde el escritorio para compilar la versión Dev local más reciente, iniciar `Medium_Phone`, instalar el APK y abrir la app. Si lo vuelves a abrir, reutiliza el emulador y actualiza la app conservando sus datos. Cierra el emulador al terminar.

Para recrear el acceso directo, ejecuta `./scripts/create-dev-shortcut.ps1`. También puedes ejecutar `./scripts/open-android-dev.ps1` y usar `-Avd <nombre>` para elegir otro dispositivo virtual. El registro está en `build/dev/android-emulator-launch.log`.

### Pruebas

```sh
node --test pairing.test.mjs league.test.mjs loadout.test.mjs valorant.test.mjs valorant-artwork.test.mjs
```

Las pruebas usan respuestas simuladas. La integración con clientes reales, las notificaciones y la interfaz requieren también pruebas en dispositivos reales.

### Publicar una versión

Incrementa `versionCode` y `versionName` en `app/build.gradle` y la versión y los atributos de ensamblado en `windows/Updates.cs`. Firma el APK con la misma clave de la app de producción instalada. Consulta [Seguridad](SECURITY.md). Compila ambos paquetes y publica una release estable con `DraftLink.apk` y `DraftLink-Windows.zip`. El ZIP debe contener la carpeta portable. Los clientes verifican el digest SHA-256 de GitHub.

## Créditos

Proyecto independiente sin afiliación ni respaldo de Riot Games. Recursos de [Data Dragon](https://developer.riotgames.com/docs/lol#data-dragon) [CommunityDragon](https://communitydragon.org/) y [Valorant API](https://valorant-api.com/). Lectura QR con [ZXing](https://github.com/zxing/zxing) y generación con [QRCoder](https://github.com/codebude/QRCoder).
