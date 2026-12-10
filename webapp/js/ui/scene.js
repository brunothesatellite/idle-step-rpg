/* =========================================================================
   ui/scene.js — scène DOM : héros, ennemi, portail, parallaxe, mode
   Lit l'état et met à jour le DOM. Ne mute jamais l'état du moteur.
   ========================================================================= */

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value));
}

export function createScene({ els, config }) {
  const palierLength = Number(config?.palierLength) || 100;
  const portalAtM = Number(config?.portalAtM) || 100;
  const revealFromM = Number(config?.revealFromM) || 60;

  let lastMode = null;

  function setParallax(progress) {
    if (!els.scene) return;
    // Valeurs en pixels : évite les multiplications calc() fragiles.
    els.scene.style.setProperty('--scroll', `${(-progress * 26).toFixed(2)}px`);
    els.scene.style.setProperty('--scroll-far', `${(-progress * 10).toFixed(2)}px`);
  }

  function render(state) {
    if (!state || !els.scene) return;

    const distance = Math.max(0, Number(state.distance) || 0);
    const progress = clamp(distance / palierLength, 0, 1);
    setParallax(progress);

    // Le héros traverse la scène de gauche à droite, en gardant de la place
    // devant lui pour que l'ennemi puisse se dresser sur son chemin.
    const heroPos = 8 + 68 * progress;
    if (els.hero) {
      els.hero.style.left = `${heroPos.toFixed(3)}%`;
    }

    if (els.gateVisual) {
      const reveal = clamp((distance - revealFromM) / Math.max(1, portalAtM - revealFromM), 0, 1);
      const opacity = distance < revealFromM ? 0.16 : 0.16 + 0.74 * reveal;
      els.gateVisual.style.opacity = opacity.toFixed(3);
    }

    const mode = state.mode || 'walk';
    const inCombat = mode === 'fight' || mode === 'boss' || mode === 'recover';

    if (els.enemy) els.enemy.hidden = !inCombat;
    if (els.enemyBar) els.enemyBar.hidden = !inCombat;
    if (els.heroBar) els.heroBar.hidden = !inCombat;

    // L'ennemi se dresse DEVANT Kaelen, sur son chemin, pas à un emplacement
    // fixe : il est toujours un peu plus loin dans la direction de la marche.
    if (els.enemy && inCombat) {
      const enemyPos = clamp(heroPos + 18, 12, 88);
      els.enemy.style.left = `${enemyPos.toFixed(3)}%`;
    }

    if (state.enemy) {
      if (els.enemyName) {
        const name = String(state.enemy.name ?? '');
        if (els.enemyName.textContent !== name) els.enemyName.textContent = name;
      }
      if (els.enemy) els.enemy.dataset.kind = mode === 'boss' ? 'boss' : 'normal';
    }

    if (lastMode !== mode) {
      lastMode = mode;
      els.scene.dataset.mode = mode;
    }

    const frenzyActive = Boolean(state.frenzy && state.frenzy.active);
    if (document.body.classList.contains('is-frenzy') !== frenzyActive) {
      document.body.classList.toggle('is-frenzy', frenzyActive);
    }
  }

  function reset() {
    lastMode = 'walk';
    if (els.scene) {
      els.scene.dataset.mode = 'walk';
      setParallax(0);
    }
    if (els.hero) els.hero.style.left = '8%';
    if (els.gateVisual) els.gateVisual.style.opacity = '0.16';
    if (els.enemy) {
      els.enemy.hidden = true;
      delete els.enemy.dataset.kind;
    }
    if (els.enemyBar) els.enemyBar.hidden = true;
    if (els.heroBar) els.heroBar.hidden = true;
    if (els.enemyName) els.enemyName.textContent = '';
    document.body.classList.remove('is-frenzy');
  }

  return { render, reset };
}
