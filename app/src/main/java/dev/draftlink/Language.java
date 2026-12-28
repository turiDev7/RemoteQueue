package dev.draftlink;

import android.app.AlertDialog;
import android.content.Context;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.view.View;
import java.util.HashMap;
import java.util.Map;

final class Language {
    private static Bitmap spainFlag;
    private static volatile boolean english;
    private static org.json.JSONObject runeNames;
    private static final Map<String,String> words=new HashMap<>();
    static {
        words.put("Espera unos segundos antes de elegir agente","Wait a few seconds before selecting an agent");
        words.put("Primera elección","First pick");
        words.put("Siguiente","Next");
        words.put("Turno","Turn");
        words.put("¡Recibido!","Got it!");
        words.put("mensajes sin leer","unread messages");
        words.put("Chat de la sala","Lobby chat");
        words.put("Chat de la elección de agente","Agent Select chat");
        words.put("Chat aún no disponible.","Chat is not available yet.");
        words.put("Cambiar posiciones","Change positions");
        words.put("Guardar","Save");
        words.put("Equipo de la sala","Lobby team");
        words.put("Preferencias","Preferences");
        words.put("Polivalente","Fill");
        words.put("Intercambios","Swaps");
        words.put("Runas equipadas","Equipped runes");
        words.put("Cambiar página de runas","Change rune page");
        words.put("Abrir app","Open app");
        words.put("¿Confirmar agente?","Confirm agent?");
        words.put("Elección de agente","Agent Select");
        words.put("Perfiles del equipo","Team profiles");
        words.put("Elegir agente","Choose agent");
        words.put("Más tarde","Later");
        words.put("Silenciar sonido","Mute sound");
        words.put("Activar sonido","Enable sound");
        words.put("V","W");
        words.put("D","L");
        words.put("Tu turno de selección","Your selection turn");
        words.put("Te toca banear","Your turn to ban");
        words.put("Te toca elegir campeón","Your turn to pick a champion");
        words.put("Abre la selección de campeón para continuar.","Open champion select to continue.");
        words.put("Aliados","Allies");words.put("Rivales","Enemies");
        words.put("Vetos aliados","Ally bans");words.put("Vetos rivales","Enemy bans");
        words.put("Elegir veto","Choose ban");words.put("Elegir campeón","Choose champion");
        words.put("Fijar","Lock in");words.put("Banear","Ban");words.put("Tu elección","Your pick");
        words.put("Conexión al PC","PC connection");
        words.put("Manteniendo la conexión al PC","Keeping the PC connection active");
        words.put("No se pudieron consultar las actualizaciones","Could not check for updates");
        words.put("Comprueba que el PC Dev esté abierto y conectado a la misma red.","Check that the Dev PC is running and connected to the same network.");
        words.put("No hay una versión Dev más reciente en el PC.","There is no newer Dev version on the PC.");
        words.put("PC guardado","Saved PC");
        words.put("Conectando al último PC guardado…","Connecting to the last saved PC…");
        words.put("La app está desconectada.","The app is disconnected.");
        words.put("El PC ya no reconoce este vínculo. Puedes vincularlo de nuevo.","The PC no longer recognizes this pairing. You can pair again.");
        words.put("Vincular con PIN o QR","Pair with PIN or QR");
        words.put("Volver al PC guardado","Return to saved PC");
        words.put("Modo","Mode");
        words.put("Invitar","Invite");
        words.put("Historial","History");
        words.put("Buscar","Search");
        words.put("Abrir","Open");
        words.put("Cancelar","Cancel");
        words.put("Acción completada","Action completed");
        words.put("Invitación enviada a ","Invitation sent to ");
        words.put("Cambiar croma del aspecto equipado","Change equipped skin chroma");
        words.put("Croma","Chroma");
        words.put("El aspecto equipado no tiene cromas disponibles","The equipped skin has no available chromas");
        words.put("Tiempo de cola no disponible","Queue time unavailable");
        words.put("Cargando partida","Loading match");
        words.put("La partida está iniciándose","The match is starting");
        words.put("Reconectando a la partida","Reconnecting to the match");
        words.put("Esperando resultados","Waiting for results");
        words.put("Primera elección","First pick");
        words.put("Tu equipo","Your team");
        words.put("Desconectar app","Disconnect app");
        words.put("App desconectada","App disconnected");
        words.put("La sala se conserva.","Your lobby stays open.");
        words.put("Reconectar app","Reconnect app");
        words.put("Reconectar","Reconnect");
        words.put("Avisos","Alerts");
        words.put("Notificaciones","Notifications");
        words.put("Estado de partida","Match status");
        words.put("¡La partida ha empezado!","The match has started!");
        words.put("Has entrado en partida.","You have entered the match.");
        words.put("Has entrado en la elección de agente.","You have entered agent select.");
        words.put("Equipo rival","Enemy team");
        words.put("Sin partidas recientes","No recent matches");
        words.put("RemoteQueue actualizado","RemoteQueue updated");
        words.put("Siguiente campeón","Next champion");
        words.put("Siguiente agente","Next agent");
        words.put("Abrir la nueva versión","Open the new version");
        String[] statsWords={"Ver historial y rango|View history and rank","Historial y rango|Match History and Rank","Rango competitivo|Competitive rank",
            "Partidas recientes|Recent matches","Sin rango disponible|Rank unavailable","Sin resultado|Result unavailable",
            "Victoria|Victory","Derrota|Defeat","Cargar más|Load more","Actualizar|Refresh","Volver|Back",
            "No se pudieron cargar todos los datos. Comprueba el cliente del juego.|Some data could not be loaded. Check the game client.",
            "Solo/Dúo|Solo/Duo","Flexible|Flex","Competitivo|Competitive","Sin clasificar|Unrated",
            "Hierro|Iron","Bronce|Bronze","Plata|Silver","Oro|Gold","Platino|Platinum","Diamante|Diamond",
            "Ascendente|Ascendant","Inmortal|Immortal","Radiante|Radiant","Esmeralda|Emerald","Maestro|Master",
            "Gran Maestro|Grandmaster","Retador|Challenger"," PL| LP"," V / | W / "," D| L",
            "GOLD|Gold","SILVER|Silver","BRONZE|Bronze","IRON|Iron","PLATINUM|Platinum","DIAMOND|Diamond",
            "EMERALD|Emerald","MASTER|Master","GRANDMASTER|Grandmaster","CHALLENGER|Challenger"};
        for(String entry:statsWords){String[] pair=entry.split("\\|",2);words.put(pair[0],pair[1]);}
        String[] connectionWords={"Conectado|Connected","Verificado|Verified","Comprobando…|Checking…","Sin red|No network",
            "PC sin respuesta|PC not responding","Vinculación caducada|Pairing expired","Demo local|Local demo",
            "Sin conexión activa|No active connection","Sin vincular|Not paired","Sin verificar|Not verified",
            "Última verificación|Last verified","Diagnóstico de conexión|Connection diagnostics","Cerrar|Close",
            "Comprobar de nuevo|Check again","El puente del PC responde correctamente.|The PC bridge is responding.",
            "Conecta el móvil a la red local del PC.|Connect the phone to the PC's local network.",
            "Comprueba que RemoteQueue esté abierto en el PC y que ambos estén en la misma red.|Check that RemoteQueue is open on the PC and both devices share a network.",
            "El PC renovó sus códigos. Vincula el móvil de nuevo.|The PC renewed its codes. Pair the phone again.",
            "La demo funciona localmente sin conexión al PC.|The demo runs locally without a PC connection.",
            "Vincula el móvil mediante QR o PIN.|Pair the phone using QR or PIN.",
            "Conecta al último PC guardado para comprobarlo.|Connect to the last saved PC to check it."};
        for(String entry:connectionWords){String[] pair=entry.split("\\|",2);words.put(pair[0],pair[1]);}
        words.put("Página equipada sin nombre","Unnamed equipped page");
        words.put("Recibe avisos de partida y selección de campeón mientras Android mantenga la app activa. El sistema puede suspender los avisos en segundo plano.",
            "Receive match and champion select alerts while Android keeps the app active. The system may suspend background alerts.");
        words.put("El PC generó códigos nuevos. Vincula el móvil de nuevo.","The PC generated new codes. Pair the phone again.");
        words.put("Selecciones de Swiftplay","Swiftplay selections");
        words.put("Elige campeón y posición antes de buscar partida.","Choose your champion and position before queueing.");
        words.put("Configura los campeones en el cliente de League.","Configure champions in the League client.");
        words.put("Cambiar posición","Change position");
        words.put("Cambiar hechizo D","Change D spell");
        words.put("Cambiar hechizo F","Change F spell");
        words.put("Campeones elegidos antes de buscar","Champions selected before queueing");
        words.put("Selección y catálogo de la versión clásica","Classic selection and roster");
        words.put("Ajustar aviso permanente","Configure persistent notification");
        words.put("Permiso de notificaciones","Notification permission");
        words.put("Permite las notificaciones para recibir los avisos de partida.","Allow notifications to receive match alerts.");
        words.put("Versión clásica de League of Legends.","Classic version of League of Legends.");
        words.put("Runas y maestrías en el cliente Classic","Runes and masteries in the Classic client");
        words.put("Mantiene una conexión local con el PC para recibir avisos de partida. Android requiere un servicio visible. Puedes ajustar su aviso permanente desde las opciones de notificaciones. Puede aumentar el consumo de batería.",
            "Keeps a local PC connection for match alerts. Android requires a visible service. You can configure its persistent notification in notification settings. Battery use may increase.");
        words.put("Organiza tu equipo y busca partida.","Organize your team and find a match.");
        words.put("Tu equipo","Your team");
        words.put("Intercambios","Swaps");
        words.put("No se pudieron cargar los campeones y runas. Inténtalo de nuevo.","Could not load champions and runes. Try again.");
        words.put("Espacio libre","Empty slot");
        words.put("Listo","Ready");
        words.put("Aliado","Ally");
        words.put("Mapa","Map");
        words.put("Desconocido","Unknown");
        words.put("Filtrar por rol","Filter by role");
        words.put("Modo de juego","Game mode");
        words.put("Jugar de nuevo","Play again");
        words.put("Selecciona tu agente.","Select your agent.");
        words.put("Búsqueda de partida","Match search");
        words.put("Duelista","Duelist");
        words.put("Favorito","Favorite");
        words.put("Avisos en segundo plano","Background alerts");
        words.put("Recibe avisos de partida cuando la app esté en segundo plano.","Receive match alerts while the app is in the background.");
        words.put("Avisos de League en segundo plano activos","League background alerts are active");
        words.put("Detener avisos","Stop alerts");
        words.put("Activar avisos","Enable alerts");
        words.put("Activados","Enabled");
        words.put("Desactivados","Disabled");
        words.put("Ajustes de batería","Battery settings");
        words.put("No se pudieron iniciar los avisos en segundo plano","Could not start background alerts");
        words.put("Permite las notificaciones para activar los avisos en segundo plano.","Allow notifications to enable background alerts.");
        words.put("Mantiene una conexión local con el PC y muestra una notificación permanente mientras está activo. Puede aumentar el consumo de batería. Los ajustes del sistema pueden limitar la actividad en segundo plano.",
            "Keeps a local connection to the PC and shows an ongoing notification while active. It may use more battery. System settings can limit background activity.");
        words.put("Iniciador","Initiator");
        words.put("Controlador","Controller");
        words.put("Centinela","Sentinel");
        words.put("Dodge reciente","Recent dodge");
        words.put("Saltar espera","Skip wait");
        words.put("Penalización de cola","Queue penalty");
        words.put("Has dodgeado recientemente. Espera antes de buscar otra partida.","You recently dodged. Wait before searching for another match.");
        words.put("Espera antes de buscar otra partida.","Wait before searching for another match.");
        words.put("Partidas en la Grieta del Invocador.","Matches on Summoner’s Rift.");
        words.put("Partidas en Classic Rift.","Classic Rift matches.");
        words.put("Combate en el Abismo de los Lamentos.","Fight in the Howling Abyss.");
        words.put("Combates en la Arena.","Fight in the Arena.");
        words.put("Practica con tu campeón.","Practice with your champion.");
        words.put("Partidas más rápidas","Faster matches");
        words.put("Posiciones","Positions");
        words.put("Equipo","Team");
        words.put("Marcador de la partida","Match scoreboard");
        words.put("Jugadores","Players");
        words.put("Jugador","Player");
        words.put("Puntuación","Score");
        words.put("Súbditos","Minions");
        words.put("Sin datos disponibles","No data available");
        words.put("Sala abierta","Open lobby");
        words.put("Sala cerrada","Closed lobby");
        words.put("Los amigos pueden unirse sin invitación","Friends can join without an invitation");
        words.put("Solo con invitación","Invitation only");
        words.put("Solo el líder puede cambiar la privacidad de la sala","Only the lobby leader can change privacy");
        String entries=
            "Penalización activa|Active penalty\nVetos de tu equipo|Your team bans\nVetos del rival|Enemy team bans\nInvocador|Summoner\nRival|Opponent\n"+
            "Dodge · Salir de la selección|Dodge · Leave champion select\n¿Dodgear la partida?|Dodge this match?\nSalir puede aplicar una penalización de cola y pérdida de PL.|Leaving may incur a queue penalty and LP loss.\n"+
            "Imagen no disponible|Image unavailable\n"+
            "Aspecto base|Base skin\n"+
            "Autofill protegido|Autofill protected\nAutofill posible|Autofill possible\n"+
            "Resaltar roles prioritarios|Highlight priority roles\nPrioritario|Priority\n"+
            "Solicitud de intercambio de rol|Role swap request\nSolicitud de intercambio de pick order|Pick order swap request\nBanear|Ban\nPrepick|Pre-pick\nVetos|Bans\nElección|Pick\nEligiendo…|Picking…\nPreparación final|Final preparation\nEsperando turno|Waiting for turn\n"+
            "Fase de vetos|Ban Phase\nFase de preselección|Pre-Pick phase\nCrear página de runas|Create rune page\nNombre de la página|Page name\nSimular solicitud de intercambio|Simulate swap request\n"+
            "Valor · Superior|Resolve · Top\nPrecisión · ADC|Precision · ADC\n"+
            "Buscando el PC guardado…|Looking for the saved PC…\n"+
            "No se pudo conectar al PC guardado. Comprueba que RemoteQueue esté abierto y ambos dispositivos estén en la misma red.|Could not connect to the saved PC. Check that RemoteQueue is open and both devices are on the same network.\n"+
            "Conecta tu PC|Connect your PC\n"+
            "Haz doble clic en el icono de RemoteQueue de la bandeja de Windows. Usa la misma red que tu PC.|Double-click the RemoteQueue icon in the Windows tray. Use the same network as your PC.\n"+
            "Escanear código QR|Scan QR code\nO introduce el PIN de 8 cifras|Or enter the 8-digit PIN\n"+
            "Conectar con PIN|Connect with PIN\nReconectar PC guardado|Reconnect saved PC\nConectar al último PC guardado|Connect to last saved PC\n"+
            "Probar sin PC|Try without a PC\nProbar sin PC (Demo)|Try without a PC (Demo)\nNo se pudo abrir GitHub.|Could not open GitHub.\nBuscar actualizaciones|Check for updates\nDesconectar|Disconnect\n"+
            "Elige un juego|Choose a game\nPC conectado|PC connected\nCambiar juego|Change game\n"+
            "¡Partida encontrada!|Match found!\nPartida encontrada|Match found\nAcepta o rechaza desde aquí|Accept or decline here\nNo se pudo responder a la partida|Could not respond to the match\n"+
            "Hay una confirmación de partida disponible.|A match confirmation is available.\n"+
            "Partida aceptada|Match accepted\nEsperando a los jugadores…|Waiting for players…\nLa confirmación se ha enviado.|The confirmation was sent.\n"+
            "Selección de campeón|Champ Select\nHas entrado en la selección de campeón.|You have entered champion select.\n"+
            "En partida|In game\nPartida en curso|Match in progress\nModos de juego|Game modes\nCompetitivo|Competitive\n"+
            "Preselección|Hover\n"+
            "Modos estándar|Standard modes\nCombate a muerte|Deathmatch\nModos alternativos|Alternative modes\nOtros modos|Other modes\n"+
            "Sin clasificación|Unrated\nEscalada de armas|Escalation\nPlay again · Jugar de nuevo|Play again\n"+
            "Colección de aspectos|Skin collection\n"+
            "Núcleo|Core\nTiempo limitado|Limited time\nCalentamiento|Warm up\nPersonalizada|Custom\n"+
            "Sin modos disponibles|No modes available\nEntrenamiento básico|Basic training\nPartida personalizada|Custom game\n"+
            "Combate a muerte por equipos|Team deathmatch\n"+
            "Faltan cifras del PIN|Enter all PIN digits\nNo se pudo cargar la demo.|Could not load the demo.\n"+
            "Puedes usar el PIN sin dar acceso a la cámara.|You can use the PIN without camera access.\n"+
            "Buscando el PC…|Looking for the PC…\nCargando…|Loading…\nEnviando…|Sending…\n"+
            "Comprueba la red y los códigos. Si el PIN falla, prueba el QR.|Check the network and codes. If the PIN fails, try the QR code.\n"+
            "Sin respuesta. Comprueba el PC y la red.|No response. Check the PC and network.\nEsperando a League|Waiting for League\n"+
            "Reconectando con el PC…|Reconnecting to the PC…\n"+
            "No hay amigos disponibles.|No friends available.\nNo hay aspectos disponibles|No skins available\n"+
            "Esperando al resto de jugadores…|Waiting for the other players…\nPartida rechazada|Match declined\n"+
            "Sala creada|Lobby created\nAcción enviada|Action sent\nDemo · Acción simulada|Demo · Simulated action\n"+
            "No se pudo enviar el mensaje. Inténtalo de nuevo.|Could not send the message. Try again.\n"+
            "PARTIDA ENCONTRADA|MATCH FOUND\nACEPTAR|ACCEPT\nRECHAZAR|DECLINE\n"+
            "Esperando a que termine la confirmación…|Waiting for the ready check to end…\n"+
            "Crear sala|Create lobby\nConfirmar|Confirm\nVolver a la sala|Back to lobby\nSalir de la demo|Exit demo\n"+
            "Sonido de partida: activado|Match sound: on\nSonido de partida: silenciado|Match sound: muted\n"+
            "Invitar a la sala|Invite to lobby\n＋   Invitar a la sala|＋   Invite to lobby\nInvitar amigos|Invite friends\n"+
            "Cambiar modo|Change mode\nSalir de la sala|Leave lobby\n¿Salir de la sala?|Leave the lobby?\n"+
            "Iniciar práctica|Start practice\nBuscar partida|Find match\nCancelar búsqueda|Cancel search\n"+
            "Buscando partida|Finding match\nPartida terminada|Match ended\nPlay again · Volver a la sala|Play again · Back to lobby\n"+
            "Salir|Exit\nEsperando al cliente de League…|Waiting for the League client…\n"+
            "Cargar campeones y runas|Load champions and runes\nSelección|Selection\nTU EQUIPO|YOUR TEAM\nEQUIPO RIVAL|OPPOSING TEAM\n"+
            "Tus posiciones|Your positions\nTodos|All\nSuperior|Top\nJungla|Jungle\nCentral|Middle\nInferior|Bottom\nApoyo|Support\nPolivalente|Fill\n"+
            "Sin asignar|Unassigned\nSin elegir|Not selected\nPrincipal|Primary\nSecundaria|Secondary\n"+
            "Todavía no hay mensajes.|No messages yet.\nEsperando al chat de League…|Waiting for League chat…\n"+
            "Escribe un mensaje|Write a message\nCerrar|Close\nEnviar|Send\nCancelar|Cancel\nVolver|Back\nAceptar|Accept\nRechazar|Decline\n"+
            "Buscar por nombre|Search by name\nEn línea|Online\nDesconectado|Offline\nDesconectados|Offline\nGeneral|General\n"+
            "Expulsar|Remove\nDar liderazgo|Transfer leadership\n¿Expulsar a %s de la sala?|Remove %s from the lobby?\n¿Dar el liderazgo a %s?|Transfer leadership to %s?\nAspectos|Skins\nAspectos disponibles|Available skins\n"+
            "Colección de aspectos|Skin collection\nElegir agente|Choose agent\nFijar agente|Lock agent\nAgentes|Agents\n"+
            "Selección de agente|Agent selection\nVolver a juegos|Back to games\nSala|Lobby\nEn cola|In queue\nCola|Queue\n"+
            "Finalizar partida de prueba|Finish demo match\nPreseleccionado|Selected\nFijado|Locked\n"+
            "Armas cortas|Sidearms\nEscopetas|Shotguns\nFusiles de precisión|Sniper rifles\n"+
            "Armas pesadas|Heavy weapons\nCuerpo a cuerpo|Melee\n"+
            "Cambiar cola|Change queue\nCola: |Queue: \nTú|You\nAliado |Ally \n"+
            "Arena clásica|Classic Arena\nEntrenamiento|Training\nPosición principal|Primary position\nPosición secundaria|Secondary position\n"+
            "⌄   Elegir campeón|⌄   Choose champion\n⌄   Elegir campeón para banear|⌄   Choose champion to ban\n"+
            "Elegir campeón|Choose champion\nCambiar de rol|Swap position\nCambiar pick order|Swap pick order\n"+
            "Cambiar hechizo|Change spell\nEditar página|Edit page\nEditar página de runas|Edit rune page\n"+
            "Cambiar página|Change page\n¿Descartar los cambios sin guardar?|Discard unsaved changes?\nDescartar|Discard\n"+
            "Páginas de runas|Rune pages\nGUARDAR|SAVE\nElige cuatro runas principales y dos secundarias de filas distintas.|Choose four primary runes and two secondary runes from different rows.\n"+
            "Elige dos runas secundarias de filas distintas.|Choose two secondary runes from different rows.\n"+
            "Revisa la página seleccionada.|Check the selected page.\nSin páginas disponibles.|No pages available.\nNo hay páginas editables|No editable pages\n"+
            "No hay intercambios disponibles con este jugador.|No swaps available with this player.\nTu turno ha terminado|Your turn has ended\n"+
            "Hay una nueva versión disponible|A new version is available\nActualizar|Update\nAbrir ajustes|Open settings\nPermiso de instalación|Installation permission\n"+
            "Android necesita que permitas instalar aplicaciones desde RemoteQueue.|Android needs permission to install apps from RemoteQueue.\n"+
            "Permite instalar actualizaciones desde RemoteQueue para continuar.|Allow updates from RemoteQueue to continue.\n"+
            "No se pudieron consultar las actualizaciones|Could not check for updates\nActualizaciones|Updates\n"+
            "No se pudo instalar la actualización|Could not install the update\nNo se pudo actualizar|Could not update\n"+
            "No hay una versión publicada más reciente.|No newer release is available.\nCentra el QR de RemoteQueue en la cámara|Center the RemoteQueue QR code in the camera\n"+
            "Solicitar|Request\nClave|Keystone\nFragmentos|Shards\n"+
            "Aspectos · |Skins · \nCola: |Queue: \nJugador |Player \nAliado |Ally \nInvitación de |Invitation from \n"+
            "Gestionar a |Manage \nIntercambios con |Swaps with \n"+
            "Sin respuesta del PC|No response from PC\nAcción no disponible|Action unavailable\n"+
            "Acción Valorant: Abre VALORANT para detectar la región|Open VALORANT to detect the region\n"+
            "Acción Valorant: Abre VALORANT para gestionar la sala|Open VALORANT to manage the lobby\n"+
            "Acción Valorant: Agente no disponible|Agent unavailable\n"+
            "Acción Valorant: Agente no adquirido|Agent not owned\n"+
            "Acción Valorant: Preselecciona primero el agente|Select the agent first\n"+
            "Acción Valorant: Aspecto no disponible|Skin unavailable\n"+
            "Acción Valorant: Cola no disponible|Queue unavailable\n"+
            "Idioma|Language\nEspañol|Spanish\nInglés|English";
        for(String line:entries.split("\n")){
            String[] pair=line.split("\\|",2);
            if(pair.length==2)words.put(pair[0],pair[1]);
        }
    }
    static void init(Context c){
        english=c.getSharedPreferences("language",0).getBoolean("english",true);
        if(runeNames==null)try(java.io.InputStream in=c.getAssets().open("rune-names.json")){
            java.util.Scanner scanner=new java.util.Scanner(in,"UTF-8").useDelimiter("\\A");
            runeNames=new org.json.JSONObject(scanner.next());
        }catch(Exception ignored){}
    }
    static String displayName(org.json.JSONObject item){
        org.json.JSONObject rune=runeNames==null?null:runeNames.optJSONObject(String.valueOf(item.optInt("id")));
        if(rune!=null)return rune.optString(english?"en":"es",item.optString("name"));
        return english?item.optString("nameEn",item.optString("name")):item.optString("name");
    }
    static String t(String text){
        if(!english || text==null)return text;
        String exact=words.get(text);
        if(exact!=null)return exact;
        for(String prefix:new String[]{"◈   ","◇   ","＋   ","◈  ","♜  ","⚔  ","♢  ","✧  ","▾  ","▸  "}){
            if(text.startsWith(prefix))return prefix+t(text.substring(prefix.length()));
        }
        if(text.startsWith("Tú · "))return "You · "+text.substring(5);
        if(text.startsWith("Invocador "))return "Summoner "+text.substring(10);
        if(text.startsWith("Banear "))return "Ban "+text.substring(7);
        if(text.startsWith("Fijar "))return "Lock "+text.substring(6);
        if(text.equals("⌄  Cambiar"))return "⌄  Change";
        for(String prefix:new String[]{"Aspectos · ","Cola: ","Invocador ","Jugador ","Aliado ","Invitación de ","Gestionar a ","Intercambios con "}){
            if(text.startsWith(prefix))return words.getOrDefault(prefix,prefix)+text.substring(prefix.length());
        }
        return text;
    }
    static String notificationText(CharSequence text){
        if(text==null)return null;
        String value=text.toString();
        for(String key:new String[]{"¡Partida encontrada!","Selecciona tu agente.","Selección de campeón",
            "Has entrado en la selección de campeón.","Acepta o rechaza desde aquí","Esperando al resto de jugadores…",
            "No se pudo responder a la partida","Demo · Acción simulada","Hay una nueva versión disponible",
            "RemoteQueue actualizado","Abrir la nueva versión","Actualizar","Cancelar","Aceptar","Rechazar"}){
            if(value.equals(key) || value.equals(words.get(key)))return t(key);
        }
        return value;
    }
    static void show(Context c,Runnable changed){
        new AlertDialog.Builder(c).setTitle(t("Idioma"))
            .setSingleChoiceItems(new String[]{"English","Español"},english?0:1,(d,i)->{
                english=i==0;
                c.getSharedPreferences("language",0).edit().putBoolean("english",english).apply();
                ConnectionWidget.updateAll(c);
                QueueAlerts.languageChanged(c);
                NotificationLanguage.refresh(c);
                d.dismiss();changed.run();
            }).setNegativeButton(t("Cancelar"),null).show();
    }
    static View flagButton(Context c,Runnable click){
        if(spainFlag==null)spainFlag=BitmapFactory.decodeResource(c.getResources(),R.drawable.flag_spain);
        View v=new View(c){
            final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
            protected void onDraw(Canvas canvas){
                float w=getWidth(),h=getHeight(),fw=Math.min(w*.52f,h*1.15f),fh=fw*.62f;
                if(!english){
                    float flagHeight=fw*84/120;
                    p.setColor(Color.WHITE);
                    canvas.drawBitmap(spainFlag,new Rect(4,22,124,106),
                        new RectF(w*.13f,(h-flagHeight)/2,w*.13f+fw,(h+flagHeight)/2),p);
                }else{
                    canvas.save();canvas.translate(w*.13f,(h-fh)/2);canvas.scale(fw/100,fh/62);
                    canvas.clipRect(0,0,100,62);
                    p.setColor(0xff012169);canvas.drawRect(0,0,100,62,p);
                    p.setColor(0xffffffff);p.setStrokeWidth(12);
                    canvas.drawLine(0,0,100,62,p);canvas.drawLine(100,0,0,62,p);
                    p.setColor(0xffc8102e);p.setStrokeWidth(5);
                    canvas.drawLine(0,0,100,62,p);canvas.drawLine(100,0,0,62,p);
                    p.setColor(0xffffffff);canvas.drawRect(39,0,61,62,p);canvas.drawRect(0,21,100,41,p);
                    p.setColor(0xffc8102e);canvas.drawRect(44,0,56,62,p);canvas.drawRect(0,26,100,36,p);
                    canvas.restore();
                }
                float x=w*.83f,y=h/2,r=Math.min(w*.085f,h*.12f);
                p.setColor(Rift.GOLD);p.setStyle(Paint.Style.STROKE);
                p.setStrokeWidth(Math.max(1.5f,h*.05f));
                p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
                Path chevron=new Path();chevron.moveTo(x-r,y-r*.45f);
                chevron.lineTo(x,y+r*.55f);chevron.lineTo(x+r,y-r*.45f);
                canvas.drawPath(chevron,p);p.setStyle(Paint.Style.FILL);
            }
        };
        v.setContentDescription(t("Idioma")+": "+(english?"English":"Español"));
        v.setOnClickListener(view->show(c,()->{v.invalidate();v.setContentDescription(t("Idioma")+": "+(english?"English":"Español"));click.run();}));
        return v;
    }
}
