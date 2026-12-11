/* =========================================================================
   ui/music.js — musique d'ambiance à la demande

   - Aucun chargement au boot : la première piste n'est demandée qu'après la
     première interaction utilisateur (clic/clavier).
   - Fondu d'entrée/sortie sur HTMLAudioElement, boucle par piste.
   - Sélection de 10 pistes OGG (dont crypts_1/2) copiées telles quelles.
     Ré-encodage Opus 64–96 kbps prévu en P4 (pas d'encodeur ici).
   ========================================================================= */

import { assetUrl } from './sprites.js';

const FAMILIES = Object.freeze({
  cryptes: ['crypts_1', 'crypts_2'],
  catacombes: ['catacombs_1', 'catacombs_2'],
  ossuaire: ['ossuaire_1'],
  tombes: ['tombes_royales_1'],
  cristal: ['cavernes_de_cristal_1'],
  marais: ['marais_putride_1'],
  glaces: ['glaciers_1'],
  braise: ['braise_eternelle_1'],
});

const DEFAULT_TRACKS = FAMILIES.cryptes;
const TARGET_VOLUME = 0.32;

function familyFor(biomeName) {
  const name = String(biomeName ?? '').toLocaleLowerCase('fr-FR');
  if (name.includes('crypte')) return FAMILIES.cryptes;
  if (name.includes('catacombe')) return FAMILIES.catacombes;
  if (name.includes('ossuaire')) return FAMILIES.ossuaire;
  if (name.includes('tombe')) return FAMILIES.tombes;
  if (name.includes('cristal') || name.includes('caverne')) return FAMILIES.cristal;
  if (name.includes('marais') || name.includes('vase')) return FAMILIES.marais;
  if (name.includes('glace') || name.includes('givre')) return FAMILIES.glaces;
  if (name.includes('braise') || name.includes('fournaise')) return FAMILIES.braise;
  return DEFAULT_TRACKS;
}

export function createMusic() {
  let el = null;
  let enabled = true;
  let started = false;
  let tracks = DEFAULT_TRACKS;
  let trackIndex = 0;
  let fadeTimer = 0;
  let targetVolume = TARGET_VOLUME;
  let loadedTrack = '';

  function ensureElement() {
    if (el) return el;
    el = new Audio();
    el.preload = 'none';
    el.loop = true;
    el.volume = 0;
    el.addEventListener('error', () => {
      console.warn('[lma] piste musicale indisponible', el?.currentSrc || '');
    });
    return el;
  }

  function clearFade() {
    if (fadeTimer) {
      window.clearInterval(fadeTimer);
      fadeTimer = 0;
    }
  }

  function fadeTo(volume, durationMs, onDone = null) {
    const audio = ensureElement();
    clearFade();
    const from = Number(audio.volume) || 0;
    const to = Math.max(0, Math.min(1, volume));
    const start = performance.now();
    const duration = Math.max(1, durationMs);

    fadeTimer = window.setInterval(() => {
      const t = Math.min(1, (performance.now() - start) / duration);
      audio.volume = Math.max(0, Math.min(1, from + (to - from) * t));
      if (t >= 1) {
        clearFade();
        if (onDone) onDone();
      }
    }, 50);
  }

  function currentTrack() {
    return tracks[trackIndex % tracks.length];
  }

  function playCurrent() {
    if (!enabled || !started) return;
    const audio = ensureElement();
    const track = currentTrack();
    const src = assetUrl(`music/${track}.ogg`);
    if (loadedTrack !== track) {
      loadedTrack = track;
      audio.src = src;
      audio.volume = 0;
    }
    const started_ = audio.play();
    if (started_ && typeof started_.catch === 'function') {
      started_.catch(() => {
        // Autoplay bloqué : la prochaine interaction retentera.
      });
    }
    fadeTo(targetVolume, 1500);
  }

  function start() {
    if (!enabled) return;
    const audio = ensureElement();
    if (!started) {
      started = true;
      playCurrent();
      return;
    }
    if (audio.paused) playCurrent();
  }

  function stop() {
    if (!el) return;
    fadeTo(0, 400, () => {
      el.pause();
    });
  }

  function setEnabled(value) {
    enabled = Boolean(value);
    if (!enabled) {
      stop();
      return;
    }
    if (started) start();
  }

  function setBiome(biomeName) {
    const next = familyFor(biomeName);
    if (next === tracks) return;
    tracks = next;
    trackIndex = 0;
    if (!started) return;
    const audio = ensureElement();
    fadeTo(0, 350, () => {
      audio.pause();
      playCurrent();
    });
  }

  function setPalier(palier) {
    if (!started) return;
    const index = Math.max(0, Math.floor(Number(palier) || 1) - 1) % tracks.length;
    if (index === trackIndex) return;
    trackIndex = index;
    const audio = ensureElement();
    fadeTo(0, 350, () => {
      audio.pause();
      playCurrent();
    });
  }

  function setVolume(value) {
    targetVolume = Math.max(0, Math.min(1, Number(value) || 0));
    if (el && !el.paused) fadeTo(targetVolume, 500);
  }

  function isEnabled() {
    return enabled;
  }

  return { start, stop, setEnabled, setBiome, setPalier, setVolume, isEnabled };
}
