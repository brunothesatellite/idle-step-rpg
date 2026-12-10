/**
 * Chargement des 7 JSON de contenu exportés depuis le moteur Kotlin.
 * Cache module : un seul fetch par fichier et par session.
 *
 * Les JSON sont servis par HTTP (`python -m http.server`) ; l'ouverture en
 * `file://` ne fonctionne pas (comme pour tous les modules ES).
 */

export const DATA_FILES = Object.freeze({
  biomes: 'biomes.json',
  mobs: 'mobs.json',
  bosses: 'bosses.json',
  items: 'items.json',
  consumables: 'consumables.json',
  oaths: 'oaths.json',
  achievements: 'achievements.json',
});

let cache = null;
let pending = null;

function baseUrlOf(baseUrl) {
  if (baseUrl instanceof URL) return baseUrl;
  if (typeof baseUrl === 'string' && baseUrl.length > 0) {
    return new URL(baseUrl.endsWith('/') ? baseUrl : `${baseUrl}/`, import.meta.url);
  }
  return new URL('./', import.meta.url);
}

/** Validation légère : schéma commun + structures attendues par le moteur. */
export function validateData(data) {
  if (!data || typeof data !== 'object') {
    throw new Error('Données invalides : objet attendu');
  }

  for (const [key, file] of Object.entries(DATA_FILES)) {
    const part = data[key];
    if (!part || typeof part !== 'object') {
      throw new Error(`Données invalides : « ${key} » manquant (${file})`);
    }
    if (part.schemaVersion !== 1) {
      throw new Error(`Données invalides : ${file} schemaVersion ${part.schemaVersion} (attendu 1)`);
    }
  }

  if (!Array.isArray(data.mobs.creatures) || !data.mobs.pools) {
    throw new Error('mobs.json : creatures[] et pools requis');
  }
  if (!Array.isArray(data.bosses.guardians) || !data.bosses.pools) {
    throw new Error('bosses.json : guardians[] et pools requis');
  }
  if (!data.mobs.pools.crypts || !data.bosses.pools.crypts) {
    throw new Error('Le biome « crypts » doit fournir monstres et gardiens');
  }

  return data;
}

/**
 * Charge et valide les JSON.
 * @param {{ baseUrl?: string|URL, fetchImpl?: Function }} [options]
 */
export async function loadData({ baseUrl, fetchImpl } = {}) {
  if (cache) return cache;
  if (pending) return pending;

  const fetcher = fetchImpl || (typeof fetch === 'function' ? fetch : null);
  if (!fetcher) {
    throw new Error('loadData : fetch indisponible (utiliser un serveur HTTP)');
  }

  const base = baseUrlOf(baseUrl);

  pending = (async () => {
    const entries = await Promise.all(
      Object.entries(DATA_FILES).map(async ([key, file]) => {
        const response = await fetcher(new URL(file, base));
        if (!response || !response.ok) {
          throw new Error(`Échec du chargement de ${file} (${response?.status ?? 'réseau'})`);
        }
        return [key, await response.json()];
      }),
    );

    cache = validateData(Object.fromEntries(entries));
    return cache;
  })();

  try {
    return await pending;
  } finally {
    pending = null;
  }
}

export function resetDataCache() {
  cache = null;
  pending = null;
}
