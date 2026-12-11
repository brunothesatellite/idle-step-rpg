/* =========================================================================
   ui/audio.js — SFX WebAudio depuis les WAV réels de `assets/audio/`

   - Déverrouillage au premier geste (politique navigateur).
   - Décodage à la demande puis cache des buffers : rien n'est chargé avant
     le premier son joué.
   - Volumes séparés : master + gain SFX + gain par effet.
   - Mute conservé (`setEnabled`), repli silencieux si un fichier manque.
   ========================================================================= */

import { assetUrl } from './sprites.js';

const MASTER_VOLUME = 0.55;
const SFX_VOLUME = 0.85;

/** Alias d'API → fichier WAV (14 SFX disponibles dans le dépôt). */
const SOUND_FILES = Object.freeze({
  step: 'ui_tap',
  tap: 'ui_tap',
  ui_tap: 'ui_tap',
  hit: 'hit',
  hurt: 'hurt',
  crit: 'crit',
  gold: 'level',
  chest: 'chest',
  consume: 'consume',
  purchase: 'upgrade',
  upgrade: 'upgrade',
  boss: 'boss',
  victory: 'victory',
  defeat: 'defeat',
  portal: 'level',
  floor: 'level',
  level: 'level',
  frenzy: 'spell_fire',
  spell_fire: 'spell_fire',
  spell_ice: 'spell_ice',
  spell_bell: 'spell_bell',
  end: 'spell_bell',
  rest: 'consume',
});

/** Gain relatif par effet : évite que le gardien ou la victoire saturent. */
const SOUND_GAIN = Object.freeze({
  boss: 0.65,
  victory: 0.8,
  defeat: 0.8,
  crit: 0.9,
  spell_fire: 0.6,
  spell_ice: 0.6,
  spell_bell: 0.6,
});

export function createAudio() {
  let ctx = null;
  let enabled = true;
  let master = null;
  let sfxBus = null;
  const buffers = new Map();
  const pending = new Map();

  function ensureContext() {
    if (!enabled) return null;
    if (!ctx) {
      const AudioCtor = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtor) return null;
      try {
        ctx = new AudioCtor();
        master = ctx.createGain();
        master.gain.value = MASTER_VOLUME;
        sfxBus = ctx.createGain();
        sfxBus.gain.value = SFX_VOLUME;
        sfxBus.connect(master).connect(ctx.destination);
      } catch {
        ctx = null;
        return null;
      }
    }
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
    return ctx;
  }

  function fileFor(name) {
    return SOUND_FILES[name] || null;
  }

  async function loadBuffer(audio, file) {
    if (buffers.has(file)) return buffers.get(file);
    if (pending.has(file)) return pending.get(file);

    const task = (async () => {
      try {
        const response = await fetch(assetUrl(`audio/${file}.wav`));
        if (!response.ok) throw new Error(`HTTP ${response.status}`);
        const bytes = await response.arrayBuffer();
        const buffer = await audio.decodeAudioData(bytes);
        buffers.set(file, buffer);
        return buffer;
      } catch (error) {
        console.warn(`[lma] SFX introuvable : ${file}.wav`, error);
        return null;
      } finally {
        pending.delete(file);
      }
    })();

    pending.set(file, task);
    return task;
  }

  function playBuffer(buffer, name) {
    if (!ctx || !buffer) return;
    const gain = ctx.createGain();
    gain.gain.value = SOUND_GAIN[name] ?? 1;
    const source = ctx.createBufferSource();
    source.buffer = buffer;
    source.connect(gain).connect(sfxBus);
    source.start();
  }

  function play(name) {
    if (!enabled) return;
    const file = fileFor(name);
    if (!file) return;
    const audio = ensureContext();
    if (!audio) return;

    const cached = buffers.get(file);
    if (cached) {
      playBuffer(cached, name);
      return;
    }

    // Décodage à la demande : le premier clic peut arriver avant la fin du
    // fetch, les clics suivants utilisent le buffer en cache.
    loadBuffer(audio, file).then((buffer) => {
      if (buffer && enabled) playBuffer(buffer, name);
    });
  }

  function unlock() {
    ensureContext();
  }

  function setEnabled(value) {
    enabled = Boolean(value);
    if (enabled) ensureContext();
    if (master && ctx) {
      master.gain.setTargetAtTime(enabled ? MASTER_VOLUME : 0.0001, ctx.currentTime, 0.02);
    }
  }

  function isEnabled() {
    return enabled;
  }

  return { play, unlock, setEnabled, isEnabled };
}
