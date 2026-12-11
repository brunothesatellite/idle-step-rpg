/* =========================================================================
   ui/scene.js — scène DOM : paper-doll du héros, ennemi, portail,
   parallaxe et mode. Lit l'état et met à jour le DOM ; ne mute jamais l'état.
   ========================================================================= */

import {
  heroLookLayers,
  heroLookSignature,
  heroAssetPath,
  hasTalismanHalo,
} from './hero-look.js';
import { createSpriteImage, assetUrl } from './sprites.js';

function clamp(value, min, max) {
  return Math.min(max, Math.max(min, value));
}

export function createScene({ els, config, reducedMotion = null }) {
  const palierLength = Number(config?.palierLength) || 100;
  const portalAtM = Number(config?.portalAtM) || 100;
  const revealFromM = Number(config?.revealFromM) || 60;

  let lastMode = null;
  let heroSignature = '';
  let lastEnemyIcon = '';
  let enemyImage = null;
  const heroLayers = new Map();

  function motionReduced() {
    return Boolean(reducedMotion && reducedMotion.matches);
  }

  function setParallax(progress) {
    if (!els.scene) return;
    // En mouvement réduit, le décor reste fixe (aucune parallaxe animée).
    const p = motionReduced() ? 0 : progress;
    els.scene.style.setProperty('--scroll', `${(-p * 26).toFixed(2)}px`);
    els.scene.style.setProperty('--scroll-far', `${(-p * 10).toFixed(2)}px`);
  }

  /* ------------------------------ héros ------------------------------- */

  function renderHero(state) {
    if (!els.hero) return;

    const layers = heroLookLayers(state);
    const signature = `${heroLookSignature(layers)}#${hasTalismanHalo(state) ? 1 : 0}`;
    if (signature === heroSignature) return;
    heroSignature = signature;

    // Conserve les <img> déjà décodées : recomposition uniquement quand
    // l'équipement change (cache par signature de couches).
    const fragment = document.createDocumentFragment();
    for (const layer of layers) {
      let node = heroLayers.get(layer);
      if (!node) {
        node = createSpriteImage(layer, { className: 'hero-layer' });
        heroLayers.set(layer, node);
      }
      fragment.appendChild(node);
    }

    if (hasTalismanHalo(state)) {
      const halo = document.createElement('span');
      halo.className = 'hero-halo';
      halo.setAttribute('aria-hidden', 'true');
      fragment.appendChild(halo);
    }

    els.hero.replaceChildren(fragment);
    els.hero.dataset.hasSprite = 'true';
  }

  /* ------------------------------ ennemi ------------------------------ */

  function ensureEnemyImage() {
    if (!els.enemy) return null;
    if (enemyImage && enemyImage.isConnected) return enemyImage;

    // Repli CSS conservé sous l'image : si le fichier manque, on garde une
    // silhouette lisible plutôt qu'un trou dans la scène.
    if (!els.enemy.querySelector('.enemy-body')) {
      const body = document.createElement('span');
      body.className = 'enemy-body';
      body.setAttribute('aria-hidden', 'true');
      els.enemy.prepend(body);
    }

    enemyImage = createSpriteImage('', {
      className: 'enemy-sprite',
      onError: () => {
        els.enemy?.classList.remove('has-sprite');
        if (enemyImage) enemyImage.hidden = true;
      },
    });
    enemyImage.addEventListener('load', () => {
      els.enemy?.classList.add('has-sprite');
      enemyImage.hidden = false;
    });
    els.enemy.appendChild(enemyImage);
    return enemyImage;
  }

  function renderEnemy(state, mode) {
    if (!els.enemy) return;
    const icon = String(state?.enemy?.icon ?? '');
    const boss = mode === 'boss';

    if (icon && icon !== lastEnemyIcon) {
      lastEnemyIcon = icon;
      const img = ensureEnemyImage();
      if (img) {
        img.hidden = false;
        img.src = assetUrl(icon);
        els.enemy.classList.remove('has-sprite');
      }
    }

    els.enemy.dataset.kind = boss ? 'boss' : 'normal';
    els.enemy.classList.toggle('is-boss', boss);
  }

  /* ------------------------------ rendu ------------------------------- */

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
      const enemyPos = clamp(heroPos + 24, 12, 88);
      els.enemy.style.left = `${enemyPos.toFixed(3)}%`;
    }

    renderHero(state);
    if (state.enemy) {
      if (els.enemyName) {
        const name = String(state.enemy.name ?? '');
        if (els.enemyName.textContent !== name) els.enemyName.textContent = name;
      }
      renderEnemy(state, mode);
    } else if (els.enemy) {
      els.enemy.classList.remove('has-sprite');
      lastEnemyIcon = '';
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
    heroSignature = '';
    lastEnemyIcon = '';
    if (els.scene) {
      els.scene.dataset.mode = 'walk';
      setParallax(0);
    }
    if (els.hero) {
      els.hero.style.left = '8%';
      els.hero.replaceChildren();
      delete els.hero.dataset.hasSprite;
    }
    heroLayers.clear();
    if (els.gateVisual) els.gateVisual.style.opacity = '0.16';
    if (els.enemy) {
      els.enemy.hidden = true;
      els.enemy.classList.remove('has-sprite');
      delete els.enemy.dataset.kind;
      if (enemyImage) enemyImage.remove();
      enemyImage = null;
    }
    if (els.enemyBar) els.enemyBar.hidden = true;
    if (els.heroBar) els.heroBar.hidden = true;
    if (els.enemyName) els.enemyName.textContent = '';
    document.body.classList.remove('is-frenzy');
  }

  /**
   * Précharge les couches du héros pour l'équipement courant. Appelé à
   * l'amorçage : évite un premier rendu incomplet si l'état est chargé.
   */
  function warm(state) {
    if (!state) return;
    for (const layer of heroLookLayers(state)) {
      if (!heroLayers.has(layer)) {
        heroLayers.set(layer, createSpriteImage(layer, { className: 'hero-layer' }));
      }
    }
  }

  return { render, reset, warm };
}
