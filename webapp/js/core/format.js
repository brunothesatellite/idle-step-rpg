/** Formatage français des nombres, distances et durées (aucun DOM). */

const intFormatter = new Intl.NumberFormat('fr-FR');

export function formatInt(value) {
  const n = Number.isFinite(value) ? value : 0;
  return intFormatter.format(Math.floor(n));
}

export function formatDecimal(value, digits = 1) {
  const n = Number.isFinite(value) ? value : 0;
  return n.toFixed(digits).replace('.', ',');
}

/** Distance en mètres, entière au-delà de 10 m, décimal sinon. */
export function formatDistance(meters) {
  const n = Number.isFinite(meters) ? meters : 0;
  return Math.abs(n) < 10
    ? `${formatDecimal(n, 1)} m`
    : `${formatInt(Math.round(n))} m`;
}

export function formatDuration(ms) {
  const total = Math.max(0, Math.round((Number.isFinite(ms) ? ms : 0) / 1000));
  const m = Math.floor(total / 60);
  const s = total % 60;
  return m > 0 ? `${m} min ${String(s).padStart(2, '0')} s` : `${s} s`;
}

export function formatGold(value) {
  return `${formatInt(value)} or`;
}

export function formatMetersPerSecond(value) {
  return `${formatDecimal(value, 1)} m/s`;
}

export function clamp(value, min, max) {
  const n = Number.isFinite(value) ? value : min;
  return Math.min(max, Math.max(min, n));
}
