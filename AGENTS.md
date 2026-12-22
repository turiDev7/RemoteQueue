# Instrucciones de DraftLink

- No mantener el emulador Android en ejecución. Pedir permiso al usuario antes de iniciarlo cuando sea necesario y cerrarlo al terminar las pruebas.
- Iniciar el emulador en segundo plano con `-no-window`, `-no-audio` y `-WindowStyle Hidden`.
- Después de cada tarea con cambios en la app o el puente, compilar e instalar el APK Dev actualizado en el emulador conectado conservando sus datos. Verificar la instalación. Si no está conectado, pedir permiso antes de iniciarlo y cerrar el emulador iniciado al terminar las pruebas.

- Al iniciar cualquier chat nuevo dentro de este proyecto, lee primero AGENTS.md y PROJECT_STATE.md antes de planificar o modificar código. Es obligatorio.
- Al empezar una tarea ejecuta `scripts/dev-task.ps1 -Action Begin`. Al terminar y verificar los cambios ejecuta `scripts/dev-task.ps1 -Action Finish`. El script prepara y publica Dev por el canal privado, en un proceso oculto de una sola ejecución, y espera su resultado. «Publicar Dev» no significa crear una release pública en GitHub. Para publicar un avance durante una tarea ejecuta `scripts/dev-task.ps1 -Action Publish`. No mantengas un vigilante Dev abierto.
- Después de cada tarea con cambios que afecten a la app móvil, envía automáticamente la actualización Dev al último móvil vinculado por Wi-Fi. Al finalizar la publicación, comprueba que el servidor temporal de actualizaciones esté disponible y, si falta, inícialo oculto mediante `scripts/serve-dev-update.ps1`. No solicites al usuario que abra una terminal. Android puede requerir que acepte la instalación. Comprueba la descarga cuando sea posible y comunica si la instalación queda sin confirmar.
- Al terminar cada cambio solicitado por el usuario, distribuye inmediatamente la versión Dev privada al usuario y a su hermano en sus dispositivos vinculados. Aplica la regla a todos los cambios de desarrollo, no solo a cambios de la app móvil. Asegúrate de que en ambos dispositivos aparece la notificación habitual de actualización y comprueba cada destino por separado. Comunica cualquier descarga, instalación o notificación que no se haya podido confirmar. Si falta un vínculo, conserva la actualización privada y explica qué dispositivo necesita vincularse.
- No publiques releases públicas en GitHub ni conviertas una compilación Dev en release hasta que el usuario lo solicite expresamente. Las actualizaciones no publicadas se mantienen en el canal privado de Dev.
- Modifica solo las funciones y líneas necesarias. Conserva el resto del código y evita reescribir archivos enteros.
- Al terminar cada tarea, actualiza obligatoriamente PROJECT_STATE.md con los cambios, la verificación y lo que quede pendiente.
- Crea un commit por cada cambio realizado. Escribe los mensajes de commit en inglés.
- Después de cada tarea con cambios de código, crea los commits en este repositorio y súbelos al remoto `origin` de la app en GitHub. Comprueba el resultado del push y avisa si falla.

- En todos los chats y tareas de este proyecto, aplica cada cambio a la versión normal conectada y a la demo de cada juego afectado, tanto League como VALORANT. Incluye diseño, funciones, acciones, traducciones, temporizadores y correcciones de errores.
- Antes de terminar, revisa y verifica ambas versiones. Comparte la interfaz y la lógica cuando sea posible. La demo simula las acciones localmente y la versión conectada utiliza el cliente real. Las funciones exclusivas de una modalidad, como saltar una penalización simulada, conservan ese límite y se documentan si aplica. Consulta CONTRIBUTING.md.

## Terminología de los README

- Para la pantalla de League usa «Champ Select» en inglés y «Selección de campeón» en español. Evita «Selection» y «Selección» como etiquetas independientes.
- Para VALORANT usa «Agent Select» en inglés y «Elección de agente» en español.
