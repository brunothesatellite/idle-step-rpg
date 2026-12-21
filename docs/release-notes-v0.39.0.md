# DungeonStep - La Marche des Âmes v0.39.0

> Auto-fusion étendue au coffre de camp et XP des serments alignée sur l'Autel et la Statue.

## Auto-fusion et coffre de camp

- **Auto-fusion étendue au coffre** : hors sets et légendaires, jusqu'à **8 fusions par passage**, l'auto-fusion puise désormais dans le **coffre de camp** les objets **identifiés, non verrouillés et sans set** nécessaires à un trio.
- **Transferts minimaux** : pour libérer de la place, elle déplace d'abord au coffre le **strict minimum** d'objets non protégés — jamais verrouillés, jamais communs, jamais la meilleure pièce d'inventaire pour leur emplacement ni un objet d'un groupe de fusion de plus de 3 pièces.
- **Restauration en fin de passage** : les objets déplacés par le passage sont remis en inventaire s'il reste de la place.
- **Plafond du coffre** : les envois automatiques s'arrêtent quand le coffre atteint **500 objets**.
- **Journal** : nouvelles lignes « Auto-fusion · … » (repris du coffre, déplacé(s) au coffre, restauré(s) en inventaire) et « … déplacé au coffre », **traduites en anglais** à l'affichage sans modifier le format brut du journal.

## Serments du jour — XP

- **XP d'un serment** : `max(flatReward(or de base, palier) ; 6 % de xpNext(niveau) ; XP d'un monstre normal du palier courant)`.
- **Plancher de début de partie** : l'ancienne XP égale à l'or reçu reste le plancher ; un serment vaut désormais environ **6 % du niveau courant**, soit **≈ 18 % par jour** pour les trois serments.
- **Journée parfaite** et récompenses en or/éclats inchangées.

## Documentation et règles

- **`docs/règles.md` et `docs/règles.html`** synchronisés : auto-fusion avec le coffre de camp (section Fusion) et nouvelle formule d'XP des serments (section Récompenses).
- **Guide complet, manuel et assets embarqués** mis à jour (auto-optimisation, fusion et coffre, serments) puis régénérés avec le badge **0.39.0**.
- **Spécifications** : `docs/spec-auto-optimisation.md`, `docs/plan-equilibrage-consommables.md` et `docs/README.md` alignés.

## Données et compatibilité

- **Sauvegarde v15 inchangée**, aucune migration ; télémétrie **schéma 8** inchangée.
- **Équilibrage** : seule l'XP des serments change ; gardiens, butin, consommables, auto-ration et modificateurs inchangés.
- **415 tests** unitaires (24 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.39.0.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.39.0.aab` pour Play.
- SHA-256 APK : F89AB075C7532AD2238E58047BA7E8203563BA6BF6D74B3B9383D8E5B816BB5C
- SHA-256 AAB : 89309287A8A842C1232D76D5BAF23E477CAF359D9AB5F7D60A8C1A3ED82BFC74
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **415 / 415** tests unitaires (24 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Contrôles PAD : pack `soundtrack_pack` **102** pistes, base **0**, `fast-follow` ; APK GitHub **102** pistes, aucune classe Play Core ; AAB Play sans `REQUEST_INSTALL_PACKAGES`.
- Signature release vérifiée (`CN=La Marche des Ames`).
- **APK GitHub release** : `La-Marche-des-Ames-v0.39.0.apk` — `versionCode 119`, `versionName 0.39.0`.
- **AAB Play** : `La-Marche-des-Ames-v0.39.0.aab`.

## English summary

v0.39.0 extends auto-fusion to the camp stash and aligns daily oath XP with the Altar and Statue. Auto-fusion (excluding sets and legendaries, up to 8 fusions per pass) now draws identified, unlocked, non-set items needed for a trio from the camp stash. To free inventory space it first moves the strict minimum of unprotected items to the stash (never locked, common, the best inventory piece for its slot, or an item from a fusion group larger than 3); items moved by the pass are restored to the inventory at the end if room frees up, and automatic sends stop when the stash reaches 500 items. Journal lines for auto-fusion and stash moves are translated into English without changing the raw journal format. Oath XP is now `max(flatReward(base gold, floor); 6% of xpNext(level); one normal monster XP at the current floor)`, keeping the legacy gold-based XP as an early-game floor: about 6% of the current level per oath, roughly 18% per day for three oaths. Rules, full guide, manual and specs are updated; save v15 and telemetry schema 8 are unchanged, and only oath XP changes in balance. 415/415 tests (24 suites), Android lint, encoding, constants and docs checks pass. SHA-256 APK : F89AB075C7532AD2238E58047BA7E8203563BA6BF6D74B3B9383D8E5B816BB5C. SHA-256 AAB : 89309287A8A842C1232D76D5BAF23E477CAF359D9AB5F7D60A8C1A3ED82BFC74.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
