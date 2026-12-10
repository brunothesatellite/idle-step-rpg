/* =========================================================================
   ui/audio.js — synthèse WebAudio minimale, déverrouillée au premier geste
   Aucun fichier audio, aucune dépendance. Volume bas et variations légères.
   ========================================================================= */

const MASTER_VOLUME = 0.035;

export function createAudio() {
  let ctx = null;
  let enabled = true;

  function ensureContext() {
    if (!enabled) return null;
    if (!ctx) {
      const AudioCtor = window.AudioContext || window.webkitAudioContext;
      if (!AudioCtor) return null;
      try {
        ctx = new AudioCtor();
      } catch {
        return null;
      }
    }
    if (ctx.state === 'suspended') {
      ctx.resume().catch(() => {});
    }
    return ctx;
  }

  function tone(freq, duration = 0.06, type = 'sine', volume = 1, delay = 0) {
    const audio = ensureContext();
    if (!audio) return;

    const start = audio.currentTime + delay;
    const osc = audio.createOscillator();
    const gain = audio.createGain();

    osc.type = type;
    osc.frequency.setValueAtTime(Math.max(20, freq), start);
    gain.gain.setValueAtTime(0.0001, start);
    gain.gain.exponentialRampToValueAtTime(
      Math.max(0.0002, MASTER_VOLUME * volume),
      start + 0.008,
    );
    gain.gain.exponentialRampToValueAtTime(0.0001, start + Math.max(0.02, duration));

    osc.connect(gain).connect(audio.destination);
    osc.start(start);
    osc.stop(start + Math.max(0.02, duration) + 0.02);
  }

  const sounds = Object.freeze({
    step() {
      tone(180 + Math.random() * 70, 0.05, 'sine', 1);
    },
    hit() {
      tone(110 + Math.random() * 45, 0.045, 'triangle', 0.7);
    },
    gold() {
      tone(520, 0.07, 'triangle', 0.9);
      tone(680, 0.08, 'triangle', 0.8, 0.07);
    },
    purchase() {
      tone(440, 0.08, 'triangle', 0.8);
      tone(560, 0.1, 'triangle', 0.75, 0.08);
    },
    boss() {
      tone(92, 0.22, 'sawtooth', 0.5);
      tone(64, 0.28, 'sawtooth', 0.4, 0.09);
    },
    victory() {
      tone(420, 0.09, 'triangle', 0.75);
      tone(560, 0.09, 'triangle', 0.7, 0.09);
      tone(700, 0.12, 'triangle', 0.65, 0.18);
    },
    defeat() {
      tone(150, 0.16, 'triangle', 0.6);
      tone(96, 0.22, 'triangle', 0.5, 0.12);
    },
    portal() {
      [300, 400, 520].forEach((freq, index) => {
        tone(freq, 0.14, 'sine', 0.65, index * 0.08);
      });
    },
    floor() {
      tone(330, 0.12, 'triangle', 0.65);
      tone(495, 0.16, 'triangle', 0.6, 0.1);
    },
    frenzy() {
      [330, 440, 660].forEach((freq, index) => {
        tone(freq, 0.16, 'sawtooth', 0.55, index * 0.1);
      });
    },
    end() {
      [262, 330, 392, 523].forEach((freq, index) => {
        tone(freq, 0.2, 'triangle', 0.55, index * 0.12);
      });
    },
  });

  function play(name) {
    if (!enabled) return;
    const fn = sounds[name];
    if (typeof fn === 'function') fn();
  }

  function unlock() {
    ensureContext();
  }

  function setEnabled(value) {
    enabled = Boolean(value);
    if (enabled) ensureContext();
  }

  function isEnabled() {
    return enabled;
  }

  return { play, unlock, setEnabled, isEnabled };
}
