const games = {
  league: {
    title: "League of Legends",
    desc: "Prepara la partida y sigue cada fase de la Selección de campeón.",
    list: [
      "Modos, posiciones, invitaciones y confirmación de partida.",
      "Preselección, vetos, elección y confirmación de campeones con turnos y favoritos.",
      "Chat durante la Selección de campeón e intercambios de posición, orden o campeón cuando estén disponibles.",
      "Runas, páginas editables, hechizos, aspectos y chromas disponibles.",
      "Swiftplay y Classic con sus opciones de sala. ARAM y ARAM Mayhem con reserva e intercambios.",
      "Avisos por fase y Dodge con confirmación. La demo permite saltar su penalización simulada."
    ]
  },
  valorant: {
    title: "VALORANT",
    desc: "Elige la cola, prepara tu equipo y personaliza tu colección.",
    list: [
      "Explora modos de núcleo, tiempo limitado, calentamiento y arcade según la disponibilidad del cliente.",
      "Invita amigos, inicia o cancela la búsqueda y consulta el estado de partida.",
      "Preselecciona y fija agentes disponibles. Consulta las elecciones de tus aliados y la cuenta atrás.",
      "Explora aspectos por arma y equipa variantes que poseas cuando el cliente lo permita.",
      "Recibe avisos de partida y vuelve a la cola actual con Jugar de nuevo."
    ]
  }
};
const shots = {
  league: [
    ["v084-es-start.png","Inicio y vinculación"],
    ["v084-es-league-lobby.png","Sala de League"],
    ["v084-es-league-modes.png","Menú de modos"],
    ["v084-es-league-ready.png","Confirmación de partida"],
    ["v084-es-league-draft-sequential.png","Selección de campeón"],
    ["v084-es-league-champions.png","Catálogo de campeones"],
    ["v084-es-league-runes.png","Páginas de runas"],
    ["v084-es-league-create-rune.png","Crear página"],
    ["v084-es-league-rune-editor.png","Editor de runas"]
  ],
  valorant: [
    ["v084-es-valorant-lobby.png","Sala de VALORANT"],
    ["v084-es-valorant-modes.png","Menú de modos"],
    ["v084-es-valorant-queue.png","Búsqueda"],
    ["v084-es-valorant-select.png","Elección de agente"],
    ["v084-es-valorant-collection.png","Colección"],
    ["v084-es-valorant-skins.png","Aspectos de armas"]
  ],
  windows: [
    ["v084-windows-es-connection.png","Conexión de Windows"],
    ["v084-windows-es-settings.png","Ajustes"],
    ["v084-windows-es-developer.png","Desarrollador"]
  ]
};
const t = text => window.siteLocale.t(text);
const asset = name => "assets/" + window.siteLocale.image(name);
const dialog = document.querySelector("#lightbox");
const slideOrder = { league: [1, 2, 4, 5, 6, 8, 3], valorant: [0, 1, 3, 4, 5, 2] };
const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)");
let slideGame = "league", slideIndex = 0, slideTimer, slideVisible = false;
let slidePaused = reducedMotion.matches;
const slideOpen = document.querySelector("#slide-open");
const slideImage = document.querySelector("#game-image");
const pauseButton = document.querySelector("#slide-pause");
let slideAnimations = [], outgoingImage;
const cachedSlides = new Map();
function preloadSlides() {
  currentSlides().forEach(([file]) => {
    if (!cachedSlides.has(file)) {
      const image = new Image();
      image.src = asset(file);
      cachedSlides.set(file, image);
    }
  });
}
function clearSlideAnimation() {
  slideAnimations.forEach(animation => animation.cancel());
  slideAnimations = [];
  outgoingImage?.remove();
  outgoingImage = null;
}
function currentSlides() {
  return slideOrder[slideGame].map(index => shots[slideGame][index]);
}
function renderSlide(animate = false) {
  const slides = currentSlides();
  const [file, label] = slides[slideIndex];
  const next = slides[(slideIndex + 1) % slides.length];
  clearSlideAnimation();
  const canAnimate = animate && !reducedMotion.matches && slideImage.complete && slideImage.naturalWidth;
  if (canAnimate) {
    outgoingImage = slideImage.cloneNode();
    outgoingImage.removeAttribute("id");
    outgoingImage.alt = "";
    outgoingImage.className = "slide-outgoing";
    outgoingImage.setAttribute("aria-hidden", "true");
    slideOpen.append(outgoingImage);
  }
  slideImage.src = asset(file);
  slideImage.alt = t(label);
  document.querySelector("#slide-next-image").src = asset(next[0]);
  document.querySelector("#slide-caption").textContent = t(label);
  document.querySelector("#slide-count").textContent = (slideIndex + 1) + " / " + slides.length;
  slideOpen.setAttribute("aria-label", t("Ampliar " + label));
  pauseButton.querySelector("span").textContent = t(slidePaused ? "Reproducir" : "Pausar");
  pauseButton.dataset.state = slidePaused ? "paused" : "playing";
  pauseButton.setAttribute("aria-label", t(slidePaused ? "Reanudar presentación" : "Pausar presentación"));
  pauseButton.setAttribute("aria-pressed", String(slidePaused));
  if (canAnimate) {
    const timing = {duration: 650, easing: "cubic-bezier(.22,.7,.2,1)"};
    const old = outgoingImage;
    slideAnimations = [
      old.animate([{opacity: 1, transform: "translateX(0)"}, {opacity: 0, transform: "translateX(-22px) scale(.98)"}], timing),
      slideImage.animate([{opacity: 0, transform: "translateX(22px) scale(.98)"}, {opacity: 1, transform: "translateX(0) scale(1)"}], timing)
    ];
    slideAnimations[0].finished.then(() => {
      old.remove();
      if (outgoingImage === old) outgoingImage = null;
    }).catch(() => {});
  }
}
function scheduleSlide() {
  clearInterval(slideTimer);
  if (!slidePaused && slideVisible && !document.hidden) {
    slideTimer = setInterval(() => changeSlide(1, false), 5000);
  }
}
function changeSlide(direction, restart = true) {
  const length = slideOrder[slideGame].length;
  slideIndex = (slideIndex + direction + length) % length;
  renderSlide(true);
  if (restart) scheduleSlide();
}
document.querySelector("#slide-prev").addEventListener("click", () => changeSlide(-1));
document.querySelector("#slide-next").addEventListener("click", () => changeSlide(1));
pauseButton.addEventListener("click", () => {
  slidePaused = !slidePaused;
  renderSlide();
  scheduleSlide();
});
slideOpen.addEventListener("click", () => {
  const [file, label] = currentSlides()[slideIndex];
  slidePaused = true;
  renderSlide();
  scheduleSlide();
  previewImage(slideOpen, file, label);
});
new IntersectionObserver(([entry]) => {
  slideVisible = entry.isIntersecting;
  scheduleSlide();
}).observe(document.querySelector(".game-preview"));
document.addEventListener("visibilitychange", scheduleSlide);
reducedMotion.addEventListener("change", event => {
  if (event.matches) slidePaused = true;
  renderSlide();
  scheduleSlide();
});
let opener;
function previewImage(button, file, label) {
  opener = button;
  const large = document.querySelector("#large-image");
  large.src = asset(file);
  large.alt = t(label);
  document.querySelector("#caption").textContent = t(label);
  dialog.showModal();
}
document.querySelectorAll("[data-preview]").forEach(button =>
  button.addEventListener("click", () => previewImage(button, button.dataset.preview, button.dataset.caption)));
function showGame(key) {
  const game = games[key];
  document.querySelectorAll("[data-game]").forEach(button => {
    const active = button.dataset.game === key;
    button.setAttribute("aria-selected", String(active));
    button.tabIndex = active ? 0 : -1;
  });
  document.querySelector("#game-panel").setAttribute("aria-labelledby", "tab-" + key);
  document.querySelector("#game-title").textContent = game.title;
  document.querySelector("#game-desc").textContent = t(game.desc);
  const list = document.querySelector("#game-list");
  list.replaceChildren(...game.list.map(text => {
    const li = document.createElement("li");
    li.textContent = t(text);
    return li;
  }));
  slideGame = key;
  slideIndex = 0;
  preloadSlides();
  renderSlide();
  scheduleSlide();
  document.querySelector(".text-link").onclick = () => showGallery(key);
}
let galleryGame = "league";
function showGallery(key) {
  galleryGame = key;
  document.querySelectorAll("[data-filter]").forEach(button =>
    button.setAttribute("aria-pressed", String(button.dataset.filter === key)));
  const gallery = document.querySelector("#gallery");
  gallery.replaceChildren(...shots[key].map(([file, label]) => {
    const button = document.createElement("button");
    const img = document.createElement("img");
    img.src = asset(file);
    img.alt = t(label);
    img.loading = "lazy";
    const caption = document.createElement("span");
    caption.textContent = t(label);
    button.append(img, caption);
    button.addEventListener("click", () => previewImage(button, file, label));
    return button;
  }));
}
document.querySelectorAll("[data-game]").forEach(button => {
  button.addEventListener("click", () => showGame(button.dataset.game));
  button.addEventListener("keydown", event => {
    if (!["ArrowLeft","ArrowRight","Home","End"].includes(event.key)) return;
    event.preventDefault();
    const key = event.key === "Home" ? "league" : event.key === "End" ? "valorant" :
      button.dataset.game === "league" ? "valorant" : "league";
    showGame(key);
    document.querySelector("#tab-" + key).focus();
  });
});
document.querySelectorAll("[data-filter]").forEach(button =>
  button.addEventListener("click", () => showGallery(button.dataset.filter)));
document.querySelector("#close").addEventListener("click", () => dialog.close());
dialog.addEventListener("click", event => { if (event.target === dialog) dialog.close(); });
dialog.addEventListener("close", () => opener?.focus());
showGame("league");
showGallery("league");
document.addEventListener("site-language-change", () => {
  showGame(slideGame);
  showGallery(galleryGame);
});
