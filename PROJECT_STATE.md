## 2026-12-27 · Espera inicial de VALORANT

- La selección y fijación de agentes esperan cinco segundos desde la detección de la partida por DraftLink. La app, el widget y la demo respetan la espera.
- Pasaron las pruebas de VALORANT, las pruebas unitarias Android, assembleDebug, Android Lint y git diff --check. No había dispositivos ADB conectados. Dev se compiló correctamente. El canal privado sigue desactivado según la solicitud anterior; no se enviaron notificaciones a los móviles. Queda pendiente comprobar el cliente real.

## 2026-12-24 · Comprobación manual de actualizaciones durante la partida

- League y VALORANT muestran «Buscar actualizaciones» durante una partida, también en demo. El botón usa `UpdateUi` y solo consulta versiones disponibles. La instalación sigue requiriendo confirmación.
- Pasaron las pruebas unitarias Android, `assembleDebug`, Android Lint y `git diff --check`. Queda pendiente instalar y probar el flujo visual en el emulador y comprobar la notificación en móvil.
- El feed privado continúa desactivado, según la solicitud del usuario. No se envió Dev a los móviles.

## 2026-12-24 · Acciones del widget según la sala

- El widget de League oculta buscar e invitar cuando no hay lobby. En ese estado abre la app o muestra «Aceptar invitación» si el monitor detectó una invitación aceptable. Al pulsarlo, confirma que sigue pendiente y la acepta desde el widget. Al entrar en sala se limpia la invitación guardada.
- Las pruebas unitarias Android, `assembleDebug`, Android Lint y 68 pruebas de League pasaron. Dev `0.8.220244000` se instaló en el emulador conservando sus datos y el emulador se cerró.
- El canal privado de actualizaciones sigue desactivado por solicitud del usuario. No se distribuyó a móviles ni se recreó el servidor de actualización. Queda pendiente comprobar la aceptación con una invitación real y confirmar notificaciones en móviles si se reactiva la distribución.

## 2026-12-24 · Posiciones visibles durante la cola

- League muestra las posiciones principal y secundaria bajo el modo mientras busca partida. El puente vuelve a leer las preferencias del jugador local durante `Matchmaking`, y la demo usa sus valores de estado existentes. Se conserva `QueueRankCard`, con el emblema de rango y el icono del jugador.
- Pasaron 68 pruebas de League, las pruebas unitarias Android, `assembleDebug`, Android Lint y `git diff --check`. Se publicó Dev y se instaló `0.8.220243127` en el emulador conservando sus datos. La captura del emulador quedó en la pantalla de conexión guardada, sin poder verificar la cola visualmente.
- A petición del usuario, después se desactivó el canal privado de actualizaciones. Se eliminó su acceso de Inicio y su credencial local. El puerto 18791 ya no escucha y `DraftLink.exe` continúa abierto. No se pudieron enviar actualizaciones a móviles mientras el canal está desactivado.
- Queda pendiente confirmar el aspecto de las posiciones y el emblema en una cola real o demo. El servidor privado solo se volverá a crear si el usuario lo solicita.

## 2026-12-21 · Champ Select compacto

- Se eliminó la barra superior de primera elección. La marca permanece en la tarjeta correspondiente.
- Aspectos y croma comparten una fila compacta. Las tarjetas ajustan su altura al espacio disponible y ocultan la posición cuando falta espacio para mostrar el turno.
- Pasaron Android Lint y las pruebas y compilaciones normal y Dev. Dev se publicó y el servidor Wi-Fi respondió. No había dispositivos ADB conectados. Queda pendiente comprobar el ajuste visual en el móvil, especialmente con tamaños de pantalla y texto muy pequeños.

## 2026-12-21 · Legibilidad del siguiente turno

- «Siguiente» se destaca con texto azul, fondo oscuro y tipografía más grande. Las tarjetas conservan una altura mínima adaptada al tamaño de letra y permiten dos líneas para la etiqueta.
- La vista se comparte entre League conectado y demo. Pasaron Android Lint y las pruebas y compilaciones Android normal y Dev. Dev se publicó y el servidor Wi-Fi respondió. No había dispositivos ADB conectados. Queda pendiente comprobar la captura en el móvil.

## 2026-12-21 · Nombres en el chat

- League muestra el nombre público del jugador cuando se puede identificar. En Champ Select usa los mismos alias de las tarjetas para jugadores ocultos, como Raptor o Gromp.
- VALORANT resuelve los nombres públicos de los miembros del grupo y respeta el modo incógnito. La demo de League simula una respuesta de Raptor en Champ Select.
- Pasaron 102 pruebas de Node, Android Lint, las pruebas y compilaciones Android normal y Dev y los cuatro trabajos de seguridad de GitHub. Dev se publicó y el servidor Wi-Fi respondió. No había dispositivos ADB conectados. Queda pendiente comprobar los nombres en una selección real con jugadores ocultos y confirmar la instalación.

## 2026-12-21 · Aviso de partida aceptada

- Tras aceptar manualmente o con autoaceptación en League, la notificación muestra «Partida aceptada» y «Esperando a los jugadores…» hasta que cambia la fase. La demo muestra el aviso brevemente si está en segundo plano.
- Se añadieron las traducciones y comprobaciones de idioma. Pasaron Lint, las pruebas y compilaciones Android normal y Dev y los cuatro trabajos de seguridad de GitHub. La publicación Dev terminó y el servidor Wi-Fi respondió. No había dispositivos ADB conectados para comprobar la notificación o confirmar la instalación.

## 2026-12-21 · Corrección del chat y Android Lint

- League identifica el chat de sala mediante el ID activo de la sala, incluido cuando el cliente lo clasifica como `customGame`. VALORANT compara el identificador de grupo con el nombre de la sala.
- Las demos conservan el chat local compartido. Se añadieron pruebas de regresión para ambos juegos.
- Se corrigieron los 20 errores `WrongConstant` usando constantes de Android. El receptor de actualizaciones queda protegido por un permiso de firma en Android anterior a 33 y por `RECEIVER_NOT_EXPORTED` en versiones posteriores.
- Pasaron 99 pruebas de Node, Android Lint sin errores y las pruebas y compilaciones Android normal y Dev. Se verificó la lectura del chat con el cliente real de League. Queda pendiente comprobar el envío con otra persona y en un dispositivo conectado.

## 2026-12-21 · Comprobaciones de seguridad

- Se añadieron CodeQL para Java, JavaScript y C# y pruebas de emparejamiento en GitHub Actions. Dependabot revisará Gradle y las acciones semanalmente.
- Se añadió `scripts/security-check.ps1` con una opción para Android Lint y se documentó el uso seguro de herramientas adicionales. No se modificó el funcionamiento de la app ni del puente.
- Pasaron las seis pruebas de emparejamiento y la primera ejecución de CodeQL en GitHub para los tres lenguajes. Android Lint informó 21 errores y 115 advertencias existentes, principalmente `WrongConstant` y un aviso sobre el registro de un receptor. Queda pendiente revisar esos resultados.
- Se corrigió la lectura del código de salida del proceso Dev en Windows PowerShell. La publicación Dev terminó correctamente y el servidor respondió en el puerto 18789. No había dispositivos ADB conectados para confirmar la instalación.

## 2026-12-21 · Orden de picks en Champ Select

- La primera elección se destaca con una etiqueta y borde dorados en la tarjeta del invocador. La cabecera indica el jugador o la posición rival disponible.
- Las tarjetas muestran el turno actual, el siguiente y los posteriores hasta finalizar. Las elecciones simultáneas comparten turno. El widget muestra los números y resalta el first pick.
- League conectado y la demo comparten la presentación. La demo simula la secuencia completa. ARAM conserva sus elecciones simultáneas sin etiquetas de orden.
- Pasaron 97 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Queda pendiente comprobar visualmente una selección real y confirmar la instalación en el móvil.
- La publicación Dev terminó correctamente y el servidor Wi-Fi respondió. No había dispositivos ADB conectados; la descarga queda sin confirmar.

## 2026-12-21 · Mensajes sin leer

- Los chats de sala de League y VALORANT y el chat de Champ Select muestran un icono y un contador cuando hay mensajes pendientes. Desde nueve se muestra «9+».
- Abrir el chat marca los mensajes como leídos en la app. Los mensajes propios quedan excluidos y el estado de lectura se conserva por conversación.
- Las demos generan respuestas locales con un breve retraso para probar el contador. La app consulta el chat mientras la pantalla está activa.
- Pasaron 96 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Queda pendiente comprobar los indicadores visualmente con un cliente real y confirmar la instalación en el móvil.
- La publicación Dev terminó correctamente y el servidor Wi-Fi respondió. No había dispositivos ADB conectados y la descarga en el móvil queda sin confirmar.

## 2026-12-21 · Chat de grupo y tiempo de cola

- League y VALORANT ofrecen un chat de sala durante la lobby y la búsqueda. El diálogo actualiza los mensajes y conserva el texto si falla el envío. El chat de Champ Select sigue separado.
- Las demos guardan sus mensajes localmente. La versión conectada utiliza el chat de sala de League y el canal de grupo del cliente de VALORANT.
- El widget compacto y ampliado muestra el tiempo de cola con un cronómetro de Android. Se recupera el tiempo del cliente cuando está disponible y se reinicia al salir de la cola.
- Pasaron 96 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. No había dispositivos ADB conectados. Queda pendiente comprobar el chat con otros jugadores y confirmar la instalación en el móvil físico.
- La publicación Dev terminó correctamente y el servidor Wi-Fi respondió en el puerto 18789. La descarga y la instalación en el móvil quedan sin confirmar.

## 2026-12-20 · Avisos de selección e inicio de partida

- Con los avisos en segundo plano activados, League notifica al entrar en Champ Select y al confirmar la fase InProgress. VALORANT notifica la elección de agente y el inicio de partida.
- Los avisos se emiten una vez por fase, desaparecen al cambiar de fase, abrir la app o tras 30 segundos. Se conservan los avisos de turno de elección y veto.
- La demo comparte la lógica de fases. El servicio de VALORANT sigue observando durante la elección para detectar el inicio. Se añadieron traducciones y pruebas de las fases confirmadas.
- Pasaron las pruebas Android Dev y normal y `git diff --check`. Dev compilada y servidor Wi-Fi disponible. No había Android conectado. Queda pendiente comprobar los avisos en un dispositivo y confirmar la instalación física.
## 2026-12-20 · Etiqueta de notificaciones del widget

- El botón de avisos muestra «Notificaciones» o «Notifications» cuando cabe según el ancho y la escala de texto. En tamaños pequeños conserva «Avisos» o «Alerts».
- La etiqueta se comparte entre League y VALORANT, tanto conectados como en demo. Se mantienen los indicadores de estado cuando hay espacio.
- Pasaron las pruebas Android Dev y normal y `git diff --check`. Dev compilada y servidor Wi-Fi disponible.
- No había Android conectado. Queda pendiente la comprobación visual en el emulador con autorización y confirmar la instalación en el móvil físico.
## 2026-12-20 · Historial desde el widget

- El botón Historial abre directamente la pantalla Historial y rango de la app en cualquier tamaño del widget. Se utiliza la misma pantalla para League y VALORANT, con el indicador de demo correspondiente.
- Pasaron las pruebas Android Dev y normal y `git diff --check`. Dev compilada y servidor Wi-Fi disponible.
- No había Android conectado. Queda pendiente comprobar la apertura desde el lanzador con autorización para iniciar el emulador y confirmar la instalación en el móvil físico.
## 2026-12-20 · Iconos de posición en el widget

- Las tarjetas de la sala de League muestran iconos para las posiciones principal y secundaria, en turquesa y dorado. Las vistas compactas y Champ Select también muestran el icono de posición.
- El diálogo del equipo conserva los nombres de los jugadores y usa iconos para las posiciones. Las descripciones de accesibilidad mantienen los nombres de las posiciones.
- La app conectada y la demo comparten la representación. VALORANT conserva sus controles de agente. Pasaron las pruebas Android Dev y normal y `git diff --check`.
- Dev compilada y servidor Wi-Fi disponible. No había Android conectado. Pendiente verificar visualmente en Android con autorización y confirmar la instalación en el móvil físico.
## 2026-12-20 · Selector de posiciones con iconos

- El editor de posiciones de League muestra iconos circulares, una fila de posiciones y tarjetas para la preferencia principal y secundaria. Se destaca la selección activa y se conservan las marcas de posición prioritaria.
- La app y el editor del widget comparten el selector para las salas conectadas y la demo. Las tarjetas de la sala usan los mismos iconos. VALORANT conserva sus controles de agente.
- Pasaron 93 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Se compiló Dev y el servidor Wi-Fi respondió.
- No había Android conectado. Queda pendiente verificar visualmente el selector en el emulador con autorización y confirmar la instalación en el móvil físico.
# Estado de DraftLink
## 2026-12-23 — Distribución privada a dos móviles

- Las instrucciones del proyecto especifican que cada cambio solicitado se publique inmediatamente en Dev privado para el usuario y su hermano, en sus dispositivos vinculados. La notificación habitual debe aparecer en ambos y cada destino se verifica por separado. La regla cubre todos los cambios de desarrollo.
- Si falta el vínculo Dev del móvil del hermano, la actualización permanece privada y se informa que hace falta vincular el dispositivo.
- No se creó ninguna release pública de GitHub. Queda pendiente distribuir la compilación Dev privada a los dos móviles y confirmar sus notificaciones.
- En AGENTS.md se aclara que «publicar Dev» significa distribuir por el canal privado, no crear una release pública de GitHub.
- No se modificó código ni se distribuyó una compilación. `scripts/dev-task.ps1 -Action Finish` no pudo completar su publicación porque ADB no logró iniciar el servidor (`could not read ok from ADB Server`). `git diff --check` pasó.
## 2026-12-22 · Abrir la app desde el widget

- Se añadió un icono de apertura en la cabecera de los widgets compacto, de sala y de selección para League y VALORANT.
- El icono abre la pantalla del juego seleccionado. Los controles existentes conservan sus acciones, también en demo.
- Pasaron las pruebas y compilaciones Android normal y Dev, Lint y `git diff --check`. Dev se publicó y el servidor temporal escuchaba en el puerto 18789. El commit 7f154cc se subió a origin/main.
- No había dispositivos ADB conectados. Queda pendiente comprobar el toque y confirmar la instalación en el móvil.

## 2026-12-22 · Diagnóstico de conexión Wi-Fi

- Ethernet mantiene 192.168.1.131 y el puente Dev escucha en 0.0.0.0:18787. La prueba TCP local al puerto fue correcta.
- Existe una regla de entrada TCP para el ejecutable Node de Dev en el perfil público. Queda pendiente comprobar la IP y el acceso desde el móvil conectado a 2,4 GHz y revisar el aislamiento del router.
- No se modificó código.

## 2026-12-22 · Eliminación de autoaceptación

- Se eliminó la autoaceptación de League de la app, la demo y el puente. La confirmación manual y los avisos siguen disponibles.
- Se actualizaron las guías y la web. Pasaron 85 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev.
- La versión anterior se instaló con SHA-256 verificado en Medium_Phone. Se comprobó visualmente la gestión desde el nombre y la alineación de posiciones en la demo. El emulador se cerró. Queda pendiente comprobar la nueva versión en el móvil físico.
- Dev se publicó de nuevo tras retirar la autoaceptación. El servidor temporal se intentó iniciar oculto y no quedó escuchando en el puerto 18789. No se encontró un vínculo Dev guardado para enviar la actualización. Descarga e instalación sin confirmar.
- Los commits b82ef3a, f8b175b y 1dbb2d1 se subieron a origin/main correctamente.

## 2026-12-22 · Gestión de sala y orden del rango

- En League, tocar el nombre de un compañero permite expulsarlo o darle el liderazgo cuando el usuario es líder. El widget y su lista usan las acciones existentes, también en demo.
- Se centraron los iconos de posición y se ajustó el espacio de las opciones en la pantalla de posiciones.
- Historial y rango muestra Solo/Dúo antes de Flexible en League, tanto conectado como en demo. VALORANT conserva su orden.
- Pasaron 89 pruebas del puente, las pruebas Android Dev, Lint, la compilación Dev y `git diff --check`. No había dispositivos ADB conectados. Queda pendiente la comprobación visual en Android y confirmar la instalación por Wi-Fi.

## 2026-12-20 · Cambiar posiciones antes de buscar

- En el widget de League, tocar la tarjeta propia con el lápiz abre el editor de posición principal y secundaria. También está disponible desde la lista del equipo.
- El editor está disponible en las salas Draft Pick, Ranked Solo/Dúo y Ranked Flex. Permite intercambiar posiciones y evita duplicados. Se comprueba que la sala siga abierta antes de guardar.
- La app y la demo comparten la selección de posiciones. El puente aplica las preferencias al cliente de League. VALORANT conserva sus controles de agente.
- Pasaron 93 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Se compiló Dev y respondió el servidor Wi-Fi.
- No había Android conectado. Queda pendiente verificar visualmente el editor en el emulador con autorización y confirmar la instalación en el móvil físico.

## 2026-12-20 · Tamaño adaptable del widget

- La vista de sala distribuye la altura disponible entre cabecera, integrantes y controles. La vista compacta aprovecha la altura de su contenedor.
- El texto crece moderadamente cuando hay espacio. En tamaños pequeños se ocultan el rango y el modo cuando hace falta para mantener los controles legibles.
- La misma distribución se utiliza para League, VALORANT y sus demos. Pasaron las pruebas Android Dev y normal y `git diff --check`. Se compiló Dev y respondió el servidor Wi-Fi.
- No había Android conectado. Queda pendiente comprobar visualmente varios tamaños en el emulador con autorización y confirmar la instalación en el móvil físico.

## 2026-12-20 · Posiciones primarias y secundarias en el widget

- En la sala de League, cada tarjeta muestra las preferencias primaria y secundaria. La estrella y el color turquesa identifican al usuario.
- En Champ Select el tablero muestra las posiciones asignadas a los cinco aliados. La posición propia se destaca también en la cabecera. Los nombres de posición recibidos en minúsculas se reconocen correctamente.
- El puente identifica al jugador local mediante su ID si el cliente omite la marca local y recupera sus preferencias de la sala. La demo utiliza el mismo tablero y las mismas preferencias.
- Pasaron 92 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Dev se instaló en Medium_Phone con SHA-256 verificado y el emulador quedó cerrado. Se comprobó el servidor Wi-Fi.
- Queda pendiente comprobar visualmente las posiciones con League conectado y confirmar la instalación en el móvil físico.

## 2026-12-20 · Estado En partida en el widget

- El widget muestra «En partida» cuando League informa `InProgress` o VALORANT informa `game`. La carga, selección, cancelación y regreso a sala conservan sus estados.
- Las pantallas de ambos juegos ya muestran «En partida» durante la fase correspondiente. Las demos comparten el estado con el widget.
- Pasaron las pruebas Android Dev y normal, incluidas las comprobaciones de fases y dodge simulado. Dev se instaló con SHA-256 verificado en Medium_Phone y el emulador quedó cerrado.
- El servidor Wi-Fi respondió. Queda pendiente comprobar la transición con un cliente real y confirmar la instalación en el móvil físico.

## 2026-12-20 · Capacidad de Ranked Solo/Dúo

- La cabecera de la sala de League muestra «Equipo · 1/2» o «2/2» en Ranked Solo/Dúo. Las demás colas conservan su contador anterior.
- La demo limita la sala de Solo/Dúo a dos integrantes y rechaza invitaciones cuando está llena.
- Pasaron las pruebas Android Dev y normal y `git diff --check`. Se compiló Dev y respondió el servidor Wi-Fi.
- No había Android conectado. Queda pendiente la comprobación visual en el emulador con autorización y confirmar la instalación en el móvil físico.

## 2026-12-20 · Abrir la app desde el fondo del widget

- Los toques en el fondo del widget abren RemoteQueue en todos los tamaños y durante Champ Select y Agent Select. Los botones mantienen sus acciones.
- Se utiliza el lanzamiento normal de Android para conservar la tarea abierta, también en las demos y las sesiones conectadas.
- Pasaron las pruebas Android Dev y normal y `git diff --check`. Se compiló Dev y se comprobó que el servidor Wi-Fi responde.
- No había Android conectado. Queda pendiente la prueba visual con autorización para iniciar el emulador y confirmar la instalación en el móvil físico.

## 2026-12-20 · Equipo y posiciones en el widget

- En la sala y durante la búsqueda, el widget ampliado muestra los integrantes y sus preferencias de posición de League. La estrella y el color turquesa identifican al usuario. Al tocar el equipo se ven las preferencias completas.
- En tamaños compactos, tocar el estado abre el equipo. Las posiciones asignadas se siguen mostrando durante Champ Select. En VALORANT se muestra el equipo sin asignar posiciones que el cliente no proporciona.
- Se comparten los datos de sala entre la versión conectada y las demos. Pasaron 91 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Se comprobó visualmente la sala de la demo de League en Medium_Phone.
- Se instaló Dev con SHA-256 verificado, se cerró el emulador y respondió el servidor Wi-Fi. Queda pendiente comprobar los datos de una sala real y confirmar la actualización en el móvil físico.

## 2026-12-20 · Intercambios desde el widget de League

- En Champ Select el botón «Intercambios» permite solicitar cambios de rol y de pick order a compañeros. Las solicitudes recibidas muestran un contador y permiten aceptar o rechazar.
- Antes de enviar una acción se comprueban la fase, el identificador y el estado de la solicitud. El widget compacto ofrece el acceso desde el tablero ampliado.
- La demo utiliza los mismos controles y simula los intercambios localmente. VALORANT conserva sus acciones de elección de agente.
- Pasaron 90 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. En Medium_Phone se solicitaron intercambios de rol y pick order desde el widget de la demo. Dev se instaló con SHA-256 verificado y el emulador quedó cerrado.
- El servidor Wi-Fi respondió. Queda pendiente comprobar las solicitudes con League conectado y confirmar la instalación en el móvil físico.

## 2026-12-20 · Runas desde el widget de League

- En Champ Select el botón «Runas equipadas» abre la página actual con sus iconos y nombres. El widget compacto ofrece el acceso desde el tablero ampliado.
- Se pueden editar páginas editables, equipar otra página y crear una si hay espacio. El editor compartido valida la selección y usa el cliente o la demo local. Classic conserva su sistema de maestrías.
- Pasaron 90 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Se publicó el APK Dev y el servidor Wi-Fi respondió.
- Queda pendiente instalar y verificar visualmente en Medium_Phone con autorización, confirmar la instalación en el móvil físico y probar el editor con League conectado.

## 2026-12-20 · Posiciones en Champ Select del widget

- El tablero muestra los iconos y nombres de las posiciones asignadas que proporciona el cliente. La posición propia se destaca con una estrella y un borde turquesa. En el widget compacto aparece junto a «Tú» y se puede tocar para abrir el tablero.
- Las posiciones rivales se muestran cuando el cliente las facilita. En modos sin posiciones asignadas se indica que no hay posición disponible. La demo usa las posiciones locales y refleja sus cambios.
- Pasaron 80 pruebas de Node, las pruebas Android Dev y normal y `git diff --check`. Se publicó Dev y el servidor Wi-Fi respondió. Windows Dev se recompiló.
- Queda pendiente instalar y comprobar visualmente en Medium_Phone con autorización, además de confirmar la instalación en el móvil físico y comprobar las posiciones con el cliente real.

## 2026-12-20 · Sonido multimedia de los avisos

- Los avisos de partida, veto y elección usan `USAGE_MEDIA` y respetan el volumen multimedia. El modo silencio del timbre ya no bloquea estos sonidos. El control de sonido de la app y del widget sigue funcionando.
- Los avisos de veto y elección tienen tonos distintos. VALORANT reproduce el aviso de partida una vez por partida, también en la demo. Su canal de notificaciones queda sin sonido propio para evitar duplicados.
- Pasaron las pruebas Android Dev y normal. En Medium_Phone se comprobó en la demo de League que Android inició la reproducción con `USAGE_MEDIA` y `STREAM_MUSIC`. Dev se instaló con SHA-256 verificado y el emulador quedó cerrado.
- El servidor Wi-Fi está disponible. Queda pendiente confirmar la instalación y la audibilidad en el móvil físico, incluido el funcionamiento en segundo plano con el cliente real. El volumen multimedia y las restricciones de audio de Android siguen aplicándose.

## 2026-12-20 · Acciones de VALORANT en el widget

- El widget permite buscar y cancelar, cambiar modo, invitar, consultar historial y rango, ver perfiles del equipo, gestionar aspectos y avisos, y desconectar la app.
- En Elección de agente muestra los agentes visibles del equipo y su estado, el mapa y la cuenta atrás. Permite filtrar agentes por rol, preseleccionar y fijar tras confirmar el turno y la partida.
- La demo comparte las acciones de selección y colección con el widget. Android puede aplazar las actualizaciones de la demo cuando congela el proceso en segundo plano.
- Pasaron las pruebas Android Dev y normal y la comprobación de diferencias. En Medium_Phone se probó la búsqueda, selección y bloqueo desde el widget de la demo. Se instaló Dev y se verificó su SHA-256. El emulador quedó cerrado y el servidor Wi-Fi respondió.
- Queda pendiente comprobar las acciones con VALORANT conectado y confirmar la instalación en el móvil físico. El cliente solo facilita los agentes visibles del equipo durante la elección.

## 2026-12-20 · Emblema en cola y avisos de turno

- La búsqueda muestra un emblema de rango con el perfil, nivel, división, PL y resultados de League. VALORANT muestra su emblema, rango y RR. Las demos usan datos locales.
- El puente recupera los datos de perfil de League. Los emblemas se incluyen en la app y su origen está documentado en rank-emblems/README.md.
- Los turnos de veto y elección producen sonido y una notificación temporal que se cancela al terminar el turno. La confirmación de partida reproduce el sonido de aceptación. Al buscar se activan los avisos en segundo plano si hay permiso.
- El widget incluye un botón de volumen que comparte el ajuste de sonido con la app. Silenciarlo desactiva los sonidos de aceptación, veto y elección.
- Pasaron las pruebas Android Dev y normal y 90 pruebas de Node. En Medium_Phone se revisó el emblema de la demo, se detectó una notificación de veto en segundo plano y se comprobó el icono del widget en el selector del lanzador. Dev instalado y SHA-256 verificado.
- Queda pendiente comprobar la audibilidad y los turnos con el cliente real, la interacción del widget en el móvil físico y confirmar su instalación por Wi-Fi.

## 2026-12-20 · Rango permanente en el widget y fin de partida

- El widget muestra una franja horizontal con el icono del rango, división, PL y porcentaje de victorias de League, también durante Champ Select. VALORANT muestra su rango y RR cuando están disponibles.
- La franja se actualiza periódicamente con los datos del cliente o de la demo. Se conserva el último rango conocido si falla la consulta. Sin rango disponible se oculta la franja.
- Al terminar una partida de League, el widget ofrece volver a la sala. La pantalla en partida muestra el icono, rango y puntos junto al historial en ambas demos y versiones conectadas.
- Pasaron las pruebas Android Dev y normal y git diff --check. Se instaló Dev en Medium_Phone conservando datos y se verificó el SHA-256. Se cerró el emulador y se comprobó el servidor Wi-Fi.
- Queda pendiente comprobar la apariencia en el lanzador y las acciones con un cliente real y confirmar la instalación en el móvil físico.

## 2026-12-20 · Champ Select en el widget de League

- El widget muestra los campeones y vetos visibles de ambos equipos, con actualización aproximada cada dos segundos. Al tocar el tablero se abre una vista ampliada.
- La lista permite buscar campeones y preseleccionar o vetar. La confirmación comprueba el turno y el campeón mostrado antes de fijarlo. La demo utiliza el mismo flujo con acciones locales.
- Se añadió una consulta ligera al puente y pruebas de los datos de selección, filtros y vetos. Pasaron 89 pruebas de Node y las pruebas Android Dev y normal.
- En Medium_Phone se comprobó la vista mediante RemoteViews y el selector con una demo. Se instaló el APK Dev final con SHA-256 verificado y se cerró el emulador.
- El servidor Wi-Fi está disponible. Queda pendiente comprobar la partida real y confirmar la instalación en el móvil físico.

## 2026-12-20 · Conexión persistente en segundo plano

- Se añadió un servicio en primer plano para mantener la conexión al PC y recuperar el vínculo al reiniciar el proceso o actualizar el APK. El aviso de conexión es silencioso y se retira al desconectar la app.
- El monitor sigue intentando recuperar la conexión y el widget conserva sus acciones durante la comprobación. Se unificaron las preferencias de desconexión de Dev y normal.
- Pasaron las pruebas unitarias de ambas variantes. En Medium_Phone se verificó con un vínculo simulado que el servicio continuaba en primer plano al volver al inicio y que el aviso carecía de sonido y vibración. Se instaló el APK final y se verificó su SHA-256. El emulador quedó cerrado.
- El servidor Wi-Fi está disponible. Queda pendiente confirmar la instalación y la estabilidad con el PC y el móvil físico.

## 2026-12-20 · Reconexión de la pantalla principal tras actualizar

- La pantalla principal adopta la conexión recuperada por el widget o los avisos y abre el selector de juegos. La adopción invalida los intentos anteriores y respeta la desconexión explícita y las demos.
- El monitor avisa a la actividad cuando comienza una conexión compartida. También se recupera al volver a primer plano.
- Pasaron las pruebas unitarias de Dev y normal. En Medium_Phone se verificó con una conexión simulada el cambio al selector al recibir el evento y al volver a la app. Se instaló el APK Dev final conservando datos y se comprobó su SHA-256. Se cerró el emulador.
- El servidor Wi-Fi está disponible y el manifiesto coincide con el APK. Queda pendiente confirmar la instalación y la reconexión con el PC desde el móvil físico. La conexión real desde el emulador no pudo validarse.


## 2026-12-20 · Acciones junto a desconectar

- La sala muestra «Cambiar juego», «Buscar actualizaciones» y «Desconectar app» en una barra compacta debajo de la cabecera, en League y VALORANT.
- Cambiar juego vuelve al selector conservando la sala del cliente. La búsqueda manual reutiliza el instalador de RemoteQueue y permite consultar el PC guardado desde las demos.
- Compilaron Dev y normal y pasaron las pruebas unitarias. Se comprobaron la barra, los selectores y la consulta desde ambas demos en Medium_Phone. Dev quedó instalado con SHA-256 verificado y el emulador cerrado.
- El servidor temporal Wi-Fi está disponible para el móvil. La instalación física queda pendiente de confirmación.

## 2026-12-20 · Envío automático al móvil

- Se registró en AGENTS.md el envío Wi-Fi de Dev al terminar cada tarea con cambios de la app móvil.
- Se verificó el APK publicado y se inició el servidor temporal de actualización. El móvil puede requerir abrir RemoteQueue Dev y aceptar la instalación.
- Pendiente confirmar la instalación en el móvil físico.

## 2026-12-20 · Recuperación del vínculo tras actualizar

- La app intenta recuperar el PC guardado al iniciar y ofrece PIN o QR como opción explícita. Los vínculos marcados anteriormente se vuelven a comprobar.
- El puente distingue un rechazo de red o del servidor de actualizaciones de una revocación del vínculo. Android solo marca la revocación cuando el puente la confirma expresamente.
- Se eliminó la suspensión tardía del vínculo al reemplazar el APK. El descubrimiento puede usar TCP local con la huella TLS guardada si falla UDP.
- Pasaron 88 pruebas Node y las pruebas Android Dev y normal. Se verificaron la conexión TLS fijada, el descubrimiento TCP mediante un proxy de prueba y la pantalla de recuperación en Medium_Phone. Se instaló Dev y coincidió el SHA-256. Emulador cerrado.
- Pendiente verificar la actualización y reconexión en el móvil físico. La red del emulador rechazó algunas conexiones directas al PC.

## 2026-12-20 · Diseño elegido para el widget

- El widget usa la cabecera con estado y una fila de búsqueda, historial y avisos. En la sala añade botones de modo e invitación. El resumen muestra el modo actual.
- El selector de modo y la lista de amigos se abren en diálogos desde el lanzador. League y VALORANT usan sus clientes conectados o sus demos locales. El historial abre la vista completa cuando el widget es pequeño.
- Compilaron Dev y normal y pasaron las pruebas unitarias. Se instaló Dev conservando datos y se verificó SHA-256 en Medium_Phone. Se comprobaron los selectores y las invitaciones en ambas demos desde el lanzador, el historial y la búsqueda en VALORANT. El emulador quedó cerrado.
- Pendiente comprobar las invitaciones y los cambios de modo con los clientes reales y un móvil físico.

## 2026-12-20 · Conexión tras actualizar y widget compacto

- La bandeja de Windows verifica señales periódicas del móvil y libera el estado tras sustituir el APK. El móvil conserva el vínculo cifrado; una vinculación revocada queda guardada y requiere volver a autorizarse.
- Dev descarga las actualizaciones por Wi-Fi mediante un puente temporal oculto y avisa para instalar. El vínculo inicial requiere PIN o QR. Android puede retrasar las comprobaciones en segundo plano.
- «Desconectar app» aparece debajo de la cabecera de la sala, a la derecha, en League y VALORANT, con las mismas acciones en las demos.
- El widget admite controles compactos desde 150 × 90 dp, con búsqueda, historial, avisos y reconexión. Los lanzadores pueden requerir redimensionar el widget existente.
- Se prepararon tres propuestas visuales en design-preview/widget-options.html y design-preview/widget-options.png. Pendiente elegir el diseño final.
- Pruebas Java Dev y normal y 86 pruebas del puente correctas. APK Dev instalado y SHA-256 verificado en Medium_Phone. Se comprobó el botón en las demos de ambos juegos y el historial del widget redimensionado. Emulador cerrado.
- Pendiente comprobar la transición real de actualización y estado con el móvil físico conectado.

## 2026-12-20 · Widget, avisos y publicación Dev

- Widget ampliado para League y VALORANT con acciones de cola, selección, avisos e historial con rango, icono y puntos. Comparte las acciones con las demos locales.
- Los avisos visibles se traducen al cambiar el idioma. Se retiró la notificación constante de vigilancia. Android puede suspender el proceso en segundo plano, por lo que queda pendiente validar la entrega sostenida en un móvil físico.
- Publicación Dev bajo demanda mediante un proceso oculto de una sola ejecución. Se verifica el SHA-256 del APK instalado.
- Pruebas unitarias Dev y compilación normal correctas. APK instalado conservando datos y SHA-256 verificado en Medium_Phone. La actividad principal abrió sin errores de ejecución registrados. Emulador cerrado.
- Los próximos arranques del emulador usan modo sin ventana, sin audio y proceso oculto. Se verificó la sintaxis del script sin iniciar otro emulador.
- Pendiente comprobar las acciones del widget desde el lanzador y los avisos reales con los clientes de juego conectados.

## 2026-12-20 · Control de avisos durante la cola

- League y VALORANT muestran «Avisos en segundo plano» durante la búsqueda, con el estado actual y la opción de activar o detener avisos.
- VALORANT guarda la preferencia y la respeta al buscar desde la app y el widget. Las demos permiten cambiar sus avisos localmente. Se solicita permiso de Android al activar cuando corresponde.
- Compilación Dev, compilación Java normal y pruebas unitarias correctas. SHA-256 coincide con el manifiesto. Sin dispositivo ADB se solicitó permiso para iniciar Medium_Phone. Pendiente verificar el control en pantalla.

## 2026-12-20 · Avisos en segundo plano

- League mantiene un servicio en primer plano mientras los avisos están habilitados. VALORANT inicia la vigilancia al buscar, antes de abandonar la pantalla. Las acciones del widget preparan la vigilancia antes de contactar al PC.
- Los servicios recuperan la conexión guardada tras un reinicio de Android del proceso. Se respetan la desconexión y los permisos. Las demos notifican transiciones locales en segundo plano durante la búsqueda.
- Compilación Dev, compilación Java normal y pruebas unitarias correctas. SHA-256 coincide con el manifiesto. Sin dispositivo ADB se solicitó permiso para iniciar Medium_Phone. Pendiente verificar avisos reales con Android y el PC conectado.

## 2026-12-20 · Búsqueda desde el widget en segundo plano

- Buscar, cancelar, aceptar y rechazar desde el widget ejecutan las acciones en un servicio sin abrir la app. Abrir la pantalla del juego sigue disponible cuando el widget lo indica.
- League y VALORANT comparten la ruta de acciones. Se conserva la vigilancia de partidas y las acciones de demo locales. Una consulta fallida después de una acción correcta ya no informa de un fallo de esa acción.
- Compilación Dev, compilación Java normal y pruebas unitarias correctas, incluidas búsqueda y cancelación de ambas demos. SHA-256 del APK coincide con el manifiesto. Sin Android conectado se solicitó permiso para iniciar el emulador. Pendiente verificar el toque real del widget en Android.

## 2026-12-20 · Fallo al instalar actualizaciones

- La app ya no descarta una versión al entregar la instalación a Android. Los fallos del instalador se guardan y se muestran con el código y mensaje de Android al volver a la app. Se conserva el error original si falla la limpieza de la sesión.
- Compilación Dev, pruebas unitarias y comprobación de diferencias correctas. No hay Android conectado por ADB. Se solicitó permiso para iniciar Medium_Phone y verificar la instalación. Pendiente esa prueba y reproducir el fallo del móvil físico con el mensaje completo.

## 2026-12-20 · Etiqueta del historial

- La etiqueta inglesa compartida «History and rank» ahora dice «Match History and Rank» en League y VALORANT, tanto en modo conectado como en demo.
- Compilación Dev y pruebas unitarias correctas. APK instalado conservando datos y SHA-256 verificado en Medium_Phone. Emulador cerrado.

## 2026-12-20 · Quitar diagnósticos de conexión

- Se retiraron los botones de diagnóstico de la pantalla de conexión, del menú de juegos y de ambos tamaños del widget Android. Se eliminó el acceso desde esos botones y se actualizan los widgets al iniciar.
- Dev compiló y pasó las pruebas unitarias. Se verificó el SHA-256 instalado en Medium_Phone y se comprobó que la pantalla de conexión ya no muestra el botón.
- El emulador autorizado quedó cerrado. Se registró la preferencia de iniciar futuras pruebas sin ventana.

## 2026-12-20 · Texto del icono de la bandeja

- El texto de la bandeja muestra «Móvil conectado» cuando existe una conexión. La indicación de doble clic aparece cuando está desconectado. Se actualiza al cambiar el estado o el idioma, en RemoteQueue normal y Dev.
- Windows Dev compiló. Se verificaron ambos estados e idiomas sobre el ejecutable compilado. Android Dev y sus pruebas unitarias compilaron correctamente.
- Se comprobó el SHA-256 del APK instalado en Medium_Phone y se cerró el emulador autorizado. Pendiente comprobar visualmente el icono con un móvil conectado.

## 2026-12-20 · Confirmación de actualizaciones Wi-Fi Dev

- Se corrigió UpdateReceiver, que descartaba todos los mensajes del instalador en la aplicación Dev. Ahora procesa la confirmación de Android y muestra el motivo del fallo cuando está disponible.
- El puente Dev publicaba un manifiesto y un APK con SHA-256 coincidente. Se observó una conexión de red al puerto Dev. La compilación y las pruebas unitarias Android pasaron.
- Se instaló Dev en Medium_Phone conservando datos y se verificó SHA-256 y versión. El emulador autorizado quedó cerrado.
- El móvil con una versión anterior afectada necesita instalar una vez el APK corregido con la misma firma. Queda pendiente comprobar una actualización posterior completa por Wi-Fi en el móvil físico.

## 2026-12-20 · Historial durante la partida

- Las pantallas «En partida» de League y VALORANT muestran las tres partidas recientes con resultado, modo, personaje o mapa, KDA y fecha. «Historial y rango» abre la vista completa.
- Ambas demos usan datos locales y la versión conectada consulta el historial del cliente. Se conserva la vista al actualizar la pantalla y se recarga al entrar en otra partida.
- Compilación Dev y pruebas unitarias Android correctas. Una consulta de solo lectura al cliente League devolvió diez partidas. git diff --check correcto.
- No hay Android conectado. Se solicitó permiso para iniciar Medium_Phone y verificar la instalación y las demos. Pendiente esa verificación y la prueba en una partida real de VALORANT.

## 2026-12-20 · Cromas, avisos y controles del widget

- League obtiene los cromas del inventario del campeón cuando faltan en el carrusel. Al tocar un aspecto con variantes se abre el selector de cromas. Solo se pueden equipar variantes disponibles.
- Se añadió búsqueda, cancelación y confirmación de League al widget. VALORANT permite buscar y cancelar, y abrir la elección de agente cuando empieza. Las demos abiertas usan sus propias acciones locales desde el widget.
- La sala ofrece desconectar y reconectar la app conservando la sala. Los avisos de confirmación de League se habilitan al buscar si el usuario aún no eligió una preferencia y concede permiso.
- Pasaron 86 pruebas Node y las pruebas unitarias Android. Se compiló e instaló Dev conservando datos y se verificó SHA-256. Se probó desconectar y reconectar ambas demos en Medium_Phone. Una consulta de solo lectura al cliente real confirmó un aspecto con nueve cromas.
- Se cerró Medium_Phone. Pendiente comprobar la selección de cromas durante una selección real y los avisos y controles del widget con un móvil físico y clientes reales.

## 2026-12-19 · Desconectar la app sin salir de la sala

- League y VALORANT ofrecen «Desconectar app» en la sala. Se suspende el enlace del móvil y se conserva la sala del cliente. El vínculo guardado permite reconectar manualmente y volver al juego.
- Las demos conservan su sala local al desconectar y reconectar. La desconexión manual evita que el móvil vuelva a conectarse automáticamente.
- Compilaron Android Dev y las pruebas unitarias. Pendiente verificar la instalación y las demos en el emulador autorizado, además del enlace con clientes reales.

## 2026-12-19 · Historial durante la cola y actualizaciones Dev por Wi-Fi

- League y VALORANT ofrecen «Historial y rango» durante la búsqueda. La vista vuelve al juego cuando termina la cola o aparece una confirmación. Las demos mantienen la búsqueda durante 15 segundos para permitir abrirla.
- Android Dev consulta el APK servido por el PC vinculado. El vigilante genera una versión creciente y un manifiesto con SHA-256. La app verifica el paquete y su firma antes de solicitar la instalación.
- Pasaron las pruebas Android y la compilación Dev. Se verificaron el manifiesto y el SHA-256 del APK instalado en Medium_Phone. Se comprobó el acceso desde las colas de ambas demos y se cerró el emulador.
- Pendiente verificar la actualización completa por Wi-Fi con el móvil físico vinculado. La primera instalación de una versión Dev compatible requiere un método de instalación existente.

## 2026-12-19 · Historial de miembros de la sala

- El menú de tres puntos permite abrir el historial y rango del miembro en League y VALORANT. La vista comparte los emblemas, puntos y partidas recientes del historial propio.
- El puente comprueba que el miembro siga en la sala y que su identidad sea visible. La disponibilidad de datos depende de lo que permita el cliente del juego. Las demos generan perfiles locales.
- Pasaron 85 pruebas Node y las pruebas Android. Se compiló e instaló el APK Dev conservando datos y se verificó SHA-256. Se abrieron los perfiles de ambas demos en Medium_Phone y se cerró el emulador.
- Pendiente comprobar las consultas de otros miembros con clientes reales de ambos juegos.

## 2026-12-19 · Emblemas de rango

- El historial muestra el emblema del rango de League y VALORANT en las vistas conectada y demo. Los rangos sin clasificar no muestran emblema.
- Se omiten las divisiones vacías o `NA` y las divisiones de Maestro, Gran Maestro y Retador.
- Pasaron las pruebas unitarias Android y la compilación Dev. Se verificaron las firmas PNG de los 35 emblemas incluidos.
- Se recortaron los emblemas para que se vean con claridad. Se verificó la instalación Dev mediante SHA-256 y la presentación en la demo de League. Se cerró el emulador.
- Emblemas obtenidos de CommunityDragon y valorant-api.com. Pendiente comprobar el rango de una cuenta real.

## 2026-12-19 · Navegación del selector de modos

- League muestra «Volver» al crear sala y «Volver a la sala» al cambiar el modo de una sala. La demo vuelve al selector de juegos de prueba.
- VALORANT incluye un botón «Volver» fijo en el selector de modos. Cerrarlo conserva el modo actual.
- Compilaron Android Dev y sus pruebas unitarias. Se instaló el APK en Medium_Phone conservando datos y se verificó SHA-256. Se comprobaron las vueltas en las demos de ambos juegos y se cerró el emulador. El móvil físico permaneció conectado sin modificaciones.
- Se publicó `1a68bc1` y se verificó el hash de `origin/main`.

## 2026-12-19 · Vetos visibles en Champ Select

- Se restauró la fila superior con cinco espacios por equipo y retratos de los campeones vetados. Los espacios se actualizan al completar los vetos y se ocultan en ARAM.
- El puente combina las acciones completadas con las listas de vetos del cliente cuando faltan acciones. La demo simula vetos de ambos equipos.
- Pasaron 83 pruebas Node y las pruebas Android. Compilaron Windows Dev y Android Dev. Se copió el módulo de League a Windows Dev y se verificó su hash. Se evitó reiniciar el puente durante la partida activa.
- Pendiente instalar y verificar el APK en Medium_Phone con permiso y validar los vetos con League real después de reiniciar Windows Dev.
- Se publicó `1b87856` y se verificó el hash de `origin/main`.

## 2026-12-19 · Cromas del aspecto equipado

- Champ Select muestra «Cambiar croma del aspecto equipado» únicamente cuando ese aspecto tiene cromas. El selector de aspectos permite equipar la skin y el botón separado muestra sus cromas.
- El puente valida que el croma pertenezca al aspecto equipado y esté disponible. La demo simula la misma regla y conserva la selección al cambiar de croma.
- Pasaron 83 pruebas Node y las pruebas Android. Compilaron Windows Dev y Android Dev. Se copió el módulo de League a Windows Dev y se verificó su hash. El puente abierto durante una partida requiere reiniciarse al terminar.
- Pendiente instalar y verificar el APK en Medium_Phone con permiso y comprobar el flujo con League real.
- Se publicó `7fdf668` y se verificó el hash de `origin/main`.

## 2026-12-19 · Tiempo de cola y confirmación de League

- La cola usa `timeInQueue` del cliente para recuperar el tiempo acumulado al conectar tarde. Si el cliente no lo comunica, se indica que no está disponible.
- La confirmación convierte los segundos transcurridos en una cuenta atrás de diez segundos y actualiza el anillo localmente. La demo simula ambos tiempos y la pantalla de confirmación deja de mostrar el cronómetro de cola.
- Se observó el tiempo de cola en el cliente real. Pasaron 82 pruebas Node y las pruebas Android. Compilaron Windows Dev y Android Dev. Se instaló el APK Dev en Medium_Phone conservando datos y se verificó SHA-256. Se comprobó el anillo en la demo y se cerró el emulador.
- Se copió el módulo actualizado a Windows Dev y se verificó su hash. El puente que ya estaba abierto conserva el módulo anterior hasta reiniciarse. Se evitó interrumpir la partida activa. Pendiente verificar la confirmación con League real después del reinicio.
- Se publicó `5fd7fc3` y se verificó el hash de `origin/main`.

## 2026-12-19 · Transición a la carga de League

- Android mantiene la comprobación de conexión durante hasta diez minutos tras una pausa breve. Las desconexiones explícitas siguen deteniendo el contacto. Android puede suspender el proceso en segundo plano.
- Si League retira la sesión de selección durante la carga, el puente vuelve a consultar la fase. La app distingue carga, reconexión y espera de resultados. La demo simula la transición.
- Se comprobó que el cliente local comunicaba `InProgress` durante la revisión. Pasaron 80 pruebas Node y las pruebas Android. Compilaron Windows Dev y Android Dev; Windows Dev se actualizó y se verificó el hash del módulo de League.
- Pendiente instalar y verificar el APK en el emulador con permiso y reproducir la carga con el móvil real.
- Se publicó `a362dde` y se verificó el hash de `origin/main`.
- Con permiso se inició Medium_Phone, se instaló el APK Dev conservando datos y se verificaron su SHA-256 y el arranque de la app. Se cerró el emulador y se confirmó que no quedaban procesos ni dispositivos ADB. Sigue pendiente reproducir la carga con el móvil real.

## 2026-12-19 · Recuperación de conexión y primera elección

- Android inicia la comprobación de reconexión tras el primer fallo de transporte en League y VALORANT. La búsqueda del PC añade un intento UDP local por dirección cuando la red bloquea las difusiones, con verificación del certificado guardado y ping autenticado.
- Champ Select muestra el equipo de la primera elección y el jugador aliado cuando se conoce. La demo simula el orden y ARAM no muestra un primer turno.
- Pasaron 79 pruebas Node y las pruebas unitarias Android. Compilaron Windows Dev y Android Dev. Pendiente instalar y verificar el APK en el emulador con permiso, además de reproducir el corte con el PC y el móvil reales.
- Windows Dev se actualizó y se comprobó el hash de `league.mjs`. Los commits `503d629` y `4d803a6` se publicaron y se verificó `origin/main` en `4d803a6`.

## 2026-12-19 · Diagnóstico fuera de las salas

- Se retiró el botón de diagnóstico de las salas de League y VALORANT, tanto conectadas como en demo. Sigue disponible desde la vinculación y el widget.
- Compiló Android Dev y pasaron las pruebas unitarias. Se verificó `git diff --check` y el push de `f35f6ea` a `origin/main`.
- Pendiente instalar y verificar el APK en el emulador tras recibir permiso para iniciarlo.

## 2026-12-19 · Widget, reconexión, diagnóstico e historial

- Android ofrece un widget ajustable con la hora de la última verificación y acceso al diagnóstico. El diseño compacto y el ampliado se adaptan al espacio disponible.
- La conexión comprueba cambios de red, recupera la dirección del PC vinculado y reintenta con esperas crecientes. El diagnóstico distingue red ausente, PC sin respuesta y vinculación caducada. Android puede suspender el trabajo en segundo plano.
- League y VALORANT muestran rango competitivo y partidas recientes con paginación. League incluye Solo/Dúo y Flexible cuando el cliente los devuelve. Las demos usan datos locales.
- Pasaron 78 pruebas Node y las pruebas unitarias Android. Compilaron Windows Dev y Android Dev. Se instaló el APK Dev conservando datos y se verificó SHA-256 en Medium_Phone. Se comprobó el widget y el diagnóstico, ambas demos y la vista de dos columnas con tamaño de tableta. Se cerró el emulador autorizado y se restauraron sus dimensiones.
- Los commits `9c559ea` y `f2eb199` se publicaron en `origin/main` y se verificó el hash remoto. Queda validar la reconexión tras cambiar de red y los datos de historial y rango con cuentas reales de ambos juegos.

## 2026-12-19 · Elecciones de ARAM y conexión guardada

- El puente consulta las cartas ofrecidas por el cliente de League y valida la elección por separado de la reserva. Android y la demo de ARAM mantienen ambas secciones.
- Android conserva la última vinculación cifrada y permite conectar al último PC guardado. League y VALORANT mantienen contacto mientras la app está visible. Windows deja de mostrar el móvil conectado tras 15 segundos sin contacto.
- Pasaron 75 pruebas Node y las pruebas unitarias Android. Compilaron Windows Dev y Android Dev. Los commits `f897fa6`, `b81dccc` y `1933788` se publicaron en `origin/main` y se verificó el hash remoto. Al recuperar una conexión de League se actualiza también el contacto periódico.
- Pendiente verificar la instalación del APK en el emulador autorizado y probar las cartas y la reconexión con el cliente real tras reiniciar Windows.

Base publicada en GitHub: DraftLink 0.5. Android se vincula al proceso de la bandeja de Windows mediante QR o PIN en la red local.

## Funciones implementadas

- Crear y abandonar salas, seleccionar modo, elegir posiciones, buscar o cancelar partida, aceptar o rechazar manualmente.
- Enviar y responder invitaciones. La lista muestra primero los amigos conectados y usa las carpetas disponibles del cliente.
- Selección de campeón con retratos, intención de pick, preselección en pick o ban, confirmación manual y controles de intercambio de posición u orden.
- Barra de runas y hechizos, cambios inmediatos de hechizos y editor de runas del parche 26.24.
- Selector visual de skins tras fijar campeón, con candado para las que el cliente no permite equipar. La demo simula el recorrido sin enviar acciones a League.

## Cambios de esta tarea

### Vetos por equipo y dodge manual

- Los vetos completados se agrupan por equipo y se ordenan por la celda del invocador. Se muestran los nombres aliados disponibles y las posiciones anónimas rivales.
- Se añadió Dodge con confirmación durante la selección. El puente solicita salir de la sala únicamente si la fase sigue siendo selección.
- Se muestra el tiempo de penalización activa cuando el cliente local lo comunica en los errores de búsqueda. La API pública consultada no documenta la fecha del último dodge ni el siguiente nivel de penalización.
- Pasan las 26 pruebas de league.test.mjs y git diff --check. Android Dev compiló fuera del entorno restringido tras fallar la carga nativa de Gradle dentro del entorno. No se inició el emulador.
- Pendiente verificar la salida y los datos de penalización con el cliente real, así como la presentación de los vetos en Android.

### Uso bajo demanda del emulador

- Se cerró `Medium_Phone` para liberar recursos. El usuario solicita permiso previo antes de cada inicio y cierre al terminar las pruebas. Se registró la preferencia en `AGENTS.md`.

### Emulador Android para pruebas

- Se inició `Medium_Phone` en segundo plano, sin ventana ni guardado de snapshot. ADB lo detecta como `emulator-5554`.
- Se instaló RiftBeacon Dev solo en el emulador y se verificó el arranque y el comando de entrada ADB. El móvil físico permanece conectado sin cambios.
- GitHub y Computer Use ya están disponibles. Figma se dejó sin conectar porque el proyecto no usa diseños de Figma actualmente. Sin cambios de código.

### Complementos recomendados

- Se revisaron las opciones para el proyecto. GitHub, ADB y la skill unslop-anything ya están disponibles; Figma sería útil si se trabaja con diseños allí. Para navegación automatizada fiable se recomienda un emulador Android local. No se instaló ningún complemento nuevo ni se modificó código.

### Segundo intento de control ADB

- Tras reconectar el móvil con la opción de seguridad activada, la pulsación sigue fallando con `INJECT_EVENTS`. Android 15 / HyperOS 2.0 informa del permiso concedido a `com.android.shell`, aunque la inyección se rechaza en ejecución. Queda pendiente la navegación manual para la revisión visual.

### Comprobación de pulsaciones ADB

- El móvil sigue conectado y permite capturas. La pulsación de prueba en la demo volvió a fallar con `INJECT_EVENTS`; queda pendiente habilitar la depuración USB de seguridad y repetir la prueba. Sin cambios de código.

### Revisión visual en móvil físico

- ADB detectó el móvil y se inspeccionó la pantalla de vinculación de RiftBeacon Dev. Se guardó el informe en `.unslop-anything/visits/2026-12-16-2238-pairing-visual.md`.
- El dispositivo rechazó las pulsaciones remotas por falta de `INJECT_EVENTS`. Queda revisar las demás pantallas cuando se abran manualmente. No se modificó la interfaz.

### Revisión de interfaz con unslop-anything

- Se revisaron la vinculación, el selector de juego y la sala de League mediante código. Informe en `.unslop-anything/visits/2026-12-16-2236-pairing-home.md`.
- Se detectaron oportunidades en los mensajes de conexión, las etiquetas de confirmación y los tamaños de controles. El detector no admite las vistas Java del proyecto y ADB no mostró dispositivos conectados.
- No se modificó la interfaz. Pendiente verificar visualmente accesibilidad y tamaños en Android y decidir qué mejoras aplicar.

### Instalación de unslop-anything

- Se instaló la skill global de Codex en `~/.codex/skills/unslop-anything` desde el repositorio de GitHub. Se verificó el hash de `SKILL.md`.
- El instalador Python no estaba disponible y se usó una copia del directorio de la skill mediante Git. No se modificó código de la aplicación. Pendiente comprobar su disponibilidad en el siguiente turno y realizar una auditoría si se desea.

### Avisos, autoaceptación y chromas

- El monitor avisa al detectar una partida y al enviar la aceptación. Reintenta la autoaceptación si la confirmación sigue pendiente y recupera la vigilancia cuando cambia o desaparece temporalmente la conexión.
- El selector de aspectos permite abrir los chromas, muestra candados para los no disponibles y el puente valida la propiedad antes de equiparlos.
- Pasan las 32 pruebas automatizadas. Windows Dev y Android Dev compilan correctamente. Pendiente verificar avisos, reconexión, autoaceptación y chromas con League y un móvil reales.

### Estado del vigilante de desarrollo

- Se comprobó que `scripts/dev.ps1` está ejecutándose desde el acceso directo RiftBeacon Dev y que ADB no muestra dispositivos conectados. La instalación automática espera un dispositivo autorizado. No se modificó código.

### Reconexión del PC guardado

- Android prueba primero la dirección guardada y después la difusión de las interfaces de red. Un candidato fallido ya no interrumpe toda la búsqueda.
- La pulsación manual se informa aunque haya una reconexión automática en curso y muestra un mensaje si falla.
- Android Dev compiló correctamente con Gradle. Pendiente probar la reconexión en la red real, tanto con IP estable como con IP cambiada.
- Pasan las 33 pruebas. Se actualizó `outputs/DraftLink-Dev.apk` y se verificó el push de `81e5d18` a `origin/main`.

### Chat y solicitudes de intercambio en selección

- El puente prioriza la conversación exacta de selección, admite mensajes de grupo y conserva temporalmente los mensajes propios enviados mientras aparece el historial del cliente.
- Android muestra las solicitudes recibidas de rol y pick order con botones para aceptar o rechazar.
- Pasan las 33 pruebas automatizadas y Android Dev compila con Gradle. Pendiente verificar el chat y los intercambios con League y un móvil reales.
- Se actualizó el módulo del puente en `outputs/DraftLink-Windows.zip` y se guardó el APK de desarrollo en `outputs/DraftLink-Dev.apk`. El APK de producción conserva su versión anterior.
- El commit `d84e212` se subió correctamente a `origin/main`.

### Notificaciones de partidas en Android

- Se eliminó el aviso permanente de conexión. El monitor de League usa un servicio vinculado a la actividad y muestra avisos al encontrar partida o entrar en selección de campeón.
- Las acciones Aceptar y Rechazar se reciben desde la notificación. El aviso de selección se retira al salir de esa fase.
- Android Dev compiló correctamente con Gradle. Queda probar las acciones y la vigilancia con la pantalla apagada en un móvil físico. Android puede cerrar el proceso en segundo plano y detener la vigilancia.

### Detección del SDK de Android en desarrollo

- Se comprobó que ADB existe en `C:\platform-tools` y en el SDK habitual. `adb devices -l` no mostraba dispositivos conectados. Queda conectar el móvil al puerto de depuración inalámbrica después del emparejamiento.
- El emparejamiento inalámbrico por código terminó correctamente, pero el puerto indicado no aceptó conexiones TCP. Android Dev se instaló primero desde Files y luego se verificó que ADB podía actualizarlo por USB. Se comprobó que el script actualiza Windows Dev y Android Dev cuando está en ejecución. Las sesiones iniciadas desde esta herramienta no muestran una ventana de PowerShell en el escritorio y se detuvieron. Se creó `C:\Users\Usuario\Desktop\RiftBeacon Dev.lnk` para iniciar el vigilante desde la sesión visible de Windows. La actualización inalámbrica queda pendiente de corregir la conexión ADB Wi-Fi.
- `scripts/dev.ps1` detecta el SDK desde `local.properties`, las variables de Android o la ruta habitual del perfil de Windows. Configura `ANDROID_HOME` durante la ejecución y restaura su valor al salir. ADB utiliza la misma detección.
- Se verificó `-Once -SkipWindows -BuildOnly` con una compilación Android Dev correcta. Pendiente comprobar la instalación en el móvil conectado.

### Actualizaciones locales de desarrollo

- `scripts/dev.ps1` vigila los fuentes, recompila Windows y Android, reinicia RiftBeacon Dev y despliega Android Dev mediante ADB cuando hay un dispositivo autorizado.
- Android Dev usa `dev.draftlink.dev` y desactiva el actualizador público. Windows Dev mantiene sus credenciales en una carpeta separada y permite el cierre controlado desde el script. Se debe cerrar Windows de producción para liberar los puertos.
- Se documentó el flujo en ambos README. Se verificaron las compilaciones Dev de Windows y Android, el identificador Android de producción y las 32 pruebas del puente.
- ADB no detectó dispositivos conectados. El arranque de Windows Dev y su cierre controlado quedan pendientes de prueba con la aplicación de producción cerrada.

### Hovers de los aliados en League

- El puente incluye la intención de elección de cada aliado y la preselección de su acción de pick cuando el cliente la expone.
- Android muestra el retrato y nombre del campeón preseleccionado antes de fijarlo. Las intenciones de veto quedan separadas y no se muestran hovers ocultos de rivales.
- Pasan las 32 pruebas, incluidas las de intención de aliados. Java y D8 compilan, el APK verifica firmas v2/v3 y se comprobó el hash del puente del ZIP de Windows. Pendiente validar la visibilidad de intenciones con una lobby real.

### Posición del selector de idioma

- La bandera se alinea a la derecha de la cabecera DraftLink / 04 en la pantalla principal y la sala.
- Java y D8 compilan, pasan las 31 pruebas y se verificó la firma v2/v3 del APK actualizado. La comprobación visual en Android queda pendiente porque ADB no pudo iniciar su servicio en esta sesión.

### Preselección tras el veto en League

- Al completar el veto aparece la opción de preseleccionar un campeón mientras se espera el turno de elección.
- Si League rechaza la preselección anticipada, el puente la conserva y vuelve a enviarla al comenzar el turno propio. El campeón sigue sin fijarse hasta la confirmación manual.
- Pasan las 31 pruebas, incluidas las transiciones tras el veto. Se actualizó el ZIP de Windows y se verificó el hash de `league.mjs`. Pendiente probarlo con una selección real de League.

### Estabilidad de la conexión de League en Android

- Se serializan las solicitudes de pantalla y del monitor de avisos al puente. Las respuestas de puente ocupado se reintentan con espera breve.
- Los fallos temporales conservan la última pantalla válida. Tras varios fallos se muestra un aviso discreto y se reintenta la conexión, incluida la búsqueda del PC si cambia de dirección. Solo un rechazo explícito de credenciales vuelve al enlace.
- El monitor conserva el aviso de partida durante errores temporales para evitar alertas repetidas.
- Pasan las 29 pruebas del puente. Java y D8 compilan y se verificó la firma v2/v3 de `outputs/DraftLink.apk`. Pendiente comprobar la estabilidad con League y Android reales.

### Selector de modos de VALORANT según la referencia

- El botón Modos de juego abre un panel oscuro con secciones Núcleo, Tiempo limitado, Calentamiento, Arcade y Personalizada. Las filas muestran una marca para el modo activo y un candado para las opciones no disponibles.
- Las colas seleccionables dependen de la lista del cliente. Los modos limitados aparecen cuando están disponibles. La partida personalizada y el entrenamiento se muestran bloqueados si el cliente no los ofrece como colas.
- Pasan las 29 pruebas. Java y D8 compilan y se verificó la firma v2/v3 del APK actualizado en `outputs/DraftLink.apk`. Pendiente revisar la apariencia y las colas con Android y VALORANT reales.

### Modos, colección y estados de partida

- VALORANT agrupa las colas disponibles por categorías. La selección de agentes muestra los no adquiridos con candado. La colección agrupa los aspectos por arma del juego y muestra imágenes, propiedad y selección equipada.
- La lectura del equipamiento intenta la versión v3 y recurre a v2 si no existe. Se consulta el estado de partida de VALORANT antes de abrir la sala. Tras una partida se ofrece Play again para volver a la cola actual.
- Ambos juegos muestran el estado de partida y permiten desconectar. VALORANT también permite desconectar desde las demás pantallas. League muestra candados de propiedad en el selector de campeones y conserva la selección permitida por el cliente, incluida la rotación gratuita.
- Pasan 29 pruebas. Java y D8 compilan y el APK verifica firmas v2/v3 con el certificado anterior. Se actualizaron los paquetes de `outputs/` y se verificaron los módulos del ZIP.
- No había imagen de referencia accesible en el chat. Pendiente comprobar las rutas privadas, los estados de fin de partida y la apariencia con cuentas reales y Android físico.

### Autoaceptación y aviso de selección en Android

- Al elegir League aparece una casilla persistente para autoaceptar partidas, desactivada inicialmente. El servicio de conexión responde también cuando Android está en segundo plano.
- El monitor avisa al entrar en selección de campeón una vez por transición. La aceptación comprueba que la confirmación siga pendiente.
- Pasan las 26 pruebas del puente. Java y D8 compilaron correctamente. Pendiente validar la autoaceptación en segundo plano y los avisos con League y un móvil físico, con permiso de notificaciones.
- Se regeneraron `outputs/DraftLink.apk` y `outputs/DraftLink-Windows.zip` con los cambios. Se verificaron las firmas v2/v3 del APK con el mismo certificado y el hash de `league.mjs` dentro del ZIP. Se conservaron copias anteriores en `work/autoaccept-build/`.

### 0.8.0 · Integración inicial de VALORANT

- Tras vincular Android se elige League o VALORANT. El flujo de League se conserva.
- El puente consulta Riot Client y VALORANT para la sala, colas, invitaciones, selección manual y colección. Android actualiza la selección periódicamente y muestra imágenes de agentes y aspectos disponibles.
- Se compilaron Android y Windows, se verificó la firma del APK y pasan 23 pruebas con datos simulados. Paquetes en `outputs/`.
- Pendiente validar con una cuenta real las rutas privadas, la región, los permisos de cola y colección y las selecciones de aliados. Riot puede cambiar o restringir estas interfaces.

### GitHub y documentación

- Se integró el historial remoto con el local y se subieron los commits pendientes a `origin/main` sin forzar el push.
- Se actualizó el README de RiftBeacon con instrucciones de conexión, funciones, desarrollo y capturas actuales de Windows y Android. Android usa la demo del emulador y Windows muestra códigos ficticios.
- Se verificaron las capturas y se comprobará el hash remoto tras publicar este cambio.

### Instrucciones de Git

- AGENTS.md recuerda crear commits en inglés y subirlos a `origin` en GitHub. Se verificó que el remoto apunta al repositorio de la app.
- AGENTS.md y PROJECT_STATE.md siguen excluidos de Git como archivos locales.

### 0.7.11 · Carpetas de amigos

- El selector de invitaciones muestra las carpetas del usuario como grupos expandibles y contraíbles. Los amigos desconectados aparecen en un grupo separado al final.
- El puente devuelve también las carpetas vacías y conserva nombres personalizados cuando el cliente los proporciona.
- Se compilaron Android y Windows, se verificó la firma del APK y pasan las 20 pruebas automatizadas. Se actualizaron los paquetes de `outputs/`.
- Pendiente comprobar la organización de carpetas con una cuenta real de League y Android.

### Control de versiones

- Se recuperó en el repositorio principal el historial de `.draftlink-source/main`, que contenía el historial original. Se configuró `origin` con la URL del repositorio original.
- Se excluyeron `work/` y `outputs/` para evitar incluir compilaciones y claves locales. AGENTS.md indica crear commits en inglés para cada cambio futuro.
- Pendiente publicar los commits en GitHub si se desea actualizar el remoto.

### 0.7.10 · RiftBeacon

- Tras aceptar o rechazar, el diálogo muestra el estado de espera hasta que League abandona ReadyCheck. Se cierra al volver a la sala, cola o selección.
- Android reproduce una señal original de tres notas al detectar partida, en primer plano y mediante el servicio en segundo plano. La opción de sonido se guarda en la pantalla de creación de sala y respeta el modo silencio del dispositivo. No se encontró un archivo independiente del sonido de League para reutilizarlo.
- Arena clásica usa la cola 1700 y conserva Arena 3x6 (1750) como opción. Falta confirmar qué colas admite el cliente de la región y si desaparece HTTP 500.
- El nombre visible es RiftBeacon. El icono generado está en `docs/branding/riftbeacon.png` y se integra como icono Android. Se conservan identificadores internos para mantener los datos y vínculos existentes.
- Compilaron Android y Windows, se verificó la firma del APK y pasan las 20 pruebas automatizadas. Paquetes actualizados en `outputs/DraftLink.apk` y `outputs/DraftLink-Windows.zip`.
- Pendiente probar la transición de confirmación, sonido, opción de silencio, icono y creación de Arena con League y un dispositivo físico.

### 0.7.9 · Chat y creación de sala

- El chat de selección permanece abierto al enviar y consulta los mensajes cada 1,5 segundos mientras está visible. Se eliminó el botón Recargar. Si falla el envío, se recupera el texto cuando el campo sigue vacío.
- El puente admite ambas formas de respuesta del historial, ordena por fecha y mejora la identificación de la conversación y los autores.
- Se alinearon las tarjetas de creación de sala mediante la alineación vertical de la cuadrícula.
- Pasan las 20 pruebas automatizadas. Se compilaron Android y Windows y se verificó la firma del APK con el mismo certificado anterior. Los paquetes están en `outputs/DraftLink.apk` y `outputs/DraftLink-Windows.zip`.
- Pendiente comprobar mensajes propios y de compañeros con League y un Android físico, así como la alineación visual en el dispositivo.

- Android 0.7.8 comprueba actualizaciones al abrir sin mostrar avisos si no hay novedades o falla la consulta. La búsqueda manual muestra el resultado y los errores.
- Se recompiló el APK y se verificó su firma.

- 0.7.7 guarda el vínculo en Windows con DPAPI y en Android con Android Keystore. El puente arranca en segundo plano con DraftLink y anuncia su identidad en la red local.
- Android intenta reconectar al abrir y reintenta cada 15 segundos mientras está en la pantalla de conexión. Desconectar desde Android borra el vínculo local. Generar códigos nuevos en Windows renueva las credenciales.
- Se compilaron ambos paquetes, se verificó la firma del APK y pasan las 19 pruebas existentes. Falta validar la reconexión tras reiniciar ambos dispositivos en una red real.

- Windows 0.7.6 permite activar el inicio con Windows y la actualización automática desde el menú del icono de la bandeja. La búsqueda manual también está en ese menú.
- Las preferencias se guardan por usuario. La actualización automática está desactivada inicialmente y comprueba al iniciar y cada seis horas cuando está habilitada.
- Se compiló el ejecutable y se actualizó el ZIP de Windows. Falta verificar el inicio de sesión y la actualización automática con una release real.

- 0.7.5 muestra Play again y Salir al finalizar la partida. El puente usa las acciones de retorno y rechazo de sala de League.
- APK firmado y ZIP de Windows regenerados. Pasan 19 pruebas del puente. Pendiente comprobar el retorno con una premade real.

- En 0.7.4 la selección muestra el nombre de los aliados cuando League lo expone. Si está oculto, muestra la posición disponible. El puente evita consultar perfiles ocultos.
- APK y ZIP recompilados. Firma del APK verificada y 19 pruebas del puente correctas. Falta validar la visibilidad de nombres con una premade real.

- La versión 0.7.3 resuelve el nombre de quien envía una invitación mediante su perfil cuando falta en la invitación.
- En selección, tocar el retrato o la flecha de un aliado abre un menú con los intercambios disponibles de posición y orden.
- Se recompilaron Android y Windows, se verificó la firma del APK y pasan las 19 pruebas del puente. Falta comprobar los intercambios con League abierto.

- Windows muestra un único botón de búsqueda con texto de alto contraste. Si hay una versión nueva, el diálogo ofrece Actualizar y Cancelar.
- Android usa acciones de notificación mediante el servicio en primer plano para aceptar o rechazar partidas.
- Se generaron los paquetes 0.7.2, se verificó la firma del APK y pasan las 19 pruebas del puente. Falta validar las notificaciones en un móvil físico.

- Se confirmó que GitHub no tiene releases publicados. Se preparó la versión 0.7.1 para Android y Windows. Ambas muestran un diálogo al comprobar actualizaciones al abrir. Se conserva la búsqueda manual.
- Se regeneraron el APK firmado y el ZIP de Windows. Pasan las 19 pruebas del puente. Queda publicar una release para probar la actualización entre versiones.

- Android permite leer, recargar y enviar mensajes en el chat de equipo durante la selección de campeón. La lobby consulta el perfil si falta el nombre y permite expulsar o ceder el liderazgo con confirmación. El puente valida la fase, el líder y el miembro. Practice Tool oculta las posiciones.
- Pasan 19 pruebas del puente. APK compilado y con firma verificada. ZIP de Windows actualizado con el puente nuevo. Falta validar las acciones y el chat con League abierto.

- Se añadió ACCESS_NETWORK_STATE para programar la búsqueda de actualizaciones y se manejan los errores de programación sin interrumpir el arranque. Se recompiló el APK y se verificaron el manifiesto y la firma. Falta confirmar el arranque en el móvil.

- Las filas de la lobby muestran los dos iconos de posición a la derecha del nombre y el texto de las posiciones debajo.
- Android compiló con javac y D8 y se verificó la firma del APK actualizado en `outputs/DraftLink.apk`. Falta comprobar la disposición en un dispositivo físico.

- AGENTS.md y PROJECT_STATE.md se conservan localmente y están excluidos por .gitignore. Se retiraron de la rama pública main de GitHub. Los commits anteriores aún pueden contenerlos. Reescribir el historial requiere autorización por su impacto en otros clones.

- Android consulta GitHub Releases al abrir y mediante una tarea periódica con red. Ofrece notificación y diálogo para actualizar o cancelar. Verifica SHA-256, paquete, versión y firma antes de solicitar la instalación al sistema. Tras instalar intenta reabrir la app y ofrece una notificación de apertura.
- Windows permite buscar y actualizar desde la ventana de la bandeja. Verifica SHA-256 y versión del ZIP, usa un proceso auxiliar para sustituir los archivos con copia de respaldo y vuelve a abrir DraftLink.
- La versión preparada es 0.7.0. El script de Windows empaqueta la carpeta `Windows` y el README documenta la publicación de releases. El repositorio público consultado no tiene releases publicados.
- Se compilaron Java y C#, se verificó la firma del APK, se analizó el manifiesto binario y se probaron las comparaciones de versiones. Pasan las 17 pruebas del puente. Se generaron el APK y el ZIP en `outputs`. Gradle no pudo conectar con su proceso auxiliar, por lo que se usó compilación directa.

- Windows oculta el desplegable de IP y selecciona automáticamente una dirección privada, priorizando adaptadores LAN con puerta de enlace.
- Los cinco iconos adjuntos se incluyen en Android y se usan en las filas de miembros, los botones de posición y el selector previo a la búsqueda. Relleno conserva su icono anterior.
- Se compilaron el APK y el ejecutable de Windows. La firma del APK es válida y pasan las 17 pruebas del puente. El ZIP de Windows contiene el ejecutable nuevo. No se pudo sobrescribir `outputs/Windows/DraftLink.exe` por estar bloqueado.

- En la lista de invitaciones, la carpeta predeterminada aparece como «General» y se conservan los nombres de las carpetas personalizadas.
- En las salas de la Grieta, dos iconos muestran las posiciones locales. Al tocar uno se abre un selector visual inferior. Elegir una posición actualiza las preferencias e intercambia las dos si coinciden. La demo permite probar el selector.
- Pasan las 17 pruebas del puente. Se compiló Android con javac y D8 y se verificó la firma del APK. Se actualizaron el APK y el ZIP de Windows en `outputs`. Gradle no pudo acceder a su biblioteca nativa en la caché del usuario, por lo que se usó la compilación directa.

- La fase de planificación escribe en la acción local de pick sin completarla. La prueba cubre la separación del veto.
- Practice Tool envía el identificador 3140 con la configuración de sala personalizada.
- Mientras el móvil está vinculado, Android puede vigilar las partidas en segundo plano mediante un servicio visible. La notificación permite aceptar o rechazar manualmente. En Android 13 o posterior requiere permiso de notificaciones.

## Pendiente

- Publicar una release con ambos archivos y sus digests de GitHub para probar una actualización real. Validar instalación y reapertura en Android y sustitución/reapertura en Windows.
- Conservar la clave de firma del APK instalado para futuras actualizaciones.
- Verificar la selección automática de IP en equipos con varias redes y la visualización de los iconos en Android físico.
- Comprobar el selector y la sincronización de posiciones con League abierto y en un dispositivo Android físico.
- Verificar en League abierto si el cambio resuelve HTTP 500 y si el cliente admite la escritura de intención durante los 15 segundos iniciales.
- Probar la notificación, sus dos acciones y la recuperación de la sesión en un dispositivo físico.
- Validar modos temporales, intercambios, inventario de skins e invitaciones con cuentas reales.

Las 15 pruebas automatizadas del puente pasan con respuestas simuladas.

## 0.8.1 · Idioma y documentación

- Android permite elegir español o inglés desde la bandera del idioma activo y guarda la preferencia. Se tradujeron las etiquetas de la interfaz; los nombres proporcionados por los juegos dependen del cliente.
- README.md es la guía principal en inglés. README.es.md conserva la versión española y ambos documentos se enlazan.
- Se compilaron Android y Windows, se verificó la firma del APK y pasaron 23 pruebas del puente. En el emulador se comprobó el cambio a inglés y la etiqueta de la bandera.
- Pendiente validar el cambio de idioma en un dispositivo físico y las pantallas con datos de juego reales.

## Revisión del inicio de Windows

- Se revisó Tray.cs. La opción registra el ejecutable entre comillas en HKCU Run. Al iniciar se crea el icono y se arranca el puente en segundo plano. La ventana se muestra al abrir el panel desde la bandeja. Se puede mostrar un aviso de bandeja al iniciar.
- Se compiló el código actual. En la sesión real se observó la entrada Run y un proceso DraftLink con MainWindowHandle igual a 0. No se reinició Windows ni se lanzó una segunda instancia para evitar interferir con la activa.
- Pendiente confirmar el inicio tras cerrar sesión o reiniciar Windows. La ruta registrada debe seguir existiendo.

## 0.8.2 · Revisión de seguridad

- Se limitaron intentos de vinculación, tamaños de respuestas e imágenes, destinos HTTPS de imágenes y conexiones del puente a IPv4 privadas. Se retiraron variables de entorno de Node que podían alterar TLS.
- Windows verifica la firma del mismo editor cuando la instalación está firmada. El empaquetado valida la firma de Node y admite firmar DraftLink con un certificado propio. Se corrigió la lista de archivos de actualización de VALORANT.
- Android solicita confirmación antes de actualizar y ofrece reapertura por notificación. Se documentaron las limitaciones de firma y los falsos positivos en SECURITY.md.
- Pasan 25 pruebas. Android y Windows compilan. Se verificó el APK v2/v3 con la misma firma anterior, se comprobó WinVerifyTrust con un archivo firmado y otro sin firma, y Defender no informó detecciones en el análisis local.
- Pendiente firmar Windows con un certificado de confianza, migrar la clave Android de depuración de forma planificada si procede, probar actualizaciones firmadas en dispositivos reales y revisar VirusTotal sobre los archivos finales. No se subieron archivos a VirusTotal.

## Cambio de nombre a RemoteQueue

- Android y Windows muestran RemoteQueue en sus títulos, bandeja y mensajes. Se actualizaron la documentación y los textos de desarrollo.
- Se conservan el icono actual, los identificadores internos y los nombres de archivos de actualización para mantener la compatibilidad con vínculos e instalaciones existentes.
- Compilaron Windows Dev y Android Dev. Se verificó la etiqueta RemoteQueue Dev en el manifiesto generado y git diff --check. No se inició el emulador.
- Pendiente comprobar visualmente el nombre en dispositivos reales.

## Nombres y roles en selección de League

- El puente reconoce UNHIDDEN y VISIBLE para mostrar el nombre público. Para aliados ocultos utiliza los alias de las cinco posiciones de selección y conserva el rol asignado sin consultar perfiles ocultos.
- Android muestra nombre o alias seguido del rol, por ejemplo angeldust - Apoyo o Raptor - Superior. En salas previas se conservan las preferencias de posición disponibles.
- Pasan las 36 pruebas del puente y se compilaron Windows Dev y Android Dev. Se forzó una compilación Android completa sin iniciar el emulador.
- Pendiente contrastar el orden de los alias con una selección real de League y comprobar la presentación en un móvil.

## Regeneración del código al desconectar Android

- El puente revoca las credenciales al recibir Desconectar y notifica a la bandeja de Windows. Windows reinicia el puente con credenciales nuevas y muestra un QR y PIN nuevos al abrir el panel.
- Se verificaron 37 pruebas, la compilación Windows Dev y una prueba de integración HTTPS con puertos temporales. La sesión anterior recibió HTTP 403 después de desconectar.
- Pendiente comprobar la transición visual completa con Windows y un móvil Android reales. No se inició el emulador.

## Demo offline de VALORANT

- Probar sin PC permite elegir League o VALORANT. VALORANT simula modos, cola y cancelación, selección y fijación de agentes, partida y vuelta a la sala, invitaciones y equipamiento de aspectos.
- Se incluyen 30 agentes y 102 variantes de aspectos de ejemplo con imágenes locales. valorant-artwork.mjs permite regenerar el catálogo desde Valorant API.
- Pasan las 38 pruebas Node y las 2 pruebas unitarias Android. Gradle compiló Android Dev y se verificaron los 133 recursos de VALORANT dentro del APK.
- Pendiente comprobar el recorrido visual en un dispositivo Android. No se inició el emulador.

## Filtros de posición y aspecto seleccionado

- El selector de elección y veto de League incorpora pestañas de posición y búsqueda por nombre combinables. La tabla local procede de championrates de Meraki Analytics, parche 16.3, e incluye posiciones con al menos el 10 % del uso del campeón.
- El selector de aspectos marca el aspecto informado por el cliente, incluido el aspecto base de un chroma. El banner usa el aspecto seleccionado del jugador local durante la selección.
- Android Dev compiló correctamente y pasan las 22 pruebas de league.test.mjs. Se verificó git diff --check. No se inició el emulador.
- Pendiente comprobar visualmente filtros y aspectos con League y Android reales. La tabla de posiciones es una instantánea y requiere actualización cuando cambie el metajuego.

## Colección visual de VALORANT

- Android muestra las armas equipadas agrupadas por categoría. Al tocar un arma abre sus aspectos y variantes, con disponibles primero y candado para los demás.
- El puente consulta el equipamiento real y valida la propiedad antes de equipar. La demo simula el equipamiento con un catálogo local de 2.997 variantes y miniaturas agrupadas en hojas JPEG.
- Se regeneraron los recursos con valorant-artwork.mjs y valorant-atlas.ps1. Pasan 40 pruebas Node y 3 pruebas unitarias Android. Compilaron Android Dev y Windows Dev.
- Pendiente validar la apariencia y el cambio de aspecto con VALORANT y Android reales. No se inició el emulador.

## Roles prioritarios y autofill

- La sala muestra el estado de autofill según los indicadores del miembro local y permite resaltar los roles escasos comunicados por League. La preferencia de resaltado se guarda en Android.
- Se añadió cobertura del puente para prioridades y protección. Pasan las 41 pruebas Node y compila Android Dev. Se consultó el cliente local para verificar los campos disponibles.
- Pendiente comprobar la presentación en una sala real desde Android.

## Autoaceptación al reabrir

- Al reconectar, Android recupera League si era el último juego activo y la autoaceptación sigue habilitada. La pantalla principal y el monitor comparten los reintentos de aceptación, comprobando que la confirmación siga pendiente.
- Compila Android Dev y pasan las 41 pruebas Node. Gradle requirió una ejecución fuera del entorno restringido para cargar su biblioteca nativa.
- Pendiente validar la reapertura y aceptación con un móvil y una partida reales. No se inició el emulador.

## Galería de chromas de League

- Al elegir una skin se abre su galería de chromas con imágenes, disponibles primero, candado para los bloqueados y opción de volver al aspecto base.
- Las imágenes se solicitan a CommunityDragon y se intenta el cliente local si faltan. Se muestra un aviso cuando ninguna fuente entrega la imagen. Se añadió una muestra en la demo de Camille.
- Compilaron Windows Dev y Android Dev. Pasan las 42 pruebas Node y git diff --check. Se comprobó una imagen de CommunityDragon; el cliente local devolvió HTTP 400 para esa imagen de prueba.
- Pendiente validar la selección y las imágenes de chromas con League y Android reales, especialmente para aspectos recientes. No se inició el emulador.

## Roles prioritarios y selección de campeón

- El resaltado de roles prioritarios queda siempre activo. Los iconos muestran un rombo cuando el cliente local devuelve el rol en `scarcePositions` de `/lol-lobby/v2/lobby`. Si faltan datos no se marcan roles. Se verificó el campo en una sala real. La API web pública de Riot no ofrece esta información de la sala.
- Las solicitudes de intercambio muestran el nombre disponible y el rol asignado. La selección muestra la cuenta atrás de la fase, identifica al jugador local en azul y señala en dorado las acciones en curso y su orden.
- Pasan las 45 pruebas Node y las pruebas unitarias Android. Compilaron Windows Dev y Android Dev con el script de desarrollo en modo BuildOnly. Se actualizó el APK Dev en `build/dev`. No se inició el emulador.
- Pendiente comprobar la presentación, los tiempos y los intercambios durante una selección real en Android.

## Nombres públicos de dúos en selección

- Se leen los nombres públicos de `summonerInfo` en la sesión de selección, además de los campos directos. Se conserva el alias para nombres ocultos.
- Se añadió una prueba con nombres de dúo y datos anidados. Pasan las 46 pruebas Node, Windows Dev compila y `git diff --check` pasa.
- Pendiente confirmar con una selección real en dúo. No se inició el emulador.

## Cuenta atrás por turno de elección

- Cada jugador que está eligiendo muestra la cuenta atrás junto a su fila. Los turnos rivales activos se resaltan en rojo. Las elecciones simultáneas comparten el tiempo de fase comunicado por League.
- Pasan las 46 pruebas Node, las pruebas unitarias Android y `git diff --check`. Android Dev compila y se actualizó el APK de desarrollo.
- Pendiente comprobar la presentación en una selección real. No se inició el emulador.

## Indicadores visuales de picks simultáneos

- Se añadió una barra de tiempo de fase y se situó la cuenta atrás junto a la flecha de cada jugador que elige. Los turnos rivales activos tienen fondo y flecha rojos, con el retrato a la derecha.
- Se muestran todos los picks activos simultáneos. La barra y los contadores usan el tiempo de fase comunicado por League. La demo incluye dos rivales eligiendo a la vez.
- Pasan las 47 pruebas Node, las pruebas unitarias Android y `git diff --check`. Android Dev compila y se actualizó el APK de desarrollo.
- Pendiente comprobar la apariencia en una selección real. No se inició el emulador.

## Autoaceptación y guía de usuario

- El puente procesa las confirmaciones automáticas con prioridad mientras se cargan otras pantallas. Comprueba el estado antes de aceptar, comparte solicitudes concurrentes y permite reintentar fallos. Android usa esta ruta desde el monitor y la pantalla de League.
- Pasan las 48 pruebas Node, las pruebas unitarias Android, las compilaciones Windows Dev y Android Dev y `git diff --check`. Se añadió una prueba de concurrencia y reintento.
- Se actualizaron README.md y README.es.md con instrucciones de instalación, conexión y uso de ambos juegos. Las 20 capturas incluyen el conector de Windows con códigos ficticios y las demos Android de League y VALORANT.
- Se verificaron las referencias a las imágenes. El emulador autorizado se cerró al terminar. No se modificó el móvil físico.
- Pendiente validar la autoaceptación con una partida real. GitHub no tiene releases publicadas y no se publicó ninguna. El APK local de desarrollo usa una firma distinta del APK anterior de producción.

## Tiempos y preselección tras el veto

- El puente admite tiempos en milisegundos y segundos. Android vuelve a dibujar el reloj cuando el cliente empieza a comunicar tiempo.
- Se permite preseleccionar tras completar el veto aunque todavía no exista la acción de pick. La elección se conserva hasta que el cliente permita enviarla al turno de pick.
- Pasan las 50 pruebas Node, las pruebas unitarias Android y git diff --check. Android Dev compila. Pendiente verificar tiempos y preselección en una partida real. No se inició el emulador.

## Demos, capturas, repositorio y actualizaciones

- La demo de League simula autoaceptación, vetos, preselección, intercambios de posición y orden, solicitudes entrantes, chat y dodge. Se completaron las etiquetas inglesas y los nombres de aspectos del catálogo.
- Se renovaron las capturas inglesas de League y VALORANT y se añadió el selector de idioma a ambos README. Se conservaron las capturas españolas existentes y se mantuvo el conector de Windows en español.
- Se renombró el repositorio a turiDev7/remotequeue y se actualizaron origin, los enlaces y los actualizadores. No se publicó ninguna release.
- Pasan las 47 pruebas Node, las pruebas unitarias Android, las compilaciones Android Dev y producción de depuración y la compilación Windows. Se verificaron las referencias a capturas y git diff --check.
- El ZIP de Windows contiene solo los diez archivos admitidos por el actualizador. Una prueba local aislada con el código de preparación y aplicación rechazó un hash incorrecto, sustituyó los archivos y abrió la versión simulada 0.8.3. La prueba usó ejecutables sin firma y una fuente local.
- Android descargó y verificó un APK local de prueba firmado con la misma clave y rechazó un hash incorrecto. Se abrió el instalador del sistema, pero Play Protect bloqueó el APK de prueba por desconocer al desarrollador. La instalación completa queda pendiente de validar con una release y firma de distribución. El emulador y el servidor de prueba se cerraron.
- Windows ofrece instalación automática si se activa en la bandeja. Android comprueba periódicamente y solicita aprobación del sistema para instalar. Las pruebas de red reales de GitHub quedan pendientes de la primera release.
 
## Autoaceptación ante demoras del cliente

- El puente comprueba y reintenta las confirmaciones pendientes mientras la opción esté activa. Android sincroniza la opción al conectar y ofrece controles manuales si se acumulan fallos.
- Se añadió una prueba de reintento tras un error HTTP. No se ha reproducido el popup de report feedback con League real. Queda pendiente comprobar ese caso en una partida real.

## Capitalización del repositorio

- GitHub confirma el nombre turiDev7/RemoteQueue. Se actualizaron origin, los enlaces de los README y las URL de los actualizadores.
- Verificados los enlaces locales y git diff --check. No se publicó ninguna release.

## 2026-12-18 · Demo 5v5, runas e idioma de Windows

- Se amplió la flecha de intercambio y se añadió una vista compacta de la sala 5v5 en la demo. Se pueden simular, aceptar y rechazar solicitudes de rol y de orden de pick por separado. Los aliados simulados responden a solicitudes salientes.
- Se añadió la creación de páginas de runas mediante el cliente local, con validación de nombre y combinación. Los nombres de runas se muestran en el idioma seleccionado.
- Se corrigió la sincronización inicial del autoaceptado y se comprueban confirmaciones que llegan antes del cambio de fase. El puente reintenta ante errores temporales.
- El conector de Windows incorpora selector persistente de español e inglés, también aplicado a la bandeja y los mensajes de actualización.
- Se actualizaron ambos README y las capturas de League, con solicitudes separadas, fases limpias y ventanas de Windows con códigos ficticios. Se conservaron las capturas de VALORANT.
- Verificación: 53 pruebas de Node correctas, compilación y pruebas de Android Dev correctas, compilación de Windows correcta y git diff --check sin errores. Se revisaron las capturas en ambos idiomas y se cerró el emulador.
- Pendiente validar con el cliente real el primer autoaceptado cuando aparece el aviso de feedback y la creación de runas según los límites de la cuenta.
- Se generaron también build/Windows/DraftLink.exe y build/DraftLink-Windows.zip con el script de Windows.
- Push verificado en origin/main tras integrar el cambio remoto de README. Commit remoto 2e848c7.

## 2026-12-18 · Actualización de RemoteQueue 0.8.3

- Se sustituyó el conector de producción en uso y se creó el acceso directo RemoteQueue del escritorio. Se conservó una copia de la instalación anterior en work/desktop-backup-20261218-023553.
- Se instaló el APK 0.8.3 sobre la versión 0.8.2 del móvil conectado, con la misma firma y sin borrar datos. La firma local utilizada corresponde a la clave existente de esa instalación.
- El conector puede entregar un APK más reciente por HTTPS a un móvil vinculado. Android comprueba tamaño, SHA-256, paquete, versión y firma antes de solicitar la instalación al sistema.
- Windows admite paquetes locales preparados con -StageLocalUpdate y conserva las actualizaciones desde GitHub. La actualización automática está activada por defecto. Los paquetes portables pueden incluir el APK firmado mediante -AndroidApk.
- Verificadas las 53 pruebas Node, las pruebas unitarias Android, la compilación Windows y Android, la firma y la versión instalada. Se comprobó el rechazo de solicitudes sin autenticación y la transferencia del APK por HTTPS con hash coincidente.
- Una prueba aislada de Windows rechazó un hash incorrecto y aplicó un ZIP válido con el ejecutable y el APK. El flujo completo de instalación automática desde la interfaz Android queda pendiente de una actualización de versión posterior con confirmación del sistema.
- No se creó ninguna release pública de GitHub. Queda pendiente distribuir la compilación Dev privada a los dos móviles y confirmar sus notificaciones.

## 2026-12-18 · Apertura desde el escritorio

- El acceso directo abría una segunda instancia que terminaba silenciosamente mientras el conector seguía en la bandeja. La apertura manual ahora muestra el panel y una segunda instancia solicita mostrar el panel existente.
- El inicio con Windows puede usar --background para mantener el panel oculto. Se incrementó la versión a 0.8.4 y se sustituyó el ejecutable del escritorio. El APK firmado 0.8.4 quedó disponible en el conector para el móvil vinculado.
- Se comprobó el arranque visible, el inicio en segundo plano y la reapertura mediante RemoteQueue.lnk. Pasaron las pruebas unitarias Android y las compilaciones de ambas plataformas.
- Pendiente confirmar la instalación de 0.8.4 desde Android cuando el móvil se conecte. No se inició el emulador ni se publicó una release.

## 2026-12-18 · Acceso directo de desarrollo

- Se renombró el acceso directo RiftBeacon Dev a RemoteQueue Dev. Abre el vigilante de scripts/dev.ps1 en una consola y recompila Windows Dev y Android Dev al cambiar el código.
- Windows Dev usa su propio mutex y los puertos 18787 y 18788. Android Dev conecta a esos puertos y conserva su identificador y vínculo separados. El conector de producción sigue funcionando en 8787 y 8788.
- Se corrigió la ruta de módulos de Windows PowerShell cuando hereda rutas de PowerShell 7. El vigilante evita abrir dos consolas de vigilancia a la vez.
- Se añadió scripts/create-dev-shortcut.ps1 para recrear el acceso directo y se actualizaron ambos README.
- Verificados el acceso directo real, la instalación de Android Dev por ADB, el reinicio automático de Windows Dev tras un cambio de marca de tiempo y la continuidad del puente de producción. Pasaron 53 pruebas Node y git diff --check.
- El vigilante queda abierto en el escritorio. Para conectar Android Dev por primera vez, vincularlo con el QR de Windows Dev. No se inició ningún emulador ni se publicó una release.

## 2026-12-18 · Contador de pick y selector de páginas de runas

- El puente comunica la antigüedad de la lectura de selección. Android mantiene el contador con reloj monotónico, evita prolongarlo con muestras repetidas y lo reinicia al cambiar de turno. La barra se actualiza cada 50 ms.
- El editor de runas permite elegir otra página editable desde la cabecera. Al cambiar una página modificada solicita descartar los cambios. Guardar una página conserva la página activa.
- Pasaron 54 pruebas Node y las pruebas unitarias Android. Se compiló Android Dev y se actualizó Windows Dev. El teléfono no estaba conectado durante el despliegue, por lo que queda pendiente instalar el APK Dev mediante ADB y verificar una partida real.
- Commits 92e2038 y 4f8b33a enviados a origin/main. No se inició el emulador.

## 2026-12-18 · Crear páginas de runas con espacios libres

- El puente consulta el inventario de páginas y calcula los espacios disponibles usando las páginas editables. Vuelve a comprobar el límite antes de crear.
- La opción Crear página de runas aparece en el selector y en el editor cuando hay espacio. El editor avisa antes de descartar cambios sin guardar. La demo simula un límite de tres páginas.
- Si el cliente no comunica el inventario, se permite intentar la creación y se respeta la respuesta del cliente.
- Pasaron 56 pruebas Node, las pruebas unitarias Android y la compilación Android Dev. Windows Dev y el APK Dev se recompilaron. El móvil sigue desconectado; queda pendiente instalarlo mediante ADB y verificarlo con el cliente real. No se inició el emulador.

## 2026-12-18 · Reinicios de Windows Dev en la bandeja

- El vigilante inicia Windows Dev con --background después de compilar. El modo Dev también arranca oculto por defecto, incluso desde un vigilante anterior. El panel se abre desde la bandeja.
- Se comprobó un reinicio automático con el vigilante activo. El proceso quedó respondiendo, el puente escuchando en 18787 y sin ventana visible. git diff --check correcto. No se inició el emulador.

## 2026-12-18 · Tarjetas de selección en modo normal

- La selección conectada muestra aliados y rivales en columnas paralelas con tarjetas de fondo de aspecto, retratos, hechizos, nombres, roles y marcas de turno.
- La altura de las filas se adapta al espacio visible para mostrar los dos equipos juntos cuando el tamaño de pantalla lo permite. Las tarjetas conservan los intercambios y los tiempos de pick.
- Chat y dodge comparten una fila. Los vetos se consultan desde un diálogo para liberar espacio en la selección.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. El APK Dev se instaló mediante ADB conservando datos. Queda pendiente comprobar el aspecto durante una selección real en el móvil. No se inició el emulador.

## 2026-12-18 · Paridad entre cliente y demo

- League comparte las tarjetas de selección, los controles de veto y los intercambios entre los modos conectado y demo. La demo distingue la preselección del campeón fijado.
- VALORANT ya utiliza el mismo renderizador para ambos modos. Se documentó la regla de aplicar cambios de interfaz y acciones a ambas versiones en ambos juegos.
- Pasaron las pruebas unitarias Android, 52 pruebas Node y la compilación Android Dev. Se instaló el APK Dev mediante ADB conservando los datos.
- Queda pendiente la comprobación visual en una selección real. No se inició el emulador ni se publicó una release.

## 2026-12-18 · Champ Select Chat

- El botón y el título del chat de selección de League muestran «Champ Select Chat» en ambos idiomas y modos.
- Pasaron las pruebas unitarias Android y la compilación Dev. El APK Dev se instaló por ADB. Queda pendiente la comprobación visual en una selección real. No se inició el emulador.

## 2026-12-18 · Lanzador de Android Dev

- Se creó el acceso directo «RemoteQueue Android Dev» para compilar el código local, iniciar Medium_Phone, instalar el APK y abrir la app. Al repetirlo reutiliza el emulador.
- Se verificaron la compilación, la instalación y la apertura con Windows PowerShell, incluida la reutilización del dispositivo. La app quedó en primer plano.
- El emulador permanece abierto a petición del usuario para su uso. Se documentó cómo cerrarlo al terminar y cómo recrear el acceso directo. No se publicó una release.

## 2026-12-18 · Propuesta visual del menú de modos

- Se mostró una maqueta del selector de League con iconos horizontales, lista de colas y botón de confirmación inspirado en el cliente oficial.
- No se modificó la aplicación. Pendiente de la decisión del usuario sobre la propuesta.

## 2026-12-18 · Tema del selector de modos

- Se aplicó la propuesta al selector de League con iconos horizontales, lista de colas, iluminación y acceso a entrenamiento.
- Los botones compartidos de Android utilizan bordes angulares dorados y acentos cian. Se extendió el estilo a controles de League y VALORANT.
- La demo de League oculta el botón de vetos. El modo conectado conserva el acceso.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK Dev en el emulador abierto y el móvil conectado. Se revisó visualmente el selector en el emulador. Queda pendiente revisar las demás pantallas en dispositivos reales.

## 2026-12-18 · Aviso de espera por dodge

- El puente consulta los segundos restantes de los errores de búsqueda y de los datos de prioridad cuando identifican un dodge.
- Android muestra un diálogo breve con cuenta atrás, permite consultarla de nuevo y desactiva la búsqueda durante el dodge. Las penalizaciones sin causa identificada usan un aviso genérico.
- La demo de League simula la espera después de dodgear. Se verificó el diálogo y su contador en el emulador.
- Pasaron 53 pruebas Node, las pruebas Android y git diff --check. Se actualizaron Windows Dev y los APK Dev del móvil y el emulador. Queda pendiente comprobar una penalización real del cliente.

## 2026-12-18 · Selector de League según la maqueta

- Se incorporaron un paisaje de montañas y emblemas dorados con iluminación cian al selector de modos.
- La pantalla comparte el diseño en la demo y el cliente conectado. Incluye líneas decorativas, descripción en cursiva y retorno de texto con adornos.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador abierto y se revisó el selector.
- El móvil se desconectó durante la instalación. Queda pendiente actualizarlo cuando vuelva a estar conectado.

## 2026-12-18 · Filtros de agentes de VALORANT

- El selector coloca primero los agentes desbloqueados y ordena alfabéticamente cada grupo. Los bloqueados se muestran con candado.
- Añadidos filtros para todos, duelistas, iniciadores, controladores y centinelas, en español e inglés. El puente comunica el rol y la demo usa una copia local de los roles.
- Pasaron 54 pruebas Node, las pruebas Android y git diff --check. Se actualizaron Windows Dev y el APK del emulador.
- Se verificaron los filtros y el orden en la demo del emulador. Queda pendiente comprobar la propiedad de agentes con una cuenta real.

## 2026-12-18 · Emblemas seleccionados de League

- Los emblemas del selector se rellenan de azul al seleccionarlos y conservan sus bordes dorados. Los no seleccionados recuperan su fondo oscuro.
- El diseño se comparte entre la demo y el cliente conectado.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador y se verificó visualmente Classic Rift seleccionado.
- Queda pendiente actualizar el móvil cuando vuelva a estar conectado.

## 2026-12-18 · Paisaje compartido y relleno de Classic Rift

- El paisaje del selector se utiliza en las pantallas de League y VALORANT, tanto conectadas como de demo, y en los selectores y el editor de runas. Una capa oscura mejora la lectura.
- Se amplió la máscara de relleno azul de Classic Rift siguiendo el contorno de la L y conservando los bordes dorados.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. El APK Dev quedó actualizado en build/dev.
- Queda pendiente la comprobación visual en un dispositivo. No se inició ningún emulador.

## 2026-12-18 · Instalación en el emulador existente

- Se instaló el APK Dev actualizado en emulator-5554 conservando los datos y se solicitó abrir la app.
- El SHA-256 del APK instalado coincide con el de build/dev. El emulador ya estaba abierto y se dejó disponible para el usuario.
- Queda pendiente la revisión visual por el usuario.

## 2026-12-18 · Rol polivalente

- La posición FILL se muestra como «Polivalente» en español y «Fill» en inglés en la interfaz compartida de League.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK Dev en el emulador conectado conservando sus datos.
- Queda pendiente la comprobación visual en una sala.

## 2026-12-18 · Propuesta visual de sala compacta

- Se mostró una maqueta con una tarjeta de modo, acciones secundarias pequeñas y un botón principal de búsqueda.
- No se modificó la aplicación. Pendiente de la decisión del usuario sobre el diseño.
- Se mostró una segunda maqueta con iconos de invocador, posiciones en dos etiquetas editables, sin huecos de invitación ni flecha en la tarjeta de modo.
- Los cambios siguen siendo una propuesta visual. Pendiente de aprobación para implementarlos.

## 2026-12-18 · Roles y privacidad de la sala

- La sala muestra las dos preferencias de cada invocador con sus iconos. Las etiquetas propias abren el selector de posiciones con marcas de prioridad.
- La tarjeta de modo se puede pulsar sin flecha. Invitar y cambiar modo son acciones compactas inferiores, con búsqueda fija y salida en la cabecera.
- El interruptor refleja la privacidad comunicada por League y solicita abrir o cerrar la sala al líder. La demo simula ambos estados.
- Pasaron 59 pruebas Node, las pruebas Android y git diff --check. Se actualizó Windows Dev y se instaló Android Dev en el emulador existente. Se revisó la sala y el cambio de privacidad en la demo.
- Se leyó la privacidad y las preferencias de la sala real. Queda pendiente comprobar la escritura de privacidad con una sala real; no se alteró la sala del usuario durante las pruebas.

## 2026-12-18 · Icono de idioma compartido

- El selector Android muestra la bandera del idioma activo junto a una flecha dorada en League, VALORANT y sus demos.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador conectado y se revisó el icono en la pantalla de inicio.
- Queda pendiente la comprobación visual en el móvil físico.

## 2026-12-18 · Sala de League según la maqueta

- La cabecera de la sala coloca la bandera a la izquierda, la marca decorada en el centro y la salida a la derecha.
- Se añadieron la tarjeta angular del modo, las etiquetas cian de posiciones, el título del equipo y las tarjetas de invocadores. Se conservan ambas preferencias, el selector y la privacidad junto al equipo.
- Las vistas conectada y demo comparten el diseño. Se mantuvieron los controles inferiores y la búsqueda fija.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador conectado y se revisó la sala de demo.
- Queda pendiente comprobar la composición con una sala real y en el móvil físico.

## 2026-12-18 · Actualización del emulador tras cada cambio

- Se registró en AGENTS.md la actualización del APK Dev en el emulador conectado después de cada cambio Android.
- Se verificó que el SHA-256 del APK instalado coincide con la última compilación. No fue necesaria otra instalación.
- Si el emulador está cerrado, se pedirá permiso antes de iniciarlo.

## 2026-12-18 · Sala compacta y bandera de Google

- Se eliminó Editar y la cabecera Sala/Demo. Las etiquetas de posiciones siguen abriendo sus selectores.
- El idioma queda arriba a la derecha. La bandera española usa la imagen de Google Noto Emoji con su atribución.
- Las acciones inferiores son Salir de la sala e Invitar a la sala. El modo sigue cambiándose desde su tarjeta.
- Pasaron las pruebas unitarias Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador y se verificó su SHA-256.
- Se revisó visualmente la sala de demo y caben los cinco miembros en el emulador usado. Queda pendiente comprobar pantallas más pequeñas y la sala real.

## 2026-12-18 · Idioma predeterminado y persistencia

- Android y Windows empiezan en inglés cuando no existe una preferencia guardada. Se conserva español o inglés si el usuario ya lo eligió.
- Ambos selectores muestran inglés primero. Android guarda la elección en SharedPreferences y Windows en HKCU\\Software\\DraftLink, fuera de los archivos reemplazados por las actualizaciones.
- Pasaron las pruebas unitarias Android, la compilación Android Dev y Windows Dev y git diff --check. Se instaló el APK Dev en el emulador conectado conservando los datos y se verificó su SHA-256. La preferencia española existente se conservó tras instalarlo.
- Se comprobó que Windows conserva la preferencia española del registro. Queda pendiente una prueba de actualización de una versión publicada, ya que no hay releases disponibles.

## 2026-12-18 · Gestión de miembros de la sala de League

- Se quitó el adorno central entre Salir e Invitar y el punto azul de las tarjetas. Los miembros gestionables muestran un menú de tres puntos con Expulsar y Dar liderazgo, con confirmación en ambos idiomas.
- El menú usa las acciones existentes del puente de League, que comprueba la sala y el liderazgo antes de enviar las solicitudes. Se comprobó la ruta de las API v3 y v2 en la documentación de LCU.
- La demo elimina miembros y transfiere el liderazgo localmente, actualizando las opciones disponibles.
- Pasaron 38 pruebas Node, las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador conectado y se verificó su SHA-256.
- Queda pendiente verificar ambas acciones con una sala real y una cuenta líder. No se expulsó ni se transfirió el liderazgo a ningún jugador real durante las pruebas.

## 2026-12-18 · Cabecera y propuesta de botones

- La marca RemoteQueue y el selector de idioma se sitúan en la cabecera superior fija. Autoaceptar aparece debajo cuando está disponible en League, tanto conectado como en demo.
- Se mostró una propuesta visual de botones redondeados con acentos turquesa y bordes dorados. El diseño de los botones de la pantalla de conexión sigue pendiente de aprobación y aplicación.
- Pasaron las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador conectado y se verificó su SHA-256. Queda pendiente la revisión visual de la cabecera.

## 2026-12-18 · Diseño de conexión y cabecera compartida

- La conexión usa botones redondeados, acentos turquesa, iconos y un campo PIN acorde con la propuesta. Probar sin PC incluye la etiqueta Demo en ambos idiomas.
- League y VALORANT comparten una cabecera ampliada con acceso al perfil GitHub turidev7 y selector de idioma.
- En la sala de League Autoaceptar aparece encima del modo y Posiciones tiene más separación. El cambio se comparte con la demo.
- Pasaron las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador y se verificó su SHA-256. Se comprobó en la demo la posición de Autoaceptar, modo y Posiciones, y se verificó el ancho de la marca.
- Queda pendiente comprobar la apertura del perfil desde un dispositivo con navegador y revisar pantallas pequeñas.

## 2026-12-18 · Menú de inicio según la referencia

- El inicio muestra un paisaje de castillo y montañas a pantalla completa. El fondo generado se usa solo en la conexión; la interfaz conserva controles reales.
- Se centraron los iconos y textos de los botones con separadores, bordes dorados y el divisor del PIN. Se mantienen GitHub, idioma y la etiqueta Demo.
- Se mostró una propuesta visual independiente para Autoaceptar con interruptor. Sigue pendiente de aprobación y aplicación.
- Pasaron las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador conectado y se verificó su SHA-256. Se revisó visualmente el inicio antes del ajuste final de tamaño del texto y el icono de mando.
- Queda pendiente comprobar el diseño en pantallas pequeñas. El prompt del fondo está en docs/home-background.md.

## 2026-12-18 · Selección compacta y botones de confirmación

- La cabecera de selección dice Selección de campeón o Champ Select. La vista compacta la cabecera, el temporizador, las herramientas y el panel inferior. Oculta Autoaceptar y el acceso redundante a desconexión durante la selección.
- Las filas de los equipos se adaptan al espacio disponible. Los controles inferiores permanecen accesibles y la demo comparte la vista de League.
- Los botones de diálogo usan esquinas redondeadas, borde dorado y espacio entre botones.
- Pasaron las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK en el emulador y se verificó su SHA-256. Se revisaron visualmente el diálogo y la selección de demo con cinco puestos.
- Queda pendiente comprobar pantallas muy pequeñas y una selección real con varias solicitudes simultáneas.

## 2026-12-18 · Consulta sobre distribución y monetización

- Se revisaron las políticas públicas de Riot para League, VALORANT y Legal Jibber Jabber. Recomendada una primera distribución gratuita como proyecto de portfolio.
- Antes de monetizar, registrar el producto, consultar las condiciones de aprobación y revisar las funciones de automatización con Riot. No se modificó ni publicó código.

## 2026-12-18 · Revisión de riesgo de autoaceptación

- Se revisó el código de autoaceptación de League y las políticas oficiales de Riot. El puente envía una aceptación automática al cliente local mediante LCU.
- Riot prohíbe automatizaciones de terceros no autorizadas y no ofrece soporte oficial para LCU. No se puede garantizar ausencia de sanciones.
- Recomendación pendiente de decisión del usuario: desactivar la autoaceptación pública y conservar avisos con aceptación manual hasta obtener confirmación de Riot. No se modificó código.

## 2026-12-18 · Notificaciones de confirmación traducidas

- Las notificaciones de Android y sus acciones usan el idioma seleccionado. Al cambiarlo se actualiza también la confirmación visible y el nombre de los canales.
- La confirmación de League ofrece Aceptar y Rechazar desde la notificación, incluso con la app en primer plano. El receptor mantiene la operación activa mientras responde al puente y evita repetir una respuesta enviada.
- Se ajustó la validación del puente para respuestas Pending y se limitaron los tiempos de conexión de las acciones de notificación.
- Pasaron las pruebas Android y las 38 pruebas de League, la compilación Dev y git diff --check. Se instaló el APK sobre el emulador conectado conservando datos y se verificó SHA-256.
- Pendiente comprobar las acciones con una confirmación real de League y permisos de notificación habilitados.

## 2026-12-18 · Cierre de notificaciones por fase

- Al aceptar la confirmación de League se retira el aviso de partida encontrada y no se publica un aviso adicional de aceptación. Se eliminan también avisos antiguos de aceptación.
- El aviso de selección se retira al detectar el cambio a otra fase, incluido el inicio de la partida. Se limpian avisos anteriores al iniciar el servicio.
- Pasaron las pruebas Android, la compilación Dev y git diff --check. Se instaló el APK conservando datos y se verificó SHA-256 en el emulador conectado.
- Pendiente validar la secuencia completa con una partida real de League. El cierre al cambiar de fase depende de la siguiente consulta al puente.

## 2026-12-18 · Nuevo diseño del conector de Windows

- Se creó una ventana con barra lateral, paneles de conexión, ajustes y actualizaciones, iconos, colores y título adaptado al tema oscuro de Windows.
- El panel muestra el QR real del puente y el PIN, permite copiar el PIN y generar códigos nuevos. La regeneración confirma antes de desconectar un móvil vinculado.
- Se conservaron las opciones de la bandeja, las actualizaciones y la preferencia de idioma. La ayuda de Android identifica el nuevo icono de la bandeja.
- Se actualizaron las capturas y los README en ambos idiomas con códigos de ejemplo.
- Windows Dev y Android Dev compilaron. Pasaron las pruebas Android y git diff --check. El APK se instaló en el emulador con datos conservados y SHA-256 verificado.
- Se revisaron las vistas renderizadas en inglés y español. Windows Dev quedó en la bandeja y el puente escucha en el puerto de desarrollo.
- Pendiente comprobar la lectura del QR, la copia del PIN y la vinculación con un móvil físico.

## 2026-12-18 · Favoritos de campeones por posición

- El puente lee positionsFavorited de la cuadrícula del cliente de League y actualiza los favoritos al abrir el selector.
- Android muestra estrellas doradas, ordena los favoritos primero y los incluye en el filtro de su posición aunque no aparezcan en las posiciones habituales.
- La demo incluye a Karthus como favorito de inferior y jungla. Los favoritos siguen sujetos a las reglas de selección y disponibilidad existentes.
- Se comprobó con el cliente abierto que Karthus figura como favorito de inferior. En el emulador se verificó visualmente la estrella y el filtro Inferior de la demo.
- Pasaron las 39 pruebas Node, las pruebas Android y git diff --check. Se instaló el APK Dev conservando datos y se verificó SHA-256. Windows Dev y su puente se actualizaron.
- Queda pendiente comprobar el selector durante una selección real de League.

## 2026-12-18 · Avisos de League en segundo plano

- Se añadió una opción voluntaria en la sala de League para mantener el seguimiento mediante un servicio en primer plano con notificación permanente y acción para detenerlo. La demo simula el ajuste localmente.
- El diálogo explica el consumo de batería y permite abrir los ajustes de optimización de Android. Se evitó solicitar directamente una exención de batería, cuyo uso está restringido por las políticas de Google Play.
- Se añadieron traducciones en inglés y español. El seguimiento se pausa fuera de la app cuando el servicio no está activo.
- Pasaron las pruebas Android y la compilación Dev. Se verificó la instalación sobre el emulador conservando datos mediante SHA-256. Se revisó el diálogo y su estado en la demo.
- Queda pendiente comprobar los avisos con pantalla apagada y restricciones de batería en un móvil físico conectado al puente.

## 2026-12-18 · Revisión de reconexión Wi-Fi

- Se revisó el flujo de Android. League vuelve a consultar el puente tras fallos transitorios y recupera la conexión si vuelve la misma dirección. Tras cinco fallos de transporte intenta localizar el PC guardado mientras la pantalla está activa.
- La búsqueda usa UDP y valida la huella del PC. En segundo plano y en VALORANT se reintenta la dirección existente, sin búsqueda automática de una nueva dirección en esos flujos.
- Revisión de código realizada sin cambios funcionales. Pendiente una prueba con una interrupción real de Wi-Fi para medir los tiempos de recuperación.

## 2026-12-18 · Ajustes de Windows reorganizados

- Se eliminó la pestaña de actualizaciones y se trasladaron la búsqueda manual, el estado y la opción automática a Ajustes. En Dev las actualizaciones siguen gestionadas por el script local.
- Se añadieron controles de inicio con Windows y minimizar a la bandeja. La preferencia de minimizar se guarda por usuario y el inicio de Dev usa su propia entrada.
- El idioma permanece en el desplegable inferior, con un indicador de selección personalizado. Los ajustes usan interruptores visuales en inglés y español.
- Windows Dev y Android Dev compilaron. Se instaló el APK conservando datos y se verificó SHA-256 en el emulador conectado. Pasó git diff --check.
- Queda pendiente comprobar visualmente la ventana y el arranque en un próximo inicio de sesión de Windows.

## 2026-12-18 · Crédito de desarrollador y revisión de políticas

- Windows incorpora la pestaña Desarrollador, con crédito a turidev7 y un botón que abre su perfil de GitHub. Disponible en inglés y español.
- Windows Dev compiló. Android Dev se instaló conservando datos y se verificó SHA-256. Pasó git diff --check. Pendiente comprobar la apertura del navegador en la ventana.
- Se consultaron las políticas de Riot Developer Relations. Se recomienda registrar el producto y explicar sus endpoints LCU, la autoaceptación y la interfaz antes de distribuirlo. Queda pendiente obtener respuesta de Riot. No se abrió ningún ticket ni se publicó una release.

## 2026-12-18 · Propuestas visuales de sala VALORANT

- Se mostraron tres propuestas de diseño, Táctico, Tarjetas y Minimalista, con acentos coral y distribución móvil.
- No se modificó la aplicación. Pendiente elegir una propuesta para aplicarla.

## 2026-12-18 · Propuesta de cola y selección VALORANT

- Se mostró una propuesta visual de sala, cola y selección de agentes con una cabecera de mapa y temporizador.
- El puente actual no expone el mapa en valState. Para implementarlo habría que validar el identificador de mapa recibido en selección y resolver su nombre e imagen, con alternativa si no está disponible. La demo puede usar Ascent.
- No se modificó código. Pendiente aprobación del diseño y comprobación con el cliente real.

## 2026-12-18 · Favoritos personalizados por rol

- Se confirmó que el selector usa los favoritos de cada posición devueltos por el cliente para todos los campeones. Karthus solo es un ejemplo de la demo.
- Se añadió compatibilidad con las etiquetas support y utility para apoyo y una prueba con varios campeones y roles.
- Pasaron las 40 pruebas de League y las pruebas Android. Windows Dev y Android Dev se actualizaron; se verificó SHA-256 en el emulador.
- Pendiente comprobar cambios de favoritos durante una selección real con distintas cuentas.

## 2026-12-18 · Rediseño de VALORANT y aviso de partida

- La sala, cola y selección usan fondo oscuro con acentos rojos, tarjetas de perfil y la marca de RemoteQueue. Se conservan el enlace GitHub y el selector de idioma compartido.
- El puente resuelve nombres visibles, tarjetas de jugador y mapa cuando el cliente los proporciona. La selección muestra mapa, cuenta atrás, equipo compacto, filtros y cuadrícula de agentes con confirmación fija.
- La búsqueda activa un servicio de seguimiento con notificación de partida encontrada, sin duplicados. Android solicita permiso de notificaciones. La demo simula las mismas pantallas y avisa localmente.
- Pasaron 64 pruebas Node y las pruebas Android. Windows Dev y Android Dev compilaron. Se verificó SHA-256 tras instalar el APK y se revisaron las pantallas y la selección en el emulador autorizado, cerrado al terminar.
- Pendiente validar nombres, banners, mapa y notificaciones con una partida real de VALORANT. La disponibilidad depende de los datos del cliente y los permisos de Android.

## 2026-12-18 · Paridad de selección conectada y demo

- La selección de League conserva las tarjetas, temporizadores y controles compartidos aunque el catálogo del cliente tarde en cargar. Se reintenta la carga y el selector usa los datos reales al estar disponibles.
- Vetos e intercambios están accesibles en ambos modos. La demo simula las mismas estructuras y conserva sus acciones locales. Se documentó la regla de paridad para League y VALORANT en CONTRIBUTING.md.
- Pasaron las pruebas Android y la compilación Dev. Se instaló con conservación de datos y se verificó SHA-256 en el emulador autorizado, que se cerró al terminar. Se revisó visualmente la selección de la demo.
- Pendiente validar la selección conectada durante una partida real de League. VALORANT conserva su interfaz compartida entre demo y cliente conectado.

## 2026-12-18 · Saltar la penalización de demo

- La ventana de Dodge reciente incluye «Saltar espera» en la demo de League. El botón elimina la penalización simulada y permite buscar partida inmediatamente. El botón OK usa el estilo redondeado y conserva el temporizador.
- Se añadió traducción al inglés y una prueba de salto. Pasaron las pruebas Android y la compilación Dev. Se verificaron instalación y SHA-256 en el emulador autorizado, se revisó la ventana y se probó el salto. El emulador se cerró.
- La penalización del cliente conectado sigue dependiendo de Riot y no ofrece salto.

## 2026-12-18 · Acceso directo del emulador

- Se actualizó el acceso directo «RemoteQueue Android Dev» del escritorio. Ejecuta el script que compila el APK Dev actual, abre Medium_Phone, instala conservando datos y abre la aplicación.
- El script espera también al servicio de paquetes antes de instalar. Se verificaron la sintaxis, el destino y el icono del acceso directo. No se inició el emulador durante esta tarea.
- Pendiente comprobar el arranque completo al abrir el acceso directo.

## 2026-12-18 · Pantallas adaptadas al móvil

- Se compactaron las tarjetas de sala y el menú de modos de League en ambas modalidades. La selección de agentes de VALORANT calcula las filas disponibles y pagina cuando hace falta. Los filtros de rol caben en una fila.
- Los selectores de campeones y listas usan páginas con flechas y conservan búsqueda y favoritos. Los editores y las colecciones extensas mantienen su desplazamiento interno.
- Pasaron las pruebas Android y la compilación Dev. Se verificó el SHA-256 instalado. Se revisaron las salas y selecciones de demo en el emulador, incluido el cambio de página del selector. El emulador se cerró.
- Queda pendiente comprobar dispositivos de pantalla muy pequeña y partidas conectadas reales.

## 2026-12-18 · Regla permanente de paridad

- AGENTS.md exige aplicar y verificar cada cambio en la demo y la versión conectada de cada juego afectado. Incluye interfaz, acciones, traducciones y correcciones.
- Se incorporó AGENTS.md al repositorio para conservar la instrucción en futuros chats y copias. CONTRIBUTING.md recoge la misma regla. Las acciones exclusivas de la demo siguen siendo locales.
- Se verificaron los cambios de documentación. No hubo cambios en la app ni fue necesario iniciar el emulador.

## 2026-12-18 · Propuestas para el nombre de GitHub

- Se mostraron tres propuestas visuales para «turiDev7» bajo el icono de GitHub. Pendiente elegir una si se desea aplicarla.
- No se modificó la aplicación.

### Cabecera compartida y controles de selección

- La cabecera de League y VALORANT, conectados y en demo, muestra RemoteQueue en dorado, la bandera a la izquierda y el enlace a GitHub con la etiqueta turiDev7 a la derecha. El enlace abre el perfil del autor.
- Se quitó el botón superior Vetos de Champ Select. La fase de vetos y el selector para banear siguen disponibles.
- Los avisos de partidas se reservan para segundo plano. La confirmación de League se integra en la pantalla y mantiene las acciones de aceptar y rechazar.
- Se corrigió el margen de la barra de estado en VALORANT. Pasaron las pruebas unitarias y compiló Android Dev. Se instaló conservando datos y se verificó el SHA256 en el emulador. Se revisaron las cabeceras en ambas demos y Champ Select en League; el botón de GitHub abrió el navegador. El emulador iniciado se cerró.
- Pendiente comprobar las notificaciones de fondo con clientes y dispositivo reales.

### Auditoría de políticas de Riot

- Se revisaron estáticamente el puente de League y VALORANT, la autoaceptación y los controles conectados, y se consultaron las políticas oficiales de Riot.
- League utiliza la API local del cliente mediante lockfile. Riot la documenta como no soportada oficialmente para terceros. La autoaceptación realiza acciones sin confirmación y requiere revisión expresa antes de distribuir.
- VALORANT obtiene una sesión del cliente local y utiliza servicios de sesión/partida no incluidos en la API pública documentada, además de un catálogo externo. Su autorización para este uso no está confirmada.
- No se encontró lectura/escritura de memoria ni inyección en la búsqueda estática realizada. Esto no acredita autorización ni garantiza ausencia de sanciones.
- No se modificó código ni se inició el emulador. Pendiente registrar el producto y consultar a Riot sobre cada integración y automatización antes de publicar.

## 2026-12-18 · Corrección del lanzador Android Dev

- El registro del acceso directo mostró una compilación correcta seguida de `adb.exe: device offline`. La espera de arranque podía abortar ante errores transitorios de ADB en Windows PowerShell.
- Se ajustó la espera para reintentar hasta que Android y el servicio de paquetes estén disponibles.
- Se verificaron la sintaxis de PowerShell y `git diff --check`. No se inició el emulador sin permiso. Queda pendiente comprobar el arranque completo desde el acceso directo.

### Comprobación del cambio de nombre

- El acceso directo apunta al script existente. El identificador Dev `dev.draftlink.dev` y la actividad `dev.draftlink.MainActivity` coinciden con la configuración Android. El nombre visible es RemoteQueue.
- El registro disponible sigue mostrando `device offline`. No se inició el emulador ni se modificó código durante esta comprobación.

## 2026-12-18 · Desplazamiento y diálogos de selección

- Los selectores de campeones de League muestran la cuadrícula completa con desplazamiento vertical para veto, elección y preselección. Se mantienen búsqueda y favoritos.
- Las salas de ARAM y ARAM Mayhem ocultan las posiciones. La selección también omite posiciones sin asignar.
- Los botones de diálogo comparten el borde redondeado con margen interior para evitar recortes, en League y VALORANT.
- Pasaron las pruebas Android y la compilación Dev. Se instaló conservando datos y se verificó SHA-256 en el emulador autorizado, que se cerró. Se comprobó la entrada a la demo de League. Queda pendiente la revisión visual completa de los selectores y las salas ARAM con clientes reales.

## 2026-12-18 · Reconexión al PC guardado

- La desconexión de Android conserva la vinculación y suspende la sesión del puente sin reactivar los códigos de emparejamiento. La reconexión manual vuelve a usar la credencial guardada.
- Se muestran los mensajes de búsqueda y error. La búsqueda prueba la dirección de origen de la respuesta UDP y la anunciada, verificando el certificado fijado y el token.
- El puente escucha en las interfaces IPv4 con su filtro de red privada y autenticación existentes. Windows refleja la suspensión de la conexión.
- Pasaron las 64 pruebas Node y las pruebas Android. Compilaron Windows y Android Dev. Se instaló el APK conservando datos y se verificó SHA-256 en el emulador autorizado, cerrado al terminar.
- La conexión es compartida por League y VALORANT; las demos siguen funcionando localmente. Pendiente verificar la reconexión completa con el PC y móvil reales. Si se borró la vinculación en una versión anterior, hace falta vincular una vez con QR o PIN.

## 2026-12-18 · Controles de Windows

- Se añadió Desconectar al panel de conexión y se corrigió el icono circular de generación de códigos.
- Minimizar a la bandeja al cerrar queda activado por defecto y respeta la preferencia guardada. Si se desactiva, cerrar termina la aplicación.
- El interruptor de actualización automática funciona también en Dev. El vigilante local respeta la preferencia al iniciarse con la versión actualizada del script.
- El crédito muestra turigar y conserva el enlace de GitHub existente.
- Compilaron Windows y Android Dev. Se verificaron la sintaxis de PowerShell y el SHA-256 del APK instalado conservando datos. Se cerró el emulador autorizado. Queda pendiente comprobar visualmente los controles de Windows.

### Cierre de la ventana de Windows

- La opción de bandeja se aplica únicamente al cerrar con la X o desde la barra de tareas. Perder el foco y minimizar con el botón normal conservan el comportamiento de Windows.
- Windows compiló correctamente. Se inició el emulador autorizado para verificar la instalación Dev.
- La compilación Dev se ejecutó. No se confirmó la instalación antes de cerrar el emulador autorizado; queda pendiente verificarla.

### Menú de la bandeja

- La opción compartida con Ajustes se identifica como «Actualizaciones automáticas» en el menú de clic derecho de Windows, con su marca y preferencia persistente.
- Se conserva el comportamiento de actualización de producción y Dev.
- Windows compiló correctamente. Se cerró el emulador autorizado. La verificación de instalación Dev quedó pendiente si el arranque no terminó a tiempo.

### Aviso circular de partida

- Se añadió un aviso de aceptación con anillo azul y cuenta atrás para League conectado y demo. El puente consulta el temporizador de la confirmación cuando está disponible.
- Se conservan las acciones manuales de aceptar y rechazar. Pendiente verificar visualmente el aviso con una partida real y confirmar el temporizador del cliente.

### ARAM y ARAM Mayhem

- Se añadió la reserva de campeones y la solicitud de intercambio de campeón a la selección cuando el cliente habilita la reserva. La demo simula cambios de reserva e intercambio.
- Se comprobó el diff. Queda pendiente compilar, instalar y verificar la integración con una lobby real y la demo en el emulador autorizado.

### Selección de ARAM y ARAM Mayhem

- Se muestran las opciones iniciales que comunica el cliente y se oculta el equipo rival. La reserva y los intercambios usan los datos del cliente.
- Se aplica una espera de tres segundos tras cambiar desde la reserva, también en demo. Se corrigió la ruta de intercambios de campeones.
- Pasaron las pruebas de League, las pruebas Android y la compilación Dev. Queda pendiente instalar y revisar visualmente en el emulador cuando se autorice su inicio, y validar con una partida real.
- No se añadió variación al autoaccept para ocultar la automatización.

### Espera de autoaceptación

- League conectado y su demo esperan entre 1 y 2 segundos antes de aceptar automáticamente. La aceptación manual sigue siendo inmediata.
- El puente comprueba de nuevo que la confirmación siga pendiente y cancela la espera si se desactiva la opción.
- Pasaron las 44 pruebas del puente y las pruebas Android. Se compiló e instaló el APK Dev en Medium_Phone conservando los datos, se verificó su SHA-256 y se cerró el emulador autorizado.
- Queda pendiente comprobar el comportamiento con una partida real de League. VALORANT no utiliza este flujo de autoaceptación.

## 2026-12-18 · Swiftplay, League Classic y avisos

- Swiftplay permite configurar los dos campeones, posiciones y hechizos en la sala. El puente usa las selecciones y recomendaciones del cliente. La demo simula la entrada directa a partida.
- League Classic utiliza su catálogo y hechizos propios y tres preferencias de posición. Las runas y maestrías clásicas se configuran en el cliente Classic.
- La disponibilidad de Swiftplay y Classic sigue los datos de colas del cliente. Se añadió el catálogo clásico de muestra para la demo.
- Los permisos de notificaciones se solicitan al activar avisos de fondo. League y VALORANT ofrecen acceso a los ajustes del canal del aviso permanente. Android exige una notificación para el servicio en primer plano y el usuario puede desactivar ese canal en los ajustes del sistema.
- Pasaron 48 pruebas Node y las pruebas Android. Compiló el APK Dev. Pendiente instalarlo y verificarlo en el emulador tras recibir permiso para iniciarlo, además de probar las acciones con clientes reales.
- Fuentes consultadas: soporte de Riot sobre Swiftplay, novedades oficiales de League Classic y documentación de servicios en primer plano de Android.

## Desconexión y renovación de códigos

- El botón y la opción de bandeja de Windows desconectan el móvil y generan un QR y PIN nuevos. Se renueva también la credencial de acceso, conservando la identidad TLS del PC para detectar la revocación.
- Android elimina la vinculación anterior al recibir la revocación y vuelve a la pantalla de conexión. League y VALORANT comparten esta lógica. Los avisos en segundo plano se detienen al detectar la revocación.
- Si el PC pierde su red, se invalida la credencial guardada al solicitar la renovación. Los códigos estarán disponibles al recuperar la red.
- Compilaron Windows Dev y Android Dev. Pasaron 71 pruebas Node y las pruebas Android. Se instaló el APK conservando datos, se verificó SHA-256 y se cerró el emulador autorizado.
- Pendiente comprobar la renovación completa con el móvil vinculado al PC real.

### Acceso directo RemoteQueue Dev

- Se verificó que el acceso directo RemoteQueue Dev ejecuta el vigilante compartido de Windows y Android. RemoteQueue Android Dev ejecuta el lanzador específico de Android. No se modificó código.

### Acceso directo de Windows

- Se creó «RemoteQueue Windows Dev» en el escritorio. Apunta al ejecutable Dev de Windows con `--dev --show` y se verificó su destino. No se modificó código.

## Avisos de League por fase y página de runas equipada

- Se eliminó el servicio en primer plano de los avisos de League y su notificación permanente. La monitorización utiliza un servicio vinculado mientras el proceso permanece activo. Android puede suspenderla o terminarla en segundo plano.
- El aviso de partida aparece durante la confirmación y se retira al salir de ella. El aviso de selección aparece en Champ Select y se retira al abandonar esa fase.
- La barra de selección muestra el nombre de la página equipada devuelta por el cliente, con búsqueda alternativa entre páginas activas. La demo usa su página seleccionada y simula los avisos por fase.
- Verificación: 73 pruebas Node y pruebas unitarias Android correctas. Compilaron Windows Dev y Android Dev. Pendiente instalar y verificar el APK en un emulador autorizado, además de comprobar los avisos con una partida real.
- Referencia sobre límites de ejecución: https://developer.android.com/about/versions/oreo/background y https://developer.android.com/develop/background-work/services/bound-services
- Verificación posterior autorizada: Medium_Phone inició, el APK Dev se instaló conservando datos y su SHA-256 coincidió. En la demo se comprobó el aviso de partida, su sustitución por el de selección, la página «Valor · Superior» y la retirada del aviso al salir. El emulador se cerró. Queda pendiente la prueba con una partida real.

## 2026-12-18 · Guías bilingües y capturas 0.8.4

- Se revisaron README.md y README.es.md con las funciones actuales de League, VALORANT, conexión, avisos y Windows. Se actualizaron las instrucciones de modos, desarrollo y pruebas, y se añadieron referencias a las políticas de Riot.
- Se capturaron 36 pantallas de Windows y de las demos Android en español e inglés. Se comprobaron los enlaces locales de ambas guías.
- Verificación: APK Dev 0.8.4 instalado conservando datos y SHA-256 comprobado. Medium_Phone se cerró al terminar. Pasaron 73 pruebas Node y git diff --check.
- No se modificó código de la app ni del puente. Queda pendiente validar los flujos conectados con clientes y cuentas reales y confirmar la aprobación de Riot.

## 2026-12-18 · Tamaño de capturas de Windows

- Se apilaron las capturas de Windows en ambos README y se configuraron a 850 píxeles de ancho.
- Se comprobó el diff con git diff --check. Los archivos de imagen se mantienen sin cambios. No quedan tareas pendientes.

## 2026-12-18 · Web de presentación

- Se creó website/ con una página adaptable en español, funciones de League y VALORANT, galería ampliable, capturas de Windows e instrucciones de conexión y enlace a GitHub.
- Se verificaron la sintaxis JavaScript, las referencias de imágenes, las respuestas HTTP y git diff --check. La vista previa se abrió mediante Codex, sin verificación visual disponible.
- El intento de publicación en Sites falló al preparar el repositorio de alojamiento. La web está preparada para alojamiento estático desde website/.
- No se modificó la app ni el puente para esta web. Se conservaron los cambios ajenos existentes. Queda pendiente publicar el sitio en un alojamiento y revisar visualmente la versión publicada.
- Se integró origin/main y se verificó el push del sitio: HEAD y origin/main coinciden en 013510f. El servidor temporal de vista previa se cerró.

## 2026-12-18 · Turnos de selección en la demo de League

- La demo de selección muestra una elección cada vez. Por defecto, tu turno es el último y los demás campeones aparecen conforme se fijan.
- Se conservaron los flujos propios de ARAM y ARAM Mayhem y la selección recibida del cliente conectado.
- Se capturó el último turno en español e inglés y se actualizaron ambas guías.
- Pasaron las pruebas unitarias Android, incluidas las de secuencia y ARAM. Se compiló e instaló el APK Dev conservando datos y se comprobó su SHA-256. Se cerró Medium_Phone, iniciado sin sonido.
- Sin pruebas pendientes para la demo. La integración con una partida real sigue dependiendo del cliente de League.

## 2026-12-18 · Terminología de las guías

- Se unificaron las etiquetas y referencias de League como «Champ Select» y «Selección de campeón». VALORANT usa «Agent Select» y «Elección de agente».
- Se registró la preferencia en AGENTS.md. Se revisaron las referencias y git diff --check. No quedan tareas pendientes.

## 2026-12-18 · Captura actualizada de Champ Select en la web

- Tras finalizar la demo secuencial de League, ambos README ya usan las capturas nuevas en inglés y español.
- Se sustituyó la captura antigua de la web por la nueva en la portada, la vista de League y la galería.
- Se verificaron los hashes de la captura, las referencias y la sintaxis JavaScript. No se modificó la app ni el puente. Sin tareas pendientes para las capturas.

## 2026-12-18 · Salas en la portada web

- Se añadieron las capturas de las salas de League y VALORANT al conjunto de móviles de la portada, junto a Champ Select y Agent Select.
- Los móviles se abren en el visor al pulsarlos. En pantallas pequeñas se distribuyen en dos filas.
- Se comprobó la portada de escritorio con Edge headless, la sintaxis JavaScript y git diff --check. Se revisó también una captura de ventana estrecha; Edge puede aplicar un ancho mínimo al modo headless.
- No se modificó la app ni el puente. Sin cambios pendientes en las capturas.

## 2026-12-18 · Último turno conjunto en Champ Select

- En la demo de League, tu tarjeta aparece al final y el último aliado queda justo encima. Ambos eligen en el último turno aliado y el último rival queda pendiente hasta después.
- Se actualizaron las capturas de ambos README y la imagen de la web.
- Pasaron las pruebas Android. Se compiló e instaló el APK Dev conservando datos y se verificó SHA-256. Se cerró Medium_Phone, iniciado sin sonido.
- Se conservan los datos y la disposición del cliente conectado. No quedan pruebas pendientes de la demo.

## 2026-12-18 · Móviles más grandes en la portada

- Se amplió el espacio de la portada dedicado a las cuatro capturas y se ajustó su posición. En móvil se redujeron los márgenes de la cuadrícula.
- Se revisó la portada de escritorio con Edge headless. Pasaron git diff --check y la comprobación de sintaxis JavaScript. No se modificó la app ni el puente.

## 2026-12-18 · Titular de la web

- Se cambió el titular y el título de la pestaña a «Tu lobby, en tu móvil».
- Se verificaron las referencias y git diff --check. No se modificó la app ni el puente. Sin tareas pendientes.

## 2026-12-18 · Terminología de la web

- Se actualizó el texto de portada para mencionar la sala, la búsqueda de partida, la Selección de campeón de League y la Elección de agente de VALORANT.
- Se unificaron las etiquetas y descripciones de la web. Se verificaron la sintaxis JavaScript y git diff --check. No se modificó la app ni el puente.

## 2026-12-18 · Presentación de capturas por juego

- Se sustituyó la imagen fija de cada panel por una presentación de móviles con avance automático, controles anterior/siguiente y pausa, contador y ampliación.
- La presentación se detiene fuera de pantalla y respeta la preferencia de movimiento reducido.
- Se verificaron la sintaxis JavaScript, el diseño en Edge y los controles y avance automático de VALORANT mediante el navegador. No se modificó la app ni el puente.

## 2026-12-18 · Presentación ampliada

- Se ampliaron las capturas del panel de ambos juegos y se añadió una transición de desvanecimiento y desplazamiento con imágenes precargadas.
- El control de reproducción muestra icono y texto para pausar o reanudar.
- Se revisó el panel en Edge y se comprobaron los controles y el avance automático. Pasaron la sintaxis JavaScript y git diff --check. No se modificó la app ni el puente.

## 2026-12-18 · Crédito de la web

- Se añadió «App made by turigar» al pie de página con enlace al perfil de GitHub turiDev7.
- Se comprobó el enlace en el HTML y git diff --check. No se modificó la app ni el puente.

## 2026-12-18 · Galería ampliada

- Se aumentó la altura de las capturas y se ajustó la galería a tres columnas en escritorio, dos en tabletas y una en móviles pequeños.
- Se revisó la galería en Edge y se comprobó git diff --check. No se modificó la app ni el puente.

## 2026-12-18 · Tráiler de RemoteQueue

- Se creó un tráiler en inglés de 40 segundos con capturas de League y VALORANT, entradas animadas, música sintetizada original y el crédito «App made by turigar».
- El vídeo está en docs/trailer/RemoteQueue-Trailer.mp4. El generador está en scripts/create-trailer.mjs.
- Se comprobó el MP4 con FFmpeg: H.264, 1280 × 720, 24 fps y audio AAC. Se inspeccionaron fotogramas de League, VALORANT y créditos. Pasaron la comprobación de sintaxis de Node y git diff --check.
- No se modificaron la app ni el puente. No fue necesario iniciar el emulador. No quedan tareas pendientes para el vídeo.

## 2026-12-18 · Web bilingüe y menús de modos

- Los sliders y la galería destacan los menús de modos de League y VALORANT. Ambos README identifican las capturas correspondientes.
- Se añadió el selector ES/EN con detección del idioma del navegador, inglés como alternativa y preferencia guardada localmente.
- La web cambia textos, etiquetas y capturas según el idioma, incluidas las de Windows.
- Se comprobaron en Edge los cambios de idioma, ambas galerías y las imágenes del slider. Se verificaron los archivos de captura y la sintaxis JavaScript. No se modificó la app ni el puente.

## 2026-12-18 · Nuevo montaje del tráiler

- Se rehízo el vídeo con 11 planos de 30 segundos en total, encuadres de detalle, teléfonos inclinados, movimientos de cámara y partículas animadas.
- Se añadieron cortes al ritmo de una banda sonora sintetizada con percusión e impactos. Se mantuvieron los textos en inglés y «App made by turigar».
- Se actualizó el generador y se separó el montaje en scripts/trailer-motion.mjs. Se verificaron la sintaxis de Node, git diff --check, los metadatos H.264/AAC y fotogramas del vídeo.
- No se modificaron la app ni el puente. No quedan tareas pendientes del montaje.

## 2026-12-18 · Propuesta visual independiente

- Se revisó Mimic y se creó design-preview/ como ejemplo separado de RemoteQueue con portada de color, móviles animados y secciones que aparecen al desplazarse.
- Se comprobó la portada en Edge y la sintaxis JavaScript. La web actual en website/ permanece intacta.
- La propuesta queda pendiente de elección del usuario antes de integrarla en la web principal.

## 2026-12-18 · Tráiler para redes en Full HD

- Se creó un montaje de 20,5 segundos en 1920 × 1080 a 30 fps, con entradas independientes de producto, planos de detalle a pantalla completa y composiciones alternas.
- Se añadió una banda sonora original estéreo con percusión, acordes e impactos sincronizados con los cortes. Se conservaron los textos en inglés y el crédito final.
- Se actualizaron scripts/create-trailer.mjs y scripts/trailer-motion.mjs y se añadió scripts/trailer-score.mjs.
- Se comprobó el MP4 con FFmpeg, incluidos H.264 y AAC estéreo. Se revisaron fotogramas del montaje y del crédito, la sintaxis de Node y git diff --check.
- No se modificaron la app ni el puente. No quedan tareas pendientes del vídeo.

## 2026-12-18 · Modos de juego en el tráiler

- Se añadieron dos planos dedicados a los menús de modos de League y VALORANT con capturas reales en inglés.
- El montaje dura ahora 27,5 segundos. La música se sincroniza con los nuevos cortes.
- Se revisaron fotogramas de ambos menús, los metadatos del MP4, la sintaxis de Node y git diff --check.
- No se modificaron la app ni el puente. No quedan tareas pendientes del vídeo.

## 2026-12-18 · Prototipo por secciones al desplazarse

- Se eliminó el slider del prototipo y se organizaron las capturas en secciones de lobby, Selección de campeón, modos y Elección de agente.
- Los textos y las imágenes entran progresivamente al desplazarse. Las imágenes tienen un movimiento suave ligado al desplazamiento y respetan la preferencia de movimiento reducido.
- Se comprobó en Edge la aparición de secciones al desplazarse y la carga de las cuatro capturas. Pasaron la sintaxis JavaScript y git diff --check. La web principal sigue intacta.

## 2026-12-18 · Tráiler con grabación de la demo

- Se creó RemoteQueue-Demo-Reel.mp4, un montaje de 60 segundos en Full HD con vídeo grabado de la demo Android de League y VALORANT.
- Incluye conexión, modos, sala, búsqueda, confirmación, Champ Select, runas, Agent Select y colección. Conserva textos ingleses, música original y crédito de turigar.
- Las grabaciones originales están en docs/trailer/footage y el montaje se reproduce con scripts/create-demo-reel.mjs.
- Se revisaron fotogramas de ambos juegos y se decodificó el MP4 completo. Se verificaron H.264, 1080p a 30 fps de salida y AAC estéreo. La grabación original tiene frecuencia variable.
- Medium_Phone se cerró con permiso y ADB confirmó que no quedaban dispositivos. No se modificaron la app ni el puente. No quedan tareas pendientes del vídeo.

## 2026-12-18 · Corto de comedia animada

- Se creó RemoteQueue-Cartoon.mp4, un corto de 37 segundos con dos personajes originales, voces sintéticas en inglés y subtítulos.
- La historia pasa del escritorio a la cocina, muestra la aceptación y elección desde el móvil y termina con una tostada quemada.
- Los guiones, el dibujo animado y los generadores están en scripts/cartoon-*.mjs, scripts/create-cartoon.mjs y scripts/generate-cartoon-voices.mjs. Las voces se conservan en docs/trailer/cartoon-voices.
- Se revisaron fotogramas, se decodificó el MP4 completo y se verificaron H.264, 1080p y audio AAC estéreo. Pasaron las comprobaciones de sintaxis y git diff --check.
- No se modificaron la app ni el puente. No quedan tareas pendientes del vídeo.
## 2026-12-21 · Aspectos en el widget

- Champ Select muestra la imagen del aspecto y del croma equipados en los controles compactos de la app.
- El widget de League ofrece Aspectos cuando hay espacio y el campeón está fijado. Permite elegir un aspecto y cambiar los cromas disponibles del aspecto equipado. La demo y la conexión comparten el selector.
- Pasaron 102 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. No hay dispositivos ADB conectados. Queda pendiente verificar visualmente el widget y confirmar la instalación en el móvil.

## 2026-12-21 · Controles de notificaciones y sonido

- League y VALORANT muestran controles compactos de notificaciones y sonido en sala y cola. La campana indica el estado con ✓ o × y el altavoz cambia al silenciarlo.
- Se mantiene el acceso a los ajustes de avisos al mantener pulsada la campana. La demo y la conexión comparten los controles. El widget refleja el estado de las notificaciones y conserva su botón de sonido.
- Pasaron 102 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar la presentación en un móvil y confirmar su instalación si no está conectado por ADB.

## 2026-12-21 · Botones de chat compactos

- Los botones de chat muestran «Chat» y el icono a la derecha. Se conserva el contador de mensajes sin leer.
- League usa el botón compacto en sala, cola y selección de campeón. VALORANT lo usa en sala y cola. La demo y la conexión comparten la presentación.
- Pasaron 102 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar el diseño en el móvil y confirmar la instalación si no está conectado por ADB.

## 2026-12-21 · Marcador del historial

- Las tarjetas de partidas muestran el icono del campeón o agente. Al tocarlas se abre un resumen de los jugadores agrupados por equipo, con KDA y súbditos o puntuación cuando están disponibles.
- League y VALORANT comparten la presentación con sus demos. Los datos ausentes se indican con guiones y los nombres ocultos de VALORANT se mantienen ocultos.
- Pasaron 104 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar el marcador con partidas reales y confirmar la instalación en el móvil.

## 2026-12-21 · Campana del widget

- El botón de avisos del widget muestra una campana dorada al activarse y una campana apagada al desactivarse. Al tocarla cambia el estado de las notificaciones.
- League y VALORANT comparten el control en la demo y la conexión. Se conserva la descripción accesible del estado.
- Pasaron 104 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar el aspecto en el móvil y confirmar la instalación.

## 2026-12-21 · Campana sin texto

- Los controles de avisos de la app muestran únicamente la campana. El estado se distingue por su color y la campana silenciada.
- Los widgets compactos, de sala y de selección ofrecen la campana directa para League y VALORANT, también en demo. Se mantienen las descripciones de accesibilidad y los ajustes al mantener pulsado en la app.
- Pasaron 104 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar la presentación en el móvil y confirmar la instalación.

## 2026-12-21 · Abrir la selección desde el widget

- Al tocar el fondo, tablero, estado o botón de elección del widget durante Champ Select se abre la pantalla de la app. Agent Select utiliza el mismo comportamiento.
- Se conserva la sesión de demo activa y los controles específicos del widget.
- Pasaron 104 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar la apertura desde el lanzador en el móvil.

## 2026-12-21 · Elección flotante desde el widget

- Los botones de elegir campeón y banear abren el selector flotante. Tocar el marco, el tablero o el estado abre la selección en la app.
- El botón de elegir agente de VALORANT conserva el selector flotante. Los controles se comparten entre demo y conexión.
- Pasaron 104 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar los toques en el móvil.

## 2026-12-21 · Limpiar preselección tras un veto

- League elimina el hover y la preselección pendiente cuando se confirma un veto del mismo campeón. Los picks fijados se conservan.
- El puente intenta limpiar también la acción del cliente y evita volver a seleccionar un campeón vetado. En la demo se puede mantener pulsado el retrato del hover para simular el veto.
- Pasaron 105 pruebas de Node, Android Lint y las pruebas y compilaciones Android normal y Dev. Queda pendiente comprobar la limpieza en un Champ Select real.


## 2026-12-22 · Tarjetas de sala y rango

- El widget usa tarjetas de jugador más estrechas y muestra el icono de perfil con el nivel debajo cuando está disponible. Conserva las posiciones y las acciones de sala.
- El rango mostrado corresponde a Solo/Dúo, Flexible o Competitivo según la cola actual. Las colas sin rango y los jugadores sin nivel público omiten esos datos.
- La app y las demos de League y VALORANT comparten la presentación del rango y los niveles disponibles.
- Pasaron 86 pruebas de Node, las pruebas Android, Lint y las compilaciones normal y Dev. Dev publicado y servidor de actualizaciones disponible en el puerto 18789.
- No había dispositivos Android conectados. Queda pendiente confirmar la instalación y revisar el aspecto en el móvil.

## 2026-12-22 · Ancho adaptable de las tarjetas

- Las tarjetas comparten todo el ancho del widget cuando hay entre dos y cinco jugadores. Una sola tarjeta queda centrada y ocupa la mitad del ancho disponible.
- Se ampliaron las tarjetas y los iconos. Los nombres usan un tamaño mayor en salas de hasta tres jugadores.
- El diseño es común a League y VALORANT, tanto en conexión como en demo.
- Pasaron las pruebas Android, Lint y las compilaciones normal y Dev. Dev publicado y servidor disponible en el puerto 18789.
- No había dispositivos Android conectados. Queda pendiente confirmar la instalación y revisar el aspecto en el móvil.

## 2026-12-22 · Paquete portátil Dev para compartir

- Se prepararon outputs/RemoteQueue-Dev-Compartir/RemoteQueue-Dev.apk y RemoteQueue-Dev-Windows.zip a partir de la publicación Dev actual.
- El ZIP incluye el ejecutable, sus dependencias, un iniciador en modo Dev y las instrucciones de vinculación. No incluye credenciales de vinculación.
- Se comprobó el SHA-256 del APK frente al manifiesto y al APK del ZIP. Dev se actualiza mediante el servidor local del equipo de desarrollo. Para otros equipos se debe compartir la nueva versión manualmente.
- La vinculación con otro PC en la misma red requiere una prueba real en ese equipo. El servidor local de actualizaciones está disponible en el puerto 18789.

## 2026-12-22 · Distribución de actualizaciones

- Se revisaron los actualizadores y la documentación de publicación. Dev utiliza el servidor local vinculado y no publica actualizaciones para otros PC.
- La edición normal consulta releases estables de GitHub. Requiere incrementar versiones, conservar la firma Android y publicar DraftLink.apk y DraftLink-Windows.zip.
- El flujo de seguridad de GitHub no publica releases automáticamente. Queda pendiente configurar una automatización de publicación si se desea.

## 2026-12-23 · Actualizaciones privadas entre PC

- Se añadió un canal HTTPS de solo lectura por la red local. El receptor verifica la huella del certificado, el hash y los archivos permitidos antes de instalar.
- Cada publicación Dev genera un ZIP de actualización y una invitación privada. El instalador registra una tarea Windows cada cinco minutos y un acceso de inicio. Android Dev recibe el APK mediante su PC vinculado y solicita confirmar la instalación.
- Se generaron outputs/RemoteQueue-Private-Setup.zip y outputs/RemoteQueue-Dev.apk. La invitación contiene una credencial de lectura y debe compartirse de forma privada. Se puede revocar y regenerar con los scripts documentados.
- Pasaron 102 pruebas de Node, pruebas Android, Lint y compilaciones normal y Dev. Se verificaron la descarga HTTPS, la instalación aislada, el rechazo de credenciales incorrectas y el registro de la tarea programada.
- El servidor privado escucha en TCP 18791 y UDP 18792. No había Android conectado. Queda pendiente comprobar la instalación y vinculación en el equipo y móvil del receptor.

## 2026-12-23 — Presencia y lista de amigos de VALORANT

- Se integró la PR #4 en main. La corrección consulta la presencia actual, ordena conectados primero, muestra modo/rondas cuando están disponibles y usa una lista desplazable con tarjeta e icono. La demo y el widget comparten el cambio.
- Las pruebas de presencia, las pruebas Android y la compilación Dev pasaron en GitHub Actions. En este equipo, la prueba Node pasó, pero `scripts/dev.ps1 -BuildOnly` no pudo conectar con el daemon Gradle. ADB tampoco pudo iniciar su servidor.
- No se envió la actualización privada a los dispositivos. El proceso de esta sesión tiene un `LOCALAPPDATA` aislado, no encuentra el vínculo Dev y no hay servidor privado escuchando en 18789/18791. No se pudo confirmar la descarga ni la notificación en ninguno de los dos dispositivos.
- AGENTS.md ahora exige distribuir cada cambio Dev a ambos y verificar que aparezca la notificación habitual. No se publicó una release pública.

## 2026-12-23 - Vinculación de dos móviles para Dev

- El puente mantiene disponibles los códigos QR/PIN durante sus tres minutos aunque ya se haya conectado un móvil. La ventana conserva el código, muestra el estado conectado y ofrece «Vincular otro dispositivo». Al generar otro código se conserva la vinculación anterior.
- Pasaron los 118 tests Node del código fuente, la compilación Windows Dev y `git diff --check`. La ejecución general de `node --test` incluyó una copia antigua bajo `build/connection-check` que falla porque falta `app/src/main/assets/demo.json`.
- El PR #5 pasó CI y se integró en `main` como `b3aa456`.
- No se pudo publicar Dev en privado. `scripts/dev-task.ps1 -Action Finish` falló porque el proceso aislado no tiene acceso a CIM. La ruta ADB del entorno no existe, no hay dispositivos conectados y no se pudieron confirmar las notificaciones de ninguno. Tampoco se encontró el vínculo local ni un servidor privado escuchando en 18789/18791.
- No se creó ninguna release pública de GitHub. Queda pendiente distribuir la compilación Dev privada a los dos móviles y confirmar sus notificaciones.
## 2026-12-23 - Chat de lobby y Agent Select de VALORANT

- El chat de grupo sigue disponible en la sala y la cola. En Agent Select se añadió un chat de equipo separado que usa el canal pregame activo, restringe mensajes al grupo correcto y mantiene el seguimiento de mensajes sin leer.
- La demo simula el historial y envío de mensajes durante Agent Select. Se ajustó la etiqueta de idioma a «Elección de agente» y su traducción «Agent Select».
- Pasaron las 105 pruebas Node, la compilación Windows Dev y la validación sintáctica de PowerShell. CI pasó las pruebas Android y `assembleDebug` en la rama de trabajo. La primera compilación falló por falta del estado simulado del chat, corregido antes de la ejecución final.
- La PR #6 se integró en main como `abdfec3`. También se cambió el cierre del servidor privado Dev para usar su evento y mutex de parada, sin depender de CIM. No se creó una release de GitHub.
- La publicación privada local no quedó confirmada. `scripts/dev-task -Finish` encontró después un bloqueo al reemplazar `build/dev/Windows/DraftLink.exe`. ADB no pudo iniciar su servidor y no había dispositivos conectados. El entorno de esta ejecución usa un `LOCALAPPDATA` aislado, así que no se pudo validar el vínculo privado ni la notificación de los dos móviles.

## 2026-12-23 - Diagnóstico de consola recurrente en el PC vinculado

- El instalador del canal Dev registra `RemoteQueue Private Updates`, una tarea que consulta actualizaciones cada cinco minutos. Su acción ya incluye `-WindowStyle Hidden`, por lo que una consola visible apunta a una tarea antigua, a una instalación distinta o a otra tarea del PC del hermano.
- Para detenerla inmediatamente en ese PC, se puede deshabilitar `RemoteQueue Private Updates` desde el Programador de tareas. Esto detiene también la búsqueda automática de actualizaciones privadas. No se modificó código porque no hay acceso a ese PC para confirmar cuál proceso crea la ventana.
- `scripts/dev-task.ps1 -Action Finish` no completó la compilación/publicación local porque `build/dev/Windows/DraftLink.exe` está bloqueado por otro proceso. No se pudo enviar ni confirmar ninguna actualización o notificación.

## 2026-12-23 - APK Dev actualizado para compartir

- Se compiló Android Dev con el código local actual y se copió a outputs/RemoteQueue-Dev.apk. Versión 0.8.220154240, SHA-256 BF8B6E1B29C41506B221CE2045A497DD326B5BDCC362D5303BFAD0BB85F23B8E.
- La compilación terminó correctamente. La publicación completa falló porque build/dev/Windows/node.exe está en uso. No se confirmó la distribución ni la instalación en móviles. No se inició un emulador.


## 2026-12-23 - Comprobación Dev silenciosa y de baja prioridad

- El instalador del seguidor configura la tarea como oculta y prioridad 7, por debajo de lo normal. Mantiene consultas cada cinco minutos y solo descarga el paquete si detecta una revisión nueva.
- La sintaxis de PowerShell y las opciones -Hidden y -Priority quedaron verificadas. No se pudo regenerar ni probar el paquete en el PC del hermano: scripts/dev-task.ps1 -Action Finish falló porque uild/dev/Windows/node.exe está en uso. El cambio está en el commit 43662f6 y se subió a origin/fix/quiet-dev-update-checks.


## 2026-12-23 - Canal privado Dev regenerado y verificado

- scripts/dev-task.ps1 detiene de forma ordenada el servidor privado antes de reemplazar 
ode.exe, evitando el bloqueo observado. Si la publicación falla, intenta volver a levantar el servidor anterior.
- Se regeneraron outputs/RemoteQueue-Private-Setup.zip y outputs/RemoteQueue-Dev.apk (0.8.220155229). El ZIP contiene la tarea oculta con prioridad 7 y mantiene comprobaciones cada cinco minutos.
- scripts/test-dev-feed.ps1 pasó bajo Windows PowerShell, incluida la descarga e instalación aislada y el rechazo de credenciales incorrectas. En PowerShell 7 falló por SYSLIB0014 al compilar un tipo que usa WebRequest; la app programada usa Windows PowerShell y la prueba válida pasó allí.
- El servidor privado vuelve a escuchar en TCP 18791. No se pudo confirmar la instalación o el rendimiento en el PC del hermano porque no está conectado a este equipo.


- El ZIP de instalación ya no incluye Instalar.cmd. Incluye Instalar.vbs, que lanza el asistente oculto, y la documentación indica abrirlo. Se verificaron el contenido del ZIP y la prueba real del canal bajo Windows PowerShell.
- El APK del ZIP y outputs/RemoteQueue-Dev.apk tienen el mismo SHA-256. El servidor escucha en TCP 18791. El móvil del hermano y la ausencia de terminal/impacto de rendimiento en su equipo no se pueden verificar desde este PC hasta que instale el paquete.


## 2026-12-23 - Verificación del acceso directo de RemoteQueue Windows

- El acceso directo de escritorio RemoteQueue Windows App apunta al ejecutable Dev y usa --dev --show. Se ejecutó y reactivó la instancia existente sin crear un segundo proceso.
- Iniciar con Windows y minimizar a la bandeja están activados. El valor DraftLinkDev del inicio de sesión apunta al mismo ejecutable con --background --dev.
- Tras finalizar la publicación Dev y esperar 20 segundos, el mismo proceso (PID 26536) seguía respondiendo, con ~106 MB de memoria. No aparecieron eventos de error de DraftLink en los últimos tres días. No se reprodujo un cierre inesperado; al cerrar la ventana, la configuración actual la oculta en la bandeja.
- No se modificó código. El emulador Android no se inició.

## 2026-12-23 - Modo visible durante la cola en el widget

- El widget de League of Legends y VALORANT muestra «En cola · [modo]» tanto en formato compacto como en el resumen. La presentación compartida sirve para la versión conectada y la demo; el modo procede del identificador de cola de League o del modo de VALORANT guardado durante el sondeo.
- `scripts/dev-task.ps1 -Action Finish` completó la publicación Dev privada. La comprobación Gradle independiente no pudo iniciarse porque Windows no cargó `native-platform.dll`. No se encontró ADB en el entorno, así que no se pudo instalar ni verificar el widget en un emulador o móvil. La comprobación inicial no encontró el servidor privado, que se inició oculto y luego respondió en TCP 18791.
- Queda pendiente confirmar visualmente la etiqueta en Android y confirmar la notificación de actualización en los dos móviles vinculados.

## 2026-12-23 - Modo actual en el botón del widget

- El botón «Modo» del resumen muestra el modo elegido y conserva la flecha de apertura. Los nombres se acortan para widgets estrechos, y los nombres largos de VALORANT también se reducen cuando su texto excede el ancho estimado. El helper compartido aplica igual a League y VALORANT, conectados y demo.
- Pasaron las pruebas unitarias Android, `assembleDebug`, Android Lint y `git diff --check` de los archivos del cambio. Se publicó Dev y se instaló `outputs/RemoteQueue-Dev.apk` en el emulador conservando sus datos. `dumpsys package` confirmó la versión 0.8.220220432. El emulador se cerró y el servidor privado respondió en TCP 18791.
- No se pudieron confirmar por separado las notificaciones ni la descarga en los dos móviles vinculados.

## 2026-12-23 - Revisión del modo del botón del widget

- Verificado el recorrido de League: el bridge toma `queueId` de la configuración real de sala en `state` y `widgetDraft`; el sondeo del widget actualiza `lolQueue` si cambia. La demo publica su `queue` simulado por el mismo camino. El botón solo muestra Solo/Dúo para el ID 420; Draft, Flexible, ARAM, Arena y otros IDs usan sus etiquetas mapeadas. El 420 es también el valor inicial antes de recibir estado del cliente.
- Pasaron todas las pruebas unitarias Android. `scripts/dev-task.ps1 -Action Finish` publicó Dev. El primer intento encontró un `node.exe` huérfano del servidor `dev-feed.mjs` bloqueando la compilación Windows. Se detuvo ese proceso concreto, se repitió la publicación y el servidor quedó disponible en TCP 18791.
- No se modificó lógica de la app. No se comprobó visualmente el widget en un móvil ni se confirmaron las notificaciones de actualización de los dos móviles.

