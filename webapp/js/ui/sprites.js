/* =========================================================================
   ui/sprites.js — aides DOM pour les images de jeu

   Règles : aucun innerHTML avec des données, images créées via DOM,
   `loading="lazy"` + `decoding="async"` pour monstres/icônes, repli fourni
   par l'appelant quand le fichier manque.
   ========================================================================= */

export const ASSET_ROOT = 'assets/';

/** `item/long_sword3.png` → `assets/item/long_sword3.png`. */
export function assetUrl(path) {
  const clean = String(path ?? '').replace(/^\/+/, '');
  if (!clean) return '';
  return `${ASSET_ROOT}${clean}`;
}

/**
 * Crée une <img> de sprite. `alt` reste vide : le texte utile est ailleurs
 * (nom de l'ennemi, libellé d'objet), le décor est purement décoratif.
 */
export function createSpriteImage(path, { className = '', alt = '', onError = null } = {}) {
  const img = document.createElement('img');
  img.className = className;
  img.alt = alt;
  img.loading = 'lazy';
  img.decoding = 'async';
  img.draggable = false;
  if (onError) {
    img.addEventListener('error', () => {
      onError(img);
    }, { once: true });
  }
  const url = assetUrl(path);
  if (url) img.src = url;
  return img;
}

/**
 * Remplit un nœud d'icône : image réelle si `path` existe, sinon glyphe.
 * Le glyphe reste dans le DOM, masqué, pour un repli instantané et sans
 * reflow supplémentaire.
 */
export function setIconNode(node, path, fallbackText) {
  if (!node) return;
  node.replaceChildren();

  const glyph = document.createElement('span');
  glyph.className = 'icon-fallback-glyph';
  glyph.textContent = String(fallbackText ?? '•');
  glyph.setAttribute('aria-hidden', 'true');

  if (!path) {
    node.appendChild(glyph);
    node.dataset.hasImage = 'false';
    return;
  }

  glyph.hidden = true;
  const img = createSpriteImage(path, {
    className: 'icon-image',
    onError: () => {
      img.remove();
      glyph.hidden = false;
      node.dataset.hasImage = 'false';
    },
  });
  node.dataset.hasImage = 'true';
  node.append(img, glyph);
}

/** Icône d'objet à partir de `item.icon` (`item/x.png`). */
export function setItemIcon(node, item, fallbackText) {
  setIconNode(node, item?.icon, fallbackText);
}
