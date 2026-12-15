# PR `analyse-equilibrage` → `dev-android`

> Brouillon de préparation. **Aucune PR n'est créée.**

## Titre proposé

`Équilibrage 0.36-0.37.7 : gardiens, attrition, consommables, télémétrie et pause réelle`

## Résumé

La branche part de `dev-android` (musique Play fast-follow déjà mergée) et apporte :

- le **rééquilibrage des gardiens** (TTK 15-20 s, `hpPower^0,90`, ATQ ×1,65, pitié -5 %/-25 %, boss 500) ;
- le **soulagement de l'attrition bas niveau** (ATQ ×0,55 / PV ×0,60 sous le palier 50, gap de niveau 1,15 → 1,25, 3 veillées à 25 %, rations 25 %) ;
- des **consommables réellement utiles** (bombe 12 % PV max, potions d'assaut VIT/ATQ conditionnelles, berserk, parchemin critique, régénération) ;
- la **télémétrie de challenge** schéma 6 et les alertes d'équilibrage ;
- le **portail de farm compact** avec `ENGAGER ET AVANCER` / `ENGAGER (FARM)` / `CONTINUER LE FARM` ;
- une **pause réelle** (horloge de jeu) pour buffs et cooldowns de soin ; la ferveur reste en temps réel ;
- des **consommables unifiés** entre l'onglet Inventaire et le SAC, avec correction des timers figés après reprise ;
- le **camp bloqué pendant un combat de gardien** ;
- le filtre **NON IDENTIFIÉ** dans l'inventaire et le coffre de camp ;
- les correctifs UX (popups d'événement, toast d'export, noms d'objets).

## Version et sauvegarde

- `versionName` **0.37.7**, `versionCode` **105**.
- `SAVE_VERSION` **15** (migration automatique depuis la v13/v14 ; timers v13 conservés, timbres de ferveur v14 convertis en temps réel).
- Aucun changement d'`applicationId` ni de clé de signature.

## Validation

- `:app:testGithubDebugUnitTest` : **348 / 348**.
- `:app:lintGithubDebug` : OK.
- `:app:assembleGithubDebug`, `:app:assembleGithubRelease`, `:app:bundlePlayRelease` : OK.
- APK GitHub : **102** pistes `assets/music/`, **aucune** classe `com.google.android.play.core` dans les DEX.
- AAB Play : **102** pistes dans `soundtrack_pack/assets/music/`, **0** dans `base/assets/music/`, manifeste du pack en `fast-follow`.
- `check_encoding.py`, `check_constants.py` (110 / 127), `check_hero_items.py` (315/315), `check_docs.py` : OK.
- Validation AVD `MarcheTest` (SDK 35) :
  - migration réelle d'une sauvegarde v13 vers v15 (`game_state.pre_migration_v13.json`) et v14 vers v15 ;
  - pause : buffs et cooldowns de soin figés pendant 5 s, potion utilisable pendant la pause, reprise correcte ;
  - camp : toast « Impossible pendant un combat de gardien. », aucun camp ouvert ;
  - filtre : `NON IDENTIFIÉ` affiche 1 objet mystérieux, `NON ID.` visible à 1,8 de scale, ligne scrollable.

## Points de vigilance

- L'onglet **Inventaire** du dashboard ne stoppe pas la simulation (comportement existant) ; pour figer les timers, utiliser le bouton pause ou le SAC (overlay). Le SAC est conservé comme raccourci et partage désormais le même composant que l'onglet Inventaire > Consommables.
- Les combats normaux conservent le reset actuel du camp ; seul le gardien est bloqué.
- Le filtre `NON IDENTIFIÉ` ignore volontairement emplacement/ensemble/fusion pour ne pas révéler les propriétés cachées.
- La bombe de feu reste inchangée (rare borné à 12 %).

## Checklist avant ouverture

- [ ] Tests release et debug sur le Pixel 7a.
- [ ] Rapport d'équilibrage debug après quelques dizaines de combats normaux.
- [ ] Vérifier `normalHpLossPct` < 30 %, `normalTtk` < 4 s, rations > 0.
- [ ] Vérifier le portail de farm (3 choix) et le camp bloqué pendant un gardien.
- [ ] Vérifier le filtre `NON IDENTIFIÉ` dans l'inventaire et le coffre.
- [x] Mettre à jour les SHA APK/AAB dans `docs/release-notes-v0.37.7.md` après le build de release.
- [ ] Ouvrir la PR vers `dev-android` (pas de rebase, pas de force-push).

## État de préparation (14/12/2026)

- **Branche** : `analyse-equilibrage`, tête `7f841e2` (PR #9 incluse).
- **APK release** : `app-github-release.apk`, **131,5 Mo**, SHA-256 `C217E67BFBEAE363F6478EF1A5ADD2EAFA1DB6D115518E9784B2E1D0CE3DF521`.
- **APK debug** : `app-github-debug.apk`, **144,8 Mo**, SHA-256 `6D8EC3EBBC35EA5EA20B4812C02070606A9C7CBF61DD848977448FB4B27A27F3`.
- **AAB Play release** : `app-play-release.aab`, **110,4 Mo**, SHA-256 `1490F7B5C7769DCBF31483781CC7D30F3C1EEA1F6F1C12AB4532B6CBB325F6E1`.
- Release et debug installés sur le Pixel 7a (`36091JEHN02009`), sauvegardes conservées.
- **Rien n'est publié** : ni release GitHub, ni tag, ni envoi Play, ni PR vers `dev-android`.
