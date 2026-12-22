# Journal des versions

## v0.41.1 - 22 décembre 2026
- **Popups de rencontre** : l'Autel de braise et la Statue du Serment affichent uniquement leurs gains (`+X XP`, `+15 ferveur, +1 éclat, +X XP`), sans part approximative du niveau, dans les popups et les messages de résolution FR/EN ; règles et guide alignés.
- **Reprise après absence** : le rapport d'absence s'affiche seul en premier ; les popups d'événements de marche en attente suivent un par un, du plus ancien au plus récent (compteur `eventSeq` et champs `seq` avec valeurs par défaut) ; résultat de rencontre immédiat après le choix, capsule ABSENCE retardée, splash de biome conservé.
- **Icône de l'Anneau des âmes** : icône pixel-art originale redessinée pour `item/i-slaying.png` et les cinq raretés, reprise dans le widget et la planche d'équipement ; `assets/CREDITS.md` mis à jour.
- **Documentation et dépôt** : favicons sur `privacy/index.html`, détail des appels réseau Garmin dans la politique de confidentialité, liens dans les pitchs, template d'issue Bug ; badges 0.41.1.
- **Inchangés** : règles de jeu, équilibrage, sauvegarde v16, télémétrie 9.
- **Tests** : **464 / 464** (26 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.41.0 - 21 décembre 2026
- **Écran de fin enrichi** : instantané figé `endingSnapshot` capturé une seule fois à la victoire du palier 500 (paper doll de Kaelen et équipement figé, dossier du héros, grande traversée, télémétrie et carnet de route, premier essai exact `bossFirstTryFloors`, serments détaillés, exploits, gardiens 481-500, butin & reliques, jalons, export HTML depuis l'instantané). Reste figé après CONTINUER SANS FIN.
- **Écrans de détail** : **Serments** plein écran (3 indicateurs, top 3, 24 serments par famille avec `× N`) et **Exploits** s'ouvrent au-dessus du bilan sans le fermer ; en rejeu, ils lisent la vue figée.
- **Rejeu** : section **Bilan de la Marche** dans Réglages si `endingSnapshot != null`, bouton **REVOIR L'ÉCRAN DE FIN** (Bilan figé · date, RETOUR AUX RÉGLAGES, export HTML) sans modifier la sauvegarde ; anciennes sauvegardes sans instantané rétroactif.
- **Reprise après absence** : combats actifs hors gardien final résolus sans consommer de pas ; gardien final 500 restauré au portail (même gardien, PV pleins, sans récompense ni défaite) ; résumé de victoire de gardien mis en file derrière rapport d'absence/journal ; Chasses et annexes annulées proprement en conservant les blessures ; rapports absence/gain détaillés (victimes, butin, rencontres, défaites).
- **Sauvegarde v16** : migration automatique v15 → v16 (nouveaux champs `endingSnapshot`, `oathsCompletedById` ; total historique conservé). **Télémétrie schéma 9** (`bossFirstTryFloors`).
- **Règles et documentation** : `docs/règles.md` et `docs/règles.html` mis à jour (absence, annexes, serments §11.5, exploits, écran de fin §14, sauvegarde v16) ; guide, manuel, captures AVD et `docs/telemetrie.md` alignés ; badges 0.41.0.
- **Correctif CI** : le butin hors ligne (`simulateAbsence`) est suivi par identifiant d'objet au lieu du nom, supprimant l'échec aléatoire de `offlineSimulationCarriesLootAndDefeatMetrics`.
- **Inchangés** : équilibrage, butin, prix, formules de fusion, gardiens, consommables.
- **Tests** : **454 / 454** (26 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.40.1 - 21 décembre 2026
- **Capsule SORTS** : elle n'est plus déclenchée au premier combat normal, de farm ou de Chasse ; elle n'est retenue que pour un **combat de gardien confirmé** (mode boss, `isBoss`, hors farm et hors Chasse), avec le combat lancé et figé puis reprise exacte à la validation.
- **Non-régression** : les autres capsules contextuelles et leur file ordonnée sont inchangées.
- **Documentation** : guide complet FR/EN et ADR `docs/adr/0002-capsules-contextuelles-interruptives.md` alignés ; badges 0.40.1.
- **Inchangés** : règles de jeu, équilibrage, valorisation du coffre, sauvegarde v15, télémétrie 8.
- **Tests** : **432 / 432** (25 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.40.0 - 21 décembre 2026
- **Valorisation manuelle du coffre de camp** : synthèse (objets, sets, hors set, fusions possibles, valeur de vente), badges `Fusionnable ×N`, nom d'ensemble, `VERROU`, `NON IDENTIFIÉ`, `Protégé`, tri partagé, filtre **Fusion** sur le pool Inventaire + Coffre et affichage par blocs de 30 avec `AFFICHER PLUS`.
- **Fusionner les doublons** : pool Inventaire + Coffre, hors ensembles/légendaires/verrouillés/équipés/non identifiés, tous les trios enchaînés sans quota de 8, meilleure pièce d'un groupe > 3 protégée ; résultat au coffre si les 3 pièces viennent du coffre, sinon en inventaire (24 objets max, déplacements temporaires restaurés) ; aperçu et journal groupé.
- **Vendre / démonter** : objets affichés du coffre, sets/verrouillés/non identifiés protégés ; à 24/24 éclats tout est vendu, sinon démontage maximisant les éclats réellement encaissés puis minimisant l'or sacrifié ; garde-fou `FUSIONNER D'ABORD` / `CONTINUER LA PURGE` ; aperçu et journal groupé.
- **Doublons de sets** : même ensemble + emplacement, toutes raretés et noms confondus ; meilleure pièce conservée parmi équipement + inventaire + coffre au score de build (départage score de tri puis id) ; fusion des trios de sets puis vente/démontage des doublons restants **du coffre uniquement**.
- **Fusion unitaire depuis la fiche** : pool Inventaire + Coffre (même emplacement, rareté, type bouclier, identifiés, non verrouillés, non équipés), déplacement temporaire puis restauration si inventaire plein. Emplacement équipé verrouillé : badge `VERROU` et bordure orangée.
- **Documentation** : `docs/règles.md` et `docs/règles.html` synchronisés ; `docs/spec-valorisation-coffre.md`, glossaire, guide, manuel et captures FR/EN ajoutés/mis à jour ; badges 0.40.0.
- **Inchangés** : formules de fusion, butin, prix, plafond d'éclats, équilibrage, sauvegarde v15, télémétrie 8.
- **Tests** : **431 / 431** (25 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.39.0 - 21 décembre 2026
- **Auto-fusion et coffre de camp** : hors sets et légendaires, jusqu'à **8 fusions par passage**, l'auto-fusion puise dans le coffre les objets identifiés, non verrouillés et sans set nécessaires à un trio ; elle déplace d'abord au coffre le strict minimum d'objets non protégés (jamais verrouillés, communs, ni la meilleure pièce d'inventaire pour leur emplacement ou d'un groupe de plus de 3 pièces), restaure en fin de passage les objets déplacés s'il reste de la place, et arrête les envois automatiques à **500 objets** dans le coffre.
- **Journal bilingue** : nouvelles entrées « Auto-fusion · … » (repris du coffre, déplacé(s) au coffre, restauré(s) en inventaire) et « … déplacé au coffre », traduites en anglais à l'affichage sans changer le format brut.
- **XP des serments** : `max(flatReward(or de base, palier) ; 6 % de xpNext(niveau) ; XP d'un monstre normal du palier courant)` ; l'ancienne XP égale à l'or reçu reste le plancher de début de partie (≈ 6 % du niveau par serment, ≈ 18 % par jour pour trois serments). Or, éclats et journée parfaite inchangés.
- **Documentation** : `docs/règles.md` et `docs/règles.html` synchronisés (fusion/coffre, XP des serments) ; guide, manuel, assets embarqués, `docs/spec-auto-optimisation.md`, `docs/plan-equilibrage-consommables.md` et `docs/README.md` alignés ; badges 0.39.0.
- **Inchangés** : autres règles et équilibrage, sauvegarde v15, télémétrie 8.
- **Tests** : **415 / 415** (24 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.38.1 - 20 décembre 2026
- **Capsules contextuelles interruptives (notes du veilleur)** : voile, interactions bloquées, pause d'interruption distincte de la pause joueur, file ordonnée ; validation par COMPRIS ou Retour puis reprise de l'action déclenchée. En-tête **NOTE DU VEILLEUR** / **WATCHER'S NOTE**.
- **Déclencheurs corrigés** : Portail à l'ouverture du portail, Sorts à l'entrée en combat hors Chasse, Pression prioritaire et modale hors farm (ou capsule en attente si le combat se termine), Fusion / Objet non identifié / Coffre en attente dans leur dialogue porteur, Chasse au lancement effectif, Absence après le rapport ou le journal, Coffre de camp à l'ouverture ou à l'envoi au dépôt, Camp à l'ouverture, Auto-optimisation à la deuxième ouverture de l'inventaire, Serments dans Stats.
- **Suivi par appareil** : une seule fois par mécanique et par partie active, stocké dans les préférences (hors sauvegarde exportée), réinitialisé par nouvelle partie, import ou première ouverture de la version corrigée ; le mode révision suspend les capsules en attente sans les marquer vues ni les supprimer.
- **Play** : `androidx.fragment:fragment` relevée de **1.1.0 à 1.8.9** côté flavor Play uniquement (tirée par Play Asset Delivery) ; l'APK GitHub reste inchangé.
- **Documentation** : guide, manuel, glossaire et captures FR/EN alignés sur les notes du veilleur interruptives ; ADR `docs/adr/0002-capsules-contextuelles-interruptives.md` ; inclut l'onboarding 8 écrans, le mode révision et les glyphes Pixelify Sans 2/5 de la 0.38.0.
- **Inchangés** : règles de jeu et équilibrage, sauvegarde v15, télémétrie 8.
- **Tests** : **403 / 403**, lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.38.0 - 20 décembre 2026
- **Onboarding en 8 écrans** : Vos pas font le chemin, Confort (texte NORMAL/GRAND, notifications), Source de pas (Garmin, Santé Connect, ou Configurer plus tard), Équiper et fusionner, Potions et consommables, Le gardien vous attend, Reprendre son souffle au camp, Le Codex garde tout ; indicateur « Étape n / 8 », Retour / Continuer, PASSER avec confirmation explicite, dernière action COMMENCER LA MARCHE.
- **Capsules contextuelles** : 12 notes du veilleur interruptives (voile, interactions bloquées, pause d'interruption, validation par COMPRIS ou Retour puis reprise de l'action), suivies une seule fois par mécanique et par partie active sur l'appareil (nouvelle partie, import ou première ouverture de la version corrigée réinitialisent le suivi, hors sauvegarde exportée), avec en-tête NOTE DU VEILLEUR et déclencheurs corrigés (Fusion, Objet non identifié, Portail, Sorts, Pression, Camp, Coffre de camp, Coffre en attente, Chasse, Auto-optimisation, Absence, Serments).
- **Joueurs existants** : invitation unique au lancement à revoir l'accueil (REVOIR L'ACCUEIL / PLUS TARD), puis **mode révision** dans Réglages → Aide → REVOIR L'ONBOARDING, avec bandeau RÉVISION · JEU EN PAUSE ; ne modifie pas la sauvegarde et ne réactive pas les capsules.
- **Police Pixelify Sans** : glyphes 2 et 5 redessinés (TTF Android, WOFF2 export HTML et web) ; police enregistrée via `tools/fix_pixelify_glyphs.py`.
- **Documentation** : guide, manuel, glossaire et captures FR/EN actualisés ; docs PAD fast-follow alignées sur le constat Play réel (pack relivré à chaque release, delta non garanti).
- **Dépendances Play** : `androidx.fragment:fragment` relevée de 1.1.0 à 1.8.9 côté flavor Play uniquement (tirée par Play Asset Delivery), pour supprimer l'avertissement Google Play sur un SDK Fragment obsolète ; l'APK GitHub reste inchangé.
- **Inchangés** : règles de jeu et équilibrage, sauvegarde v15, télémétrie 8.
- **Tests** : **400 / 400**, lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.37.17 - 19 décembre 2026
- **Camp** : le journal ouvert depuis le camp conserve le camp dessous au retour ; croix de fermeture à droite, lune à gauche, icône pixel de feu de camp ; accès plein écran à l'onglet **AMÉLIORER** par-dessus le camp.
- **Filtres de l'inventaire et du coffre** : puces sans défilement horizontal avec ellipse, emplacement et rareté basculables (second appui = TOUT), emplacement cumulable avec **NON IDENTIFIÉ** ; rareté, ensemble et fusion restent ignorés/désactivés dans ce mode. **PRENDRE LES OBJETS AFFICHÉS** suit les filtres actifs.
- **Fiche objet** : action **AU COFFRE** (`TO STASH`) déplacée dans les actions du bas, à côté de VENDRE, loin de la croix de fermeture.
- **Documentation et captures** : règles alignées (la pause cite l'écran **INVENTAIRE** comme overlay bloquant l'horloge de jeu) ; guide complet, manuel et captures FR/EN actualisés (camp, filtres, fiches, inventaire) ; badges de version 0.37.17.
- **Inchangés** : règles de jeu et équilibrage (gardiens, butin, consommables, auto-ration, modificateurs), sauvegarde v15, télémétrie 8.
- **Tests** : **399 / 399**, lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.37.16 - 19 décembre 2026
- **Inventaire plein écran à deux onglets** : l'onglet **Inventaire** du tableau de bord réunit **Équipement** et **Consommables** ; le bouton **Ouvrir en plein écran** (icône d'agrandissement) ouvre l'écran **INVENTAIRE** sur la section active. Le plein écran et l'onglet du tableau de bord partagent la section, le tri, les filtres et l'ouverture du coffre ; la position de défilement reste propre à chaque surface. L'onglet Équipement reprend les six emplacements, le butin, les filtres et le coffre de camp ; l'onglet Consommables reprend les soins, les buffs et les effets actifs.
- **Accès rapides** : le bouton **SAC** du HUD ouvre l'inventaire sur **Consommables** ; au camp, **INVENTAIRE** ouvre **Équipement** et **POTIONS** ouvre **Consommables**, par-dessus le camp jusqu'au retour.
- **Documentation et captures** : vocabulaire **Inventaire / Équipement / Sac** harmonisé FR/EN (`GLOSSARY.md`, guide complet, manuel, `docs/consommables.md`) ; captures FR/EN de l'inventaire et du plein écran Équipement/Consommables actualisées.
- **Inchangés** : règles et équilibrage (gardiens, butin, consommables, auto-ration, modificateurs), sauvegarde v15, télémétrie 8.
- **Tests** : **397 / 397**, lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.37.15 - 18 décembre 2026
- **Garde-fou scaling haut EHP (release)** : aux paliers 81-499, l'ATQ gardien reste plafonnée à ×1,40 jusqu'à un ratio d'EHP de **3,5**, puis reprend une pente douce jusqu'à ×2,0 à ratio 4,0. Paliers ≤80, zone normale (debug à ratio 1,81), boss final 500 et modificateurs inchangés.
- **Zone normale mesurée** : sur 8 graines × 5 000 pas, `optimise` garde 99,1 % de ses appels inchangés (max 3,84), `passif_auto_game` 100 % (max 3,47), `hyper` 95,3 % (max 4,98) ; la release réelle (ratio 3,81) passe de ×1,40 à ×1,77 d'ATQ gardien.
- **Simulateur** : option `--max-fusion-level` pour tester les fusions au-delà du niveau 5 (profil `hyper` fusion 8 : 99,1 % de victoires encore, à traiter par l'étape 2).
- **Inchangés** : verrouillage 0.37.14, auto-ration, butin/consommables, sauvegarde v15, télémétrie 8.
- **Tests** : 395 / 395, lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.

## v0.37.14 - 18 décembre 2026
- **Verrouillage des équipements** : un objet équipé verrouillé protège désormais son emplacement. « Équiper le meilleur » et l'auto-optimisation ne le remplacent plus ; ils continuent d'optimiser les autres emplacements.
- **Remplacement manuel** : choisir un autre objet pour un emplacement verrouillé demande une confirmation explicite (« Équiper quand même ») ; l'ancien objet retourne dans l'inventaire, toujours verrouillé. Le bouton « Équiper » d'un objet verrouillé dans l'inventaire est désactivé (il faut le déverrouiller).
- **Inchangés** : équilibrage des gardiens, butin, consommables, sauvegarde v15, télémétrie 8.
- **Tests** : 391 / 391, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.13 - 17 décembre 2026
- **Auto-ration au palier 81+** : le seuil passe de **40 % à 30 %** sous pression pleine (soin inchangé à 45 %, réduit à 33,75 % sous pression) ; la barre descend dans la zone critique avant de remonter vers ~64 % au lieu de ~74 %. Le soin sous pression à 27 % a été testé en simulation puis écarté (consommation en hausse).
- **Affixes critique / VIT bornés** : `0` reste `0`, courbes dédiées critique/VIT, plafond par pièce **23 critique / 100 % VIT** au butin, à la fusion et à la forge. Les objets existants sont nettoyés des affixes impossibles pour leur emplacement et plafonnés en migration idempotente (23 critique / 120 % VIT legacy), en conservant les caps effectifs des builds actuels.
- **Télémétrie schéma 8** : `autoHeal`, `autoRerolls`, `autoReserveGold`, blocages d'achat/reroll par réserve, et `consumablesDaysCovered` limité aux jours réellement suivis (`consumablesTracked`).
- **Validation simulée** : 120/120 runs finis, 24/24 séries ≤3 par profil, 0 déficit 7 j ; `optimise` 1,15-1,17 et `passif_auto_game` 1,26-1,36 consommables/tentative. Le profil manuel `normal` monte à 1,45-1,48 (report sur les potions manuelles), `hyper` à 1,28-1,31.
- **Inchangés** : bombe de feu, sauvegarde v15, gardiens (PV/TTK/pression/modificateurs), monstres normaux/élites, rations de base.
- **Tests** : 387 / 387, lint Android OK, encodage propre, constantes (110 / 138) et documents alignés.

## v0.37.12 - 16 décembre 2026
- **Chaînes de défaites et pression précoce** : rampe de pression et de puissance des gardiens **51 → 81** (paliers 1–80 plus progressifs, pleine pression au palier 81 ; palier 100 et boss final 500 inchangés) ; pitié **5 % → 7 % par défaite** (cap -25 % inchangé).
- **Consommation encadrée** : politiques du simulateur alignées (buff offensif conditionnel : `hyper` sur gardien à modificateur hors farm, `normal`/`optimise` sur `RÉGÉNÉRANT`/`BERSERK` seulement ; aucun buff ni élixir sur farm optionnel ; reroll des mauvais modificateurs sous réserve d'or). Sorties enrichies : histogramme 0/1/2, ventilation soin/élixir/buff, modificateurs, progression/farm, revenu brut et solde glissant 7 jours.
- **Validation simulée** : 120/120 runs finis, 8/8 partout, consommation médiane 0,50–1,23 par tentative, au moins un tiers des victoires à 0–1 consommable, séries de défaites ≤3 et aucune fenêtre de déficit 7 jours.
- **Inchangés** : PV/TTK/plancher 12 s, pression/ATQ/bursts/modificateurs, monstres normaux/élites, rations de base, bombe de feu, sauvegarde v15, télémétrie 7.
- **Tests** : 378 / 378, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.11 - 15 décembre 2026
- **Gardiens — plus de marge pour finir sans potion** : `BOSS_POWER_ATK_MAX` **1,50 → 1,40**, soit environ **−6,7 % d'ATQ de gardien** pour les builds au plafond (toutes les attaques et capacités), sans changer les PV, le TTK, la pression ni les modificateurs.
- Objectif : permettre occasionnellement des victoires **sans aucun consommable** sur les gardiens à modificateur favorable, tout en gardant les combats `RÉGÉNÉRANT` / `BLINDÉ` à potion.
- **Tests** : 358 / 358, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.10 - 15 décembre 2026
- **Événements rares — XP utile** :
  - **Statue du Serment** : XP = `max(ancienne valeur, 6 % de xpNext(niveau), 1 × XP d'un monstre normal au palier)` ;
  - **Autel de braise** : XP = `max(ancienne valeur, 12 % de xpNext(niveau), 2 × XP d'un monstre normal au palier)` ;
  - l'ancienne récompense reste un plancher pour préserver le début de partie ;
  - le texte de récompense du popup affiche désormais l'XP et la part approximative du niveau (`≈6 % du niveau`, `≈12 % du niveau`).
- **Exemple au palier 189, niveau 126** : statue ~114 700 XP (6 %), autel ~229 400 XP (12 %), contre 258 et 3 182 XP avant.
- **Tests** : 358 / 358, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.9 - 15 décembre 2026
- **Lot 1 — transparence de l'adaptation des gardiens** :
  - le portail du gardien affiche les **PV sans adaptation**, le **facteur d'adaptation**, le **DPS effectif** et le **TTK estimé** ;
  - la comparaison d'objets (sac, coffre, atelier) affiche le **TTK gardien estimé avant/après**, le delta d'**EHP**, les **effets réels après caps** et des alertes quand une statistique est déjà au cap (critique, VIT, dégâts gardiens, dégâts critiques, vol de vie, réduction) ;
  - la télémétrie passe au **schéma 7** : `baseStats` séparé de `stats` (buffs actifs), `bossDpsRatio`, `bossHpPower`, `bossAtkPower`, `bossBaseHp`, `bossEstimatedTtk`, `guardianDpsRatioAvg`, `guardianHpPowerAvg`, `guardianEffectiveDpsGainPct`, `bossRecentCount` ; le libellé des retries utilise le vrai dénominateur de gardiens récents.
- **Lot 2 — formule d'adaptation des PV gardien** :
  - courbe à deux pentes : `ratio^0,90` jusqu'au genou **2,0**, puis `2,0^0,90 × (ratio / 2,0)^0,60` au-delà ;
  - `BOSS_TARGET_TTK` **18 → 19,5 s** et plancher de TTK **12 s** pour les builds sur-stuffés ;
  - l'ATQ reste plafonnée à **×1,50** et le traitement `bossDamage × 0,5` est conservé ;
  - la référence des monstres normaux est inchangée ; le miroir simulateur est aligné.
- **Écran de butin du gardien (PR #11)** : récapitulatif bloquant après victoire (butin, consommables, gains, jalons, file de résumés), fermé par CONTINUER ou Retour.
- **Inchangés** : bombe de feu, pression 0.37.8, pitié, rations, butin, sauvegarde v15. Les monstres normaux ne sont pas affectés.
- **Tests** : **357 / 357**, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.8 - 14 décembre 2026
- **Équilibrage haut niveau, lot 1** : réduction de la létalité des gardiens pour faire baisser la consommation de potions, sans augmenter leurs PV ni leur durée de combat.
  - ATQ adaptative des gardiens : `BOSS_POWER_ATK_MAX` **1,65 → 1,50**.
  - Pression : palier 1 **+50 % → +40 % ATQ** (`1,50 → 1,40`) ; palier 2 **+25 % → +18 % ATQ** (`1,25 → 1,18`) ; ondes de choc **15/20 % → 13/18 %** des PV max ; capacité Pression **×1,8 → ×1,65**.
  - Potions manuelles sous pression : heal cut plafonné à **−40 %** au lieu de −50 % (potion de soin 18 % PV, élixir du veilleur 60 % au palier 2).
  - Modificateurs : **Blindé** PV ×1,30 → **×1,25** ; **Régénérant** PV ×1,15 → **×1,12** et régénération **0,8 → 0,5 % PV max/s**.
- **Inchangés** : bombe de feu, PV et TTK cibles des gardiens, pitié, rations, butin, sauvegarde v15.
- **Tests** : 348 / 348, lint Android OK, encodage propre, constantes et documents alignés.

## v0.37.7 - 14 décembre 2026
- **Pause réelle** : horloge de jeu logique (`gameClockMs`) pour les buffs de consommables et les cooldowns de soin (soin et élixir) ; ils gèlent pendant la pause, le camp, l'inventaire, les réglages, les overlays et l'arrière-plan. Les potions restent utilisables pendant la pause et démarrent sur l'horloge figée. La **ferveur** reste en **temps réel** et décroît même en pause ou application fermée, avec rattrapage au premier tick après reprise.
- **Absence simulée** : l'horloge de jeu avance avec le temps simulé, pas le temps réel. La ferveur, les coffres et le reset quotidien restent en temps réel.
- **Sauvegarde v15** : migration des timers v13 en conservant le temps restant et conversion des timbres de ferveur v14 (horloge de jeu → temps réel).
- **Consommables unifiés** : l'onglet Inventaire > Consommables et le SAC partagent le même composant ; le SAC reste un raccourci. Correction des timers et cooldowns qui restaient figés après reprise depuis l'onglet Inventaire (source d'horloge Compose mise à jour à chaque recomposition).
- **Camp et gardiens** : camp interdit pendant un combat de gardien, bouton grisé et message explicite ; aucun reset de combat, aucune récupération de PV du gardien.
- **Filtre non identifié** : nouvelle valeur `NON IDENTIFIÉ` dans la rangée de rareté (`NON ID.` dès 1,6 de scale), appliquée à l'inventaire et au coffre de camp. Les filtres emplacement/ensemble/fusion sont ignorés dans ce mode ; « PRENDRE LES OBJETS AFFICHÉS » ne prend que les non identifiés visibles.
- **Tests** : **348 / 348**, lint Android OK, encodage propre, documents alignés ; validation sur émulateur (pause, cooldowns, camp bloqué, filtre).

## v0.35.2 - 11 décembre 2026
- **Bande son en Play Asset Delivery** : les 102 pistes `.ogg` sont livrées par le module `:soundtrack_pack` (`install-time`), hors du module de base. Les APK GitHub restent autonomes via le source set `github`, sans changement de chemin d'asset ni de code Kotlin.
- **Mise à jour Play** : le pack est livré par Play ; constat réel (0.37.15 à 0.37.17) : chaque mise à jour réinvalide et relivre le pack, ~113 à 132 Mo téléchargés à chaque release même avec des pistes identiques ; le delta patching n'est pas garanti. Prévoir environ 2× la taille du pack d'espace libre pendant l'installation.
- **Aucun changement de gameplay**, de règle, d'équilibrage, d'interface ni de sauvegarde.
- **Interne** : `versionCode` 96 / `versionName` 0.35.2 (le code 95, testé en interne, est consommé) ; documentation PAD, garde-fou CI et statistiques alignés.
- **Tests** : **326 / 326**, lint Android OK, encodage propre.

## v0.35.1 - 11 décembre 2026
- **Veillée gratuite au camp** : de nouveau utilisable **deux fois par jour** (`FREE_REST_PER_DAY`), avec des libellés FR/EN corrigés en **+20 % PV · 2 fois par jour**.
- **Documentation de la fusion** : la fusion est explicitement **gratuite** (aucun éclat ni or, seuls les 3 objets sont consommés). Aucun changement de comportement.
- **Documentation** : règles, guide complet et spécifications alignés sur le code 0.35.0 ; notes Play recentrées depuis la 0.34.3 avec les entrées 0.35.0 et 0.34.5.
- **Interne** : `Balance.VERSION` aligné sur 0.35.0.
- **Tests** : **326 / 326**, lint Android OK, encodage propre.

## v0.35.0 - 10 décembre 2026
- **Palier réel de 1 000 pas** : le portail du gardien passe de 90 à **100 m**. Le palier contient désormais **9 combats normaux** (10 à 90 m, dont deux `hard`) puis le gardien ; le portail reste gratuit et ne consomme aucun pas.
- **Affichage cohérent** : la jauge de palier atteint 100 % au portail, le compteur affiche `100 / 100 m` et le faux « 10 m restants » disparaît.
- **Source unique** : `FLOOR_METERS` (dupliqué et mort) est supprimé du moteur et des simulateurs ; `GATE_METERS` de `Balance.Target` fait foi. Les trois simulateurs lisent désormais cette constante et l'option `--gate-meters` permet de rejouer l'ancien palier à 900 pas.
- **Équilibrage** : option A validée, la partie s'allonge d'environ **10 %** à budget de pas constant. Simulation 900 vs 1 000 sur 500 paliers : `+7,4 %` à `+12,7 %` de jours selon profil, `+10 %` à `+13 %` de combats normaux. Les profils prudents subissent moins de replis, le profil normal en subit davantage. Détail : `docs/analyse-progression-1000-pas.md`.
- **Correctif rencontre au passage de minuit** : une rencontre ouverte au reset quotidien laissait le mode `special` sans données et bloquait définitivement la marche, malgré la réserve de pas. Le reset repasse désormais en marche et saute le point déjà consommé ; les sauvegardes déjà bloquées sont réparées au chargement.
- **Documentation** : règles, équilibrage et plan d'équilibrage alignés sur 100 m ; les analyses 0.23 et 0.25 sont marquées historiques (900 pas).
- **Tests** : **326 / 326**, lint Android OK, encodage propre ; nouveau test « le portail exige 1 000 pas » (900 pas → 90 m, 1 000 pas → portail à 100 m).

## v0.34.5 - 10 décembre 2026
- **Guide complet, annexe des ensembles** : les **26 ensembles** (11 de base, 15 d'extension), leurs paliers et leurs bonus 2/4/6, générés au build depuis les sources du jeu en FR et EN.
- **Guide complet, annexe équipement** : la planche intégrée prend sa hauteur réelle, sans barre de défilement interne ni double scrollbar.
- **Noms de créatures** : **153 corrections FR** (hommes-poissons, araignées, hybrides) et **59 noms EN** rendus descriptifs (`Hydra 5` → **Five-Headed Hydra**, `Butterfly 1` → **Blue Butterfly**). Codex et guide FR/EN régénérés, 636 noms par langue.
- **Documentation** : plan de la webapp consigné dans `webapp/PLAN-WEBAPP.md`.
- **Tests** : **323 / 323**, lint Android OK, encodage propre, documents alignés (`tools/check_docs.py`).

## v0.34.4 - 9 décembre 2026
- **Bandeau de scène** : passage à une rangée à trois slots (boutons, statut, chips `SAC`/`COFFRE`). Les tags de statut sont centrés et contraints à la largeur libre, sans recouvrement en portrait comme en paysage.
- **Tags de statut** : centrage, deux à trois lignes autorisées, ellipse en dernier recours. Les chips ont un fond opaque et la barre du coffre passe à 40 dp en compact.
- **Bandeaux de gardien** : pleine largeur utile, deux lignes maximum ; suppression du plafond de 200 dp du bandeau compact paysage.
- **Documentation** : analyse et validation consignées dans `docs/rapport-UI-UX.md` (§4.7 et Correctif 4), 19 captures de validation.
- **Tests** : **323 / 323**, lint Android OK, encodage propre.

## v0.34.3 - 8 décembre 2026
- **Camp, plafond réel** : après le palier 101, les améliorations affichent de nouveau leur vrai plafond de **60** au lieu de rester bloquées à 30.
- **Pas vifs** : l'amélioration s'arrête au dernier niveau encore utile avant le plafond de VIT (4,00) et affiche **MAX VIT**. Les niveaux déjà achetés sont conservés.
- **Affichage** : les dix barres de progression des améliorations de camp sont proportionnelles au plafond réel, plus au niveau brut.
- **Cohérence** : achat manuel, auto-optimisation et serments utilisent le même plafond effectif.
- **Documentation** : propositions d'améliorations haut niveau consignées dans `docs/propositions-ameliorations-haut-niveau.md`.
- **Tests** : **323 / 323**, lint Android OK, encodage propre.

## v0.34.2 - 8 décembre 2026
- **Noms de créatures FR, suite** : 87 corrections supplémentaires (matières, zombies, élémentaires, rôles, hybrides anglais). Exemples : `Lave serpent` → **Serpent de lave**, `Zombi de ogre` → **Ogre zombie**, `Two à deux têtes ogre` → **Ogre à deux têtes**.
- **Guide complet** : Codex FR/EN régénéré, badges remis en **0.34.2** et noms alignés sur `strings.xml`.
- **Pipeline docs** : le guide est désormais régénéré via `generateFullGuide` au build, et `tools/check_docs.py` vérifie les noms et versions dans les deux workflows CI.
- **Tests** : **322 / 322**, lint Android OK, encodage propre.

## v0.34.1 - 8 décembre 2026
- **Noms de créatures FR** : 141 corrections dans `values-fr/strings.xml` (ordres adjectif/nom, accords, hybrides anglais/français, noms restés en anglais). Les noms longs sont raccourcis pour éviter les ellipses.
- **Combat localisé** : en français, la plaque ennemie et les dialogues de combat utilisent désormais les noms traduits, comme le Codex, au lieu des noms anglais bruts.
- **Lisibilité** : `Dragon bourbeux`, `Drakon bourbeux`, `Engeance`, `Corps de tourbe` et `Mage spriggan` remplacent les versions trop longues.
- **Tests** : **322 / 322**, lint Android OK, encodage propre.

## v0.34.0 - 8 décembre 2026
- **Gardiens 2.0** : pression à deux paliers (2/3 PV puis 50 % PV), auto-ration réduite d’un tiers sous pression (30 % PV), soins passifs verrouillés 3 s après capacité, ondes de choc télégraphiées (15 % puis 20 % PV max), phases du boss 100 (+15 % ATQ à 66 % et 33 %), scaling des PV/ATQ du gardien élargi à ×1,60 / ×1,80 pour l’arc 101, plafond des nouveaux objets et fusions. **Pression et caps de puissance montent progressivement du palier 1 au 51** ; variante 81/81 documentée pour plus tard.
- **Potions** : aucune limite de nombre, cooldown global de soin 3 s, élixir 15 s, buffs sans cooldown, heal cut passif sous pression mais soin manuel plafonné à -50 % (15 % PV au palier 2, 50 % pour l’élixir), bouton grisé immédiat et disque de recharge décroissant sur l’icône (soin effectif affiché).
- **Télémétrie** : pression palier 2, ondes de choc et dégâts des capacités de gardien dans le rapport.
- **Ergonomie des consommables** : suppression du bandeau conditionnel de cooldown/pression au-dessus des listes (le contenu ne se décale plus sous le doigt), soin effectif fondu dans la description à hauteur fixe (plus de ligne verte « SOIN 30 % → 30 % ») et toasts de succès supprimés (le toast système masquait les objets suivants).
- **Simulateur de progression** : module `combat_faithful.py` pour la pression Gardiens 2.0 (deux paliers, ondes, heal cut, heal lock, cooldowns de potions, phases 100/500, scaling de puissance des gardiens) ; `progression_sim_500.py` l’utilise et modélise aussi les systèmes d’extension (arcs +35 %, camp 60, objets 20→40, butin ×16, XP 1,045 après 100), avec rampes `--pressure-ramp-end` / `--power-ramp-end` et référence `--legacy-boss`.
- **Tests** : **322 / 322**, lint Android OK, encodage propre.

## v0.33.1 — 7 décembre 2026
- **Scène en flux** : HUD haut mesuré, zone de jeu pondérée, HUD bas ; la plaque du gardien n'est plus recouverte par le bandeau de boss ou par la chip du coffre.
- **Bandeau de gardien** : compact sur une ligne en paysage, centré entre les boutons et les chips, sans réduire la zone de jeu ; bandeau plein conservé en portrait ; modificateur plus dupliqué dans le nom.
- **Tests** : **307 / 307**, lint Android OK, encodage propre.

## v0.33.0 — 7 décembre 2026
- **Taille du texte** : échelle réétalonnée (Petit 1,15 · Normal 1,35 · Grand 1,6 · Maximal 2,0), plancher typographique de 6 sp, anciens réglages ramenés dans les nouvelles bornes.
- **Scène adaptative** : HUD en flux sans chevauchement, boutons de sort et plaques d'unité qui grandissent, mode compact au-delà de 1,8.
- **Onglets et grilles** : onglets Dashboard et Codex sur deux lignes avec ellipse, inventaire en deux colonnes au-delà de 1,6, équipement compact sur une ligne, filtres en rangée défilante.
- **Dialogues** : conteneur borné et défilant pour coffre, portail, événement spécial, chasse, mise à jour et carte de biome ; ordre des modificateurs corrigé dans les fiches d'objet.
- **Finitions** : encadré d'amélioration sur deux lignes, badge `MAX` de la VIT séparé de la valeur, compteurs de consommables insécables, récapitulatif d'absence sur deux lignes, widget 3×1 historique restauré.
- **Marchand de camp** : élixir du veilleur ajouté ; prix indexés sur l'or d'un monstre normal avec la base comme plancher.
- **Règles** : formule des achats du camp mise à jour dans `docs/règles.md` et `docs/règles.html`.
- **Tests** : **307 / 307**, lint Android OK, encodage propre.

## v0.32.0 — 5 décembre 2026
- **Filtres** : rareté, emplacement et ensemble partagés entre l'inventaire et le coffre de camp, tri par nom ou ensemble, compteurs et prise filtrée. Aucun champ texte, aucun clavier.
- **Coffre de camp** : nom complet de l'ensemble sous la rareté ; action adaptée aux objets affichés.
- **Codex des ensembles** : distinction possédé / trouvé puis absent (badge rouge barré) et compteurs de collection.
- **Cinq sets 101–500** : Mangrove, Marée noire, Prisme, Zénith et Éternité, avec bonus progressifs et nouvelles répartitions de drops.
- **Exploit** : « Maître des ensembles » passe à **26 sets**.

## v0.31.1 — 5 décembre 2026
- **Correctif de publication Play** : AAB reconstruit depuis la variante `play`, sans `REQUEST_INSTALL_PACKAGES`, avec `versionCode 83`. Aucun changement de gameplay.

## v0.31.0 — 5 décembre 2026
- **Trône des Âmes** : 71–100 en trois actes, 20 monstres (dont 8 échos des biomes précédents), Héraut du Trône au 80, Vice-roi déchu au 90, Asmodée au 100 ; Antée rejoint le pool du Trône.
- **Codex et exploits** : 438 créatures et 201 gardiens ; capstones « Toutes les créatures » et « Tous les gardiens » ajustés.
- **Règles, guide complet et manuel** : détail des trois actes, des échos, des capacités mélangées et du cap du 100.
- **Équilibrage** : budgets moyens des variantes quasi neutres, règles 81–90 et 91–100 en miroir, aucun bonus de puissance au 100.
- **Boss du 100** : Asmodée utilise le Verdict du Trône ; le combat change de phase (frappe, pression, rupture) sans gagner d'ATQ ni accélérer ses capacités.
- **Cartes de chapitre** : ouvertures d'acte 71/81/91, premières rencontres des gardiens 75/80/90/100, cap du 100 et transition vers le Chapitre II. Sobres, une seule fois par sauvegarde, sans formules ni roster, et la marche est suspendue pendant la lecture.
- **Ambiance par acte** : palettes, particules et musiques dédiées aux Marches, aux Échos et au Seuil ; effets de capacité colorés (Édit, Serment, Verdict).
- **Sprites** : Héraut du Trône et Vice-roi déchu retravaillés pour plus de contraste et de relief.

## v0.30.0
- **Paper doll par objet** : 315 sprites (63 silhouettes × 5 raretés), rendu dans la scène et le widget ; l'ancien rendu reste disponible derrière `USE_LEGACY_PAPER_DOLL`.
- **Équipement manuel** : les slots équipés à la main ne sont plus remplacés par l'auto-optimisation ; « Équiper le meilleur » et la réactivation reprennent tous les slots.
- **Sauvegarde fiable** : sauvegarde immédiate sur tout changement d'équipement, empreinte stats/identité, widget redessiné seulement si le visuel change.
- **Robustesse** : couche transparente si un sprite manque, repli pantalon, doublons de slot normalisés, PNG de widget périmé ignoré.
- **Guide complet** : 48 biomes, 120 exploits, 24 serments, annexe équipement.
- **Rencontres dynamiques** : XP d'autel, coût/XP de la statue, mise/gain du coffre et journaux alignés sur les valeurs réelles.
- **Codex** : les quatre méga-bosses 100/200/300/400 (Antée, Géryon, Tiamat, Lom Lobon) intégrés ; capstone « Tous les gardiens » à 199.
- **Progression** : titres de rang après le palier 100 avec les biomes d'extension ; « Légende des Âmes » reste le titre du palier 100 et du boss final 500.
- **Correctifs** : Mère des Abysses récurrente, L'Âme Première réservée au 500, plafonds de butin ×16 et forge 20 → 40 documentés.
- **Nettoyage** : rampe 81-500, champs `floor100` → `finalBoss`, palettes de feu cycliques après 100, constantes mortes supprimées.
- **Tests** : **297 / 297**, lint OK, couverture paper doll **315 / 315**.

## v0.29.1
- **Objets 1→500** : suppression de la frontière 101 et des plafonds ×6/×12 ; courbe unique plafonnée ×16. Paliers 1–200 inchangés, objets 500 renforcés.
- **Prix** : prix marchand indexé sur la puissance de l’objet et l’or des monstres ; valeur de vente cohérente et affichée dans les fiches.
- **Amélioration** : niveaux continus 20 → 40, sans saut au palier 101.
- **Pari** : mise indexée sur l’or d’un monstre normal, gain = 3 × mise, chance 45 %.
- **Correctif** : la popup de l’autel affiche l’XP scalée au lieu de 180 XP fixes.
- **Règles** : rencontres spéciales et autres événements de marche documentés.
- **Tests** : **282 / 282**, lint OK.

## v0.29.0
- **Exploits** : 120 hauts faits cosmétiques, 6 catégories, 12 grands objectifs et 6 secrets ; carte « derniers exploits », popup filtrable avec critères, progression et dates, toast et journal.
- **Backfill** : les exploits déjà remplis sur une sauvegarde existante sont débloqués avec la mention « acquis avant le suivi ».
- **Serments du jour** : 24 définitions dans 8 familles, 3 serments tirés par jour, familles distinctes, anti-répétition, cibles adaptées au palier et rencontre garantie.
- **Écran de fin** : carte EXPLOITS avec total, catégories, capstones et liste des exploits débloqués ; export HTML complet.
- **Performance** : pause du jeu et instantané figé dans la popup des exploits ; journal optimisé.
- **Correctif interface** : les clics ne traversent plus les popups Exploits, Codex, Onboarding et les transitions de biome.
- **Interface** : icônes pixel-art des catégories, manuel FR/EN et spécifications mis à jour.
- **Taille du texte** : « Très grand » par défaut sur une nouvelle installation ; les réglages existants sont conservés.
- **Récompenses scalées** : or des coffres, XP de l'autel, statue, paris, marchand errant, or des serments et des annexes suivent le palier ; plafonds d'éclats et de rations inchangés.
- **Sauvegarde v13** : migration automatique depuis la v12, y compris les serments du jour en cours.
- **Tests** : **281 / 281**, lint OK.

## v0.28.2
- **Portail du gardien** : la régénération des PV est coupée tant que le portail est ouvert ; attendre devant le gardien ne soigne plus. Le camp, les rations et les potions restent les moyens de récupérer.
- **Fusions** : le nom des objets fusionnés affiche désormais un rang (`Fusion I`, `Fusion II`, `Fusion III`…) au lieu d'empiler « fusionné ». Au-delà de X, le rang s'affiche `Fusion ×N`.
- **Anciennes sauvegardes** : les noms `X fusionné fusionné…` sont normalisés au chargement ; le Codex ne conserve plus ces suffixes.
- **Manuel** : fusion et portail précisés en FR/EN.
- **Tests** : **244 / 244**, lint OK.

## v0.28.1
- **Touche Retour** : nouvelle pile de navigation `Route`/`NavState` ; Retour ferme toujours l'écran visible, sans rouvrir d'ancien écran ni boucler entre le portail et le camp.
- **Réglages et Garmin** : Retour depuis Garmin ferme aussi les réglages ; le portail du gardien demande une confirmation avant de quitter.
- **Garmin** : `totalSteps: null` accepté ; un jour incomplet n'invalide plus les autres jours, et le décodage se fait jour par jour.
- **Journal de synchro** : horodatage ISO et détail HTTP multiligne ; le premier journal multiligne n'est plus découpé à tort.
- **Outillage** : agent et commande `/release` documentés dans `.opencode/`.
- **Tests** : **239 / 239**, lint OK.

## v0.28.0
- **SORTS DE GARDIEN** : Givre, Brasier et Châtiment, disponibles uniquement pendant un combat de gardien.
- **Givre** : gèle 4 s, badge et compteur sur le gardien, son de glace.
- **Brasier** : 20 % des PV max, flash/braises et son de feu.
- **Châtiment** : mort instantanée, éclair, crâne, tremblement et vibration, son de glas ; interdit sur les paliers jalons et le boss final.
- **Bouton SORTS flottant** : un seul bouton compact pendant les combats de gardien, au-dessus du HUD, sans déplacer les unités ni le HUD ; il ouvre un panneau de trois icônes.
- **Châtiment sans butin** : progression conservée, mais aucun objet, éclat ou ration de gardien.
- **Sauvegarde v12**.
- **Tests** : **215 / 215**, lint OK.

## v0.27.3
- **Garmin** : les réponses illisibles indiquent désormais HTTP, type de contenu, taille, forme JSON/HTML et début du corps ; les erreurs réseau distinguent DNS, timeout, TLS et connexion refusée.
- **Garmin** : backoff réseau progressif (60 s → 15 min) et échecs de reprise désormais journalisés.
- **Fusion automatique** : les pièces d'ensemble ne bloquent plus les triplés non-set ; gants et boucliers ne sont jamais mélangés ; la fusion passe avant l'auto-vente ; limite portée à 8 fusions par passage.
- **Tests** : **211 / 211**, lint OK.

## v0.27.2
- **Portail du gardien** : portrait du gardien ajouté à l'écran d'engagement.
- **Atelier d'amélioration** : espace réservé au résultat ; la table et les boutons ne descendent plus après une amélioration.
- **Touche Back** : l'écran de reprise peut être passé, et le portail du gardien affiche un rappel des choix au lieu de laisser l'application sans réponse.
- **Tests** : **208 / 208**, lint OK.

## v0.27.1
- **Reforge** : la flèche affiche désormais l'ancien effet puis le nouveau, au lieu de répéter le nouvel effet.
- **Démontage** : message explicite quand les éclats sont au maximum ; le toast ne dit plus « objet verrouillé » et le dialogue du coffre se ferme correctement.
- **Talismans** : icônes de bijoux et potions recentrées dans leur tuile (objets décalés dans un quadrant DCSS).
- **Tests** : **208 / 208**, lint OK.

## v0.27.0
- **9 boucliers** ajoutés au slot Mains : 3 rondaches, 3 boucliers et 3 pavois, avec icônes et couches de paper doll DCSS.
- **Paper doll corrigé** : plus de bouclier dessiné avec des gants ; la couche dépend du bouclier réellement équipé (scène, widget et sauvegarde).
- **Butin** : boucliers dédiés, 10 % des drops, par bandes de paliers ; ils peuvent porter un ensemble et des effets.
- **Auto-optimisation** : les boucliers sont ignorés et un bouclier équipé manuellement est conservé.
- **Fusion** : impossible de mélanger gants et boucliers.
- **Guide** : paper doll et tables de butin mis à jour (FR/EN).
- **Tests** : **206 / 206**, lint OK.

## v0.26.1
- **Bestiaire sans doublons** : plus aucune créature n'est à la fois monstre et gardien. 22 monstres reçoivent une variante distincte (nom + sprite recoloré), par exemple **Balrug déchu** (`balrug_fallen`) face au gardien **Balrug**.
- **Gardiens de jalon** : **Seigneur de la Forge** et **Mère des Abysses** ont leur propre illustration, ce qui supprime aussi deux identifiants partagés dans le Codex.
- **Migration v11** : les compteurs et premières rencontres des anciens identifiants sont reportés sur les variantes.
- **Test d'invariant** : aucun nom, sprite ni identifiant partagé entre monstres et gardiens (**198 / 198**).
- **Codex** : défilement du bestiaire fluide (pause pendant la consultation, cache de sprites, items recyclés).

## v0.26.0
- **Extension 500** : le donjon passe à **500 paliers** et **48 biomes** — 8 historiques (1-100) + 40 nouveaux (101-500), 430 créatures et 195 gardiens. Méga boss aux paliers 100/200/300/400, **L'Âme Première au 500** avec l'écran de fin.
- **Courbe d'extension** : +35 % ATQ/PV et +5 % VIT par arc de 100 paliers, camp max 60, butin max 12, items max 40, XP 1,045 après le niveau 100. La rampe de fin de jeu s'étend de 1,15 au palier 81 à 1,35 au palier 500.
- **Annexes** : 8 fosses optionnelles de 5 combats, accessibles au camp aux paliers 100/200/300/400.
- **Chasse** : une **proie errante quotidienne** parmi 20 créatures hors biome.
- **Contenu** : 40 jeux de décors, 40 palettes, 96 pistes musicales, règles et phrases d'ambiance FR/EN.
- **Codex** : 48 biomes, 430 créatures, 195 gardiens ; annexe du guide régénérée.
- **Sauvegarde v10** : annexes, proie errante, progression conservée.
- **Fin** : halo doré et aperçu debug déplacés au palier 500.
- **Tests** : **197 / 197**, lint OK.

## v0.25.3
- **Réglages** : « Ouvrir les coffres automatiquement » et « Soins automatiques » sont désormais **grisés et non cliquables** quand « Optimisation automatique » est désactivée, avec la mention « Nécessite l'optimisation automatique. ».
- **Chapitre de biome** : une carte plein écran (nom, phrase d'ambiance, règle, progression x/8) s'affiche à la nouvelle partie, à l'import et à chaque changement de biome. La marche reste suspendue jusqu'à **COMMENCER** (premier biome) ou **CONTINUER**, ou Retour ; **pas de fermeture automatique**. Chime discret à l'ouverture, tap à la fermeture.
- **Manuels** : nouveau **manuel du joueur** sans spoil (FR/EN) pour GitHub Pages, le README et l'APK, avec prologue lore, boucle quotidienne, décisions, sauvegarde et dépannage. L'ancien manuel complet devient un **Guide complet (spoilers)** public mais non indexé, accessible uniquement depuis le README ; les captures de biome quittent le manuel joueur.
- **Annexe Codex** : le Guide complet se termine par le **Codex entier débloqué** — 110 créatures et 35 gardiens classés par biome, avec leur sprite d'origine et les gardiens de jalon, généré depuis les mêmes sources que le jeu.
- **Manuel FR/EN** : précise que ces deux options sont des sous-options de l'optimisation automatique et décrit la carte de chapitre.
- **Tests** : **189 / 189**, lint OK.

## v0.25.2
- **Chasse** : depuis le Codex, une créature encore inconnue d'un biome débloqué peut être **traquée** (`TRAQUER`). Combat réel hors progression : niveau recalé sur le palier courant, biome et tier d'origine, aucune élite.
- **Risque réel** : les dégâts sont **conservés**. En cas de défaite, les PV descendent au seuil de défaite normal (60 %), sans jamais dépasser les PV d'entrée ; **aucun recul, aucune ténacité, aucune XP**. Abandon ou passage en arrière-plan : les blessures déjà subies restent.
- **Récompense unique** : la victoire ajoute la créature au bestiaire (`firstSeen` source `chasse`) sans butin, XP, or ni progression de palier. La Chasse ne pollue ni la télémétrie ni les compteurs de farm.
- **Tirage des monstres** : retour à un tirage **uniforme avec remise**, y compris en farm. Les gardiens restent inchangés. La Chasse devient le filet de sécurité pour les entrées manquantes, sans pity.
- **Scène** : parallaxe du couloir quand Kaelen marche (mur, arches, sol, props) et léger balancement latéral du héros. Props du premier plan et statues opaques (fini l'effet fantôme). Le décor se fige hors marche, en pause, en combat et avec le mouvement réduit.
- **Combat de gardien** : la porte du biome reste visible derrière le gardien pendant l'affrontement ; le sprite statique du gardien est masqué pour éviter le doublon.
- **Codex** : bouton `TRAQUER` sur les fiches inconnues, confirmation avec PV actuels, bandeau `CHASSE`, dialogue de résultat avec PV restants et retour au Codex. Le Codex reste complétable même après avoir quitté un biome.
- **Absence** : une Chasse en cours est annulée avant la simulation d'absence ; les pas ne sont jamais bloqués.
- **Manuel FR/EN** : section « Chasse » ajoutée.
- **Tests** : **189 / 189** (6 nouveaux tests Chasse).

## v0.25.1
- **Bestiaire / Codex** : le combat de **80 m** est désormais `hard` (le portail reste à 90 m). Les **34 monstres coriaces** des 8 biomes redeviennent accessibles et le Codex peut être complété. Un monstre homonyme d'un gardien déjà vaincu est compté comme découvert, et le tirage privilégie les monstres encore inconnus du biome.
- **Analyse 0.25.1** : rapport de progression régénéré avec le tier `hard` à 80 m et les seuils de tier alignés sur le jeu (`easy` < 50 m, `mid` 50–79 m, `hard` ≥ 80 m).
- **Résumé d'absence** : la simulation s'arrête désormais dès le **portail du gardien**, même s'il reste du budget. Le résumé affiche **PORTAIL** au lieu de « Paliers / Gardiens » quand aucun gardien n'a été combattu, avec la mention « Portail du gardien en attente - engagez-le à votre retour ».
- **Manuel FR/EN** : section « Résumé d'absence » mise à jour ; les compteurs Paliers/Gardiens ne peuvent être non nuls que si un combat de gardien était déjà engagé à la fermeture.
- **Tests** : **183 / 183**, lint OK.

## v0.25.0
- **Optimisation automatique désactivée par défaut** : elle reste disponible dans Réglages → Inventaire, avec les coffres et soins automatiques.
- **Gardien final mémorable** : au palier 100, L’Âme Première adapte ses PV au DPS du héros pour viser **20–30 s** de combat, avec trois phases à 66 % et 33 % (ATQ +8 % puis +12 %, capacités plus rapides). Les multiplicateurs finaux sont maintenant réellement appliqués.
- **Économie** : relance du modificateur de gardien au portail (une fois par gardien, coût en or), marchand de camp (potions, écorce, force, élixir) et respec du camp (remboursement de 70 %).
- **Camp** : le marchand est replié par défaut et la carte est plafonnée en hauteur ; la tente et le feu restent visibles.
- **Onboarding** : la page 1 précise que le héros avance seul, mais que les grandes décisions (équiper, forger, camper, oser le gardien) restent au joueur. L’auto-optimisation est présentée comme une option, pas une obligation.
- **Manuel FR/EN** : la même nuance est ajoutée dans « Découvrir le jeu ».
- **Manuel — durée de vie** : les estimations sont remplacées par les résultats de la simulation 0.25.0 (5 profils × 3 rythmes, paliers 1 → 101). Les tableaux « Durée de vie estimée » et « Compléter une collection » deviennent des cartes sur téléphone, sans scroll horizontal.
- **Langue de secours** : l’anglais devient la langue par défaut des ressources (`values/`) ; le français passe dans `values-fr/`. Appareil FR → FR, EN → EN, toute autre langue → EN. Le manuel et les formats de date/nombre suivent la même règle.
- **Test appareil** : gardien final vaincu en **30,4 s**, phase 2 atteinte, écran de fin déclenché.
- **Analyse complète** : 5 profils × 3 rythmes × 5 graines. Le passif minimal (auto off) ne termine pas (mur p.31–34) ; le passif optimisé termine, mais son gardien final monte à **35 s** à 8 000/15 000 pas/j. Piste retenue pour la suite : plancher de PV final **0,55** au lieu de 0,75.
- **Simulation économie** : relance, marchand et respec modélisés par profil ; les sinks restent marginaux (0–6 relances selon les runs, **0 potion achetée**, 1 respec) et ne changent pas les conclusions.
- **Télémétrie v5** : phase finale, or investi dans le camp, nouveaux compteurs.
- **Sauvegarde v9** : migration automatique.
- **Tests** : **179 / 179**, lint OK.
- **Build** : `versionCode 66`, `versionName 0.25.0`. Release GitHub v0.25.0 : APK signé + AAB.

## v0.24.0
- **Optimisation automatique** : nouveau mode activé par défaut. Il identifie les objets, fusionne les doublons non-set, forge avec réserves d’or/éclats, achète le camp, équipe le meilleur stuff, ouvre les coffres et utilise les soins automatiques. Désactivable dans Réglages → Inventaire.
- **Ténacité** : chaque défaite sur un palier donne **+5 % ATQ/PV** (max **+25 %**), remis à zéro à la victoire du gardien ou au changement de palier. Le portail et le HUD affichent le bonus.
- **Butin adapté au niveau** : le niveau effectif du butin suit le héros (`min(palier + 10, max(palier, niveau - 10))`) pour que l’XP fasse progresser le stuff des joueurs qui avancent vite.
- **Élites adoucies** : PV ×1,45 (au lieu de ×1,80), ATQ ×1,05 (au lieu de ×1,15), niveau +1 (au lieu de +2).
- **Courbe early resserrée** : pic ×3,0 PV / ×2,5 ATQ sur les paliers 6–8, retour à ×1 au palier 20 (au lieu de 25).
- **Pitié de gardien renforcée** : **−3 % PV/ATQ par défaite**, plafond **−15 %** (au lieu de −1 %/−3 %).
- **Télémétrie v4** : ténacité, pitié, élites, compteurs d’auto-optimisation, `autoOptimize` et `tenacityMax` dans le rapport.
- **Sauvegarde v8** : migration automatique, aucune perte de progression.
- **Tests** : **174 / 174**, lint OK.
- **Build** : `versionCode 65`, `versionName 0.24.0`. Aucune release GitHub à ce stade.

## v0.23.0
- **Courbe de palier early game** : les PV ennemis montent jusqu'à **×3,0** et l'ATQ jusqu'à **×2,5** entre les paliers 8 et 15, puis reviennent à ×1 au palier 25. Aucun effet au palier 1 : le premier gardien reste accessible. La courbe s'applique aux monstres, aux gardiens et au farm.
- **Écart de niveau réduit** : au-delà de 4 niveaux d'avance, **+2 % PV/ATQ par niveau**, plafond **×1,25**. L'écart redevient un garde-fou et non le moteur principal de la difficulté.
- **XP de repli** : une défaite accorde **25 % de l'XP** du combat, sans or ni butin. Le joueur passif progresse malgré les replis et ne reste pas bloqué.
- **Récupération après gardien** : les PV sont plafonnés à **65 % des PV max** après chaque gardien, **farm compris**. Le soin de level-up passe de 50 % à **25 %** et les gardiens donnent **2 rations** au lieu de 3.
- **Plafond de vol de vie** : le soin vampire est limité à **3 % des PV max par seconde**, avec une réserve reconstituée en continu pendant le combat.
- **Télémétrie v3** : `retreats` dans le rapport, `losses` par palier et par jour, XP/or réellement gagnés dans les échantillons de défaite.
- **Tests** : **165 / 165**, lint OK.
- **Build** : `versionCode 64`, `versionName 0.23.0`. Aucune release GitHub à ce stade.

## v0.22.1
- **Correctif portail du gardien** : un drapeau de coffre resté ouvert après la disparition ou l'ouverture du coffre pouvait masquer la gate à 90 m et bloquer le héros avec de la réserve. Le drapeau est maintenant fermé dès que le coffre n'existe plus, et la gate ne dépend plus d'un coffre absent.
- **Tests** : **160 / 160**, lint OK.
- **Build** : `versionCode 63`, `versionName 0.22.1`. Aucune release GitHub.

## v0.22.0
- **Difficulté adaptative** : au-delà de **4 niveaux d'avance** sur le palier, les ennemis gagnent **+5 % PV/ATQ par niveau d'écart**, plafond **×2,0**. Aucun effet au niveau du palier : le départ niveau 1 n'est pas pénalisé.
- **Télémétrie locale** : **100 derniers combats** détaillés (TTK/TTD, PV, soins, stats du héros, ennemi, potions, rations), agrégats par palier, historique des niveaux et **60 jours** de synthèse.
- **Rapport d'équilibrage** : nouveau bouton dans les réglages, export JSON séparé sans journal, inventaire ni coffre.
- **Tests** : **160 / 160**, lint OK.
- **Build** : `versionCode 62`, `versionName 0.22.0`. Aucune release GitHub.

## v0.21.3
- **Coffre de camp** : les boutons **PRENDRE** sont grisés quand l'inventaire est plein. **TOUT PRENDRE** n'est actif que si tous les objets tiennent dans les places libres, avec le nombre de places manquantes affiché. Le raccourci du camp suit la même règle.
- **Envoi au coffre** : icône coffre dans la fiche d'un objet de l'inventaire, à côté de la croix. Grisée pour un objet verrouillé, absente pour un objet équipé.
- **Fiche d'un objet du coffre** : comparaison avec l'équipement porté, **PRENDRE** si une place est libre, **VENDRE** et **DÉMONTER** avec confirmation.
- **Démontage** : les éclats affichés et réels sont alignés (épique 6, légendaire 10), plafond d'éclats compris.
- **Encodage** : correction des séquences de mojibake de l'interface et garde-fou `tools/check_encoding.py` exécuté en CI.
- **Tests** : **155 / 155**, lint OK.
- **Build** : `versionCode 61`, `versionName 0.21.3`. Release GitHub **v0.21.3** avec APK et AAB.

## v0.21.2
- **Pitié de gardien** : **−1 % PV/ATQ par défaite**, plafond **−3 %** (au lieu de −5 %/−25 %). Après 3 défaites, `reference` passe à 56–79 % au lieu de 100 %.
- **Potions d'ATQ à risque** : Potion de force **+40 % ATQ / +40 % dégâts subis**, Fiole de rage **+50 % / +50 %** pendant 20 s. Le combat est accéléré (11–14 s) sans devenir automatique : 58–78 % de victoires.
- **Simulateur** : `--potion atk`/`rage` modélisent la fragilité ; `--potion atk_pure` reste l'hypothèse sans risque.
- **Tests** : **151 / 151**, lint OK.
- **Build** : `versionCode 60`, `versionName 0.21.2`. Release GitHub **v0.21.2** avec APK et AAB.

## v0.21.1
- **Calibration des gardiens (lot 5)** : la courbe cible vise **18 s de TTK** avec le stuff attendu ; l'ATQ est calibrée par capacité (diviseurs 14,5 à 20,5 selon bouclier, souffle, pression, rupture…). Le Trône brisé et le boss final restent appliqués.
- **Simulateur** : nouvelle courbe `code` qui reproduit `makeMob`/`makeBoss` ; pitié, modificateurs, toutes les capacités, régénération de combat et règles de biome exactes.
- **Mesure** : `reference` 44–60 % et 16–20 s aux paliers 36/50/75/100 ; `reference_high` 100 % ; `under` 0–37 % ; pitié/potion à 100 % (à arbitrer au playtest).
- **Tests** : **150 / 150**, lint OK.
- **Build** : `versionCode 59`, `versionName 0.21.1`. Aucune release GitHub.

## v0.21.0
- **Lot 10 — écran de fin enrichi** : diorama avec la vraie statue du palier 100, l'aura dorée du héros et le gardien final déchu ; dossier du héros, progression, télémétrie, gardiens 81–100, économie, équipement porté, collections et jalons.
- **Export HTML** : rapport autonome (mêmes données, fonte pixel embarquée) enregistré via le sélecteur de fichiers Android. Correction du fuseau horaire et de la mise en page de l'équipement ; validé sur appareil.
- **Captures** : écran de fin FR et EN dans `docs/captures/`, avec le rapport HTML exporté.
- **Localisation** : les objets fusionnés sont traduits en anglais (`Gnoll Axe (fused ×3)`) au lieu de laisser le nom français.
- **Aperçu debug** : bouton **Aperçu de la fin** dans les réglages des builds debug, pour relire l'écran sans attendre le palier 100.
- **Tests** : **148 / 148**, lint OK.
- **Build** : `versionCode 58`, `versionName 0.21.0`. Aucune release GitHub.

## v0.20.10
- **Correctif VIT** : l'intervalle d'attaque respecte enfin le minimum de **180 ms** décidé au lot 2 (`Target.HERO_MIN_INTERVAL_MS`). Le code utilisait encore l'ancienne valeur de 300 ms, ce qui rendait la VIT inutile au-delà de ~2,4 et le plafond 4,0 inatteignable.
- **Portail** : `GATE_METERS` (90 m) pointe désormais sur l'unique constante de `Balance.Target`, au lieu d'être dupliqué dans `Model.kt`.
- **Simulateur** : intervalle minimum 180 ms, auto-ration 40 %/45 %, table des presets alignée sur le code, courbe `target` dérivée du même profil que `reference`, Trône brisé et boss final modélisés, sortie UTF-8 sous Windows.
- **Tests** : **145 / 145**, lint OK.
- **Build** : `versionCode 57`, `versionName 0.20.10`. Aucune release GitHub.

## v0.20.9
- **Lot 9 — Trône brisé et télémétrie** : à partir du **palier 81**, les ennemis gagnent de **+15 % à +35 % PV/ATQ** jusqu’au palier 100, et les gardiens du Trône sont renforcés (+10 % PV, +5 % ATQ).
- **Fin de jeu** : **L’Âme Première** devient un boss final au palier 100 (PV ×1,40, ATQ ×1,15) avec la capacité **RUPTURE DU TRÔNE** (230 % ATQ, −20 ferveur, soin 3 %). Une **fin** s’affiche une seule fois, puis le **mode sans fin** continue au-delà du palier 100.
- **Télémétrie locale** : victoires/combats normaux, victoires/tentatives de gardiens, essais et victoires par palier, durée moyenne, progression, ressources. Données locales, hors farm.
- **Tests** : **144 / 144**, lint OK.
- **Build** : `versionCode 56`, `versionName 0.20.9`. Aucune release GitHub.

## v0.20.8
- **Lot 8 — biomes et modificateurs** : budget de menace sur les gardiens. Les capacités lourdes (frappe, souffle, drain, pression) ne peuvent plus être combinées avec **RAPIDE** ou **BERSERK**, pour éviter les pics imprévisibles.
- **Gate** : capacité et modificateur restent affichés avant l'engagement.
- **Tests** : **138 / 138**, lint OK.
- **Build** : `versionCode 55`, `versionName 0.20.8`. Aucune release GitHub.

## v0.20.7
- **Lot 7 — butin, fusion, identification** : un objet **rare garanti toutes les 5 victoires** contre un monstre normal (hors farm).
- **Pity de set** : une pièce d'ensemble garantie tous les **10 gardiens** vaincus.
- **Identification** : au maximum **1 objet non identifié sur 10** drops rares ou mieux.
- **Fusion** : le résultat vaut désormais **90 %** de la somme des trois objets (au lieu de 75 %), en conservant effet et ensemble.
- **Tests** : **137 / 137**, lint OK.
- **Build** : `versionCode 54`, `versionName 0.20.7`. Aucune release GitHub.

## v0.20.6
- **Lot 6 — farm** : chaque victoire de farm rend **+10 % PV max** ; un badge **RÉCUPÉRATION** l'affiche dans la scène.
- **Farm de gardien** : **+1 éclat et +1 ration**, plafonnés à **5 gardiens farmés par jour** ; au-delà, le butin continue mais les ressources du jour sont épuisées.
- **Interface** : la carte Biome rappelle le soin de farm quand le mode est actif.
- **Tests** : **137 / 137**, lint OK.
- **Build** : `versionCode 53`, `versionName 0.20.6`. Aucune release GitHub.

## v0.20.5
- **Lot 5 — gardiens, pitié, portail** : niveau **palier + 1**, bouclier **35 % / 3 s / 8 s**, phase 2 télégraphiée sans accélération permanente, enrage après **25 s** (+15 %/5 s, cap +60 %).
- **Pitié** : **−5 % PV/ATQ du gardien par défaite**, cap **−25 %**, visible au portail et en combat.
- **Portail à 90 m** : arrêt avant le gardien, aperçu PV/ATQ/capacité/modificateur, choix **Engager / Farmer ce palier / Camper**.
- **Rotation des gardiens** confirmée par palier dans chaque biome ; gardiens spéciaux 25/50/100 conservés.
- **Codex HTML local** : `codex-complet.html`, ignoré par Git.
- **Tests** : **135 / 135**, lint OK.
- **Build** : `versionCode 52`, `versionName 0.20.5`. Aucune release GitHub.

## v0.20.4
- **Correctif gardiens** : rotation réelle dans chaque biome (`index = (palier − début du biome) % nombre de gardiens`). L'Hydre de Lerne ne revient plus à chaque palier ; les 4 gardiens de chaque biome alternent.
- **Lot 4 — rations et attrition** : plafond **30**, gardien +3, coffre +3, monstre 20 %, élite +1 garanti.
- **Auto-ration** : seuil **40 %**, soin **45 %**.
- **Farm** : **+10 % PV** par kill.
- **Repos gratuit** : **2 fois par jour**, **20 % PV** par repos.
- **Farm de gardien** : +1 éclat et +1 ration, sans avancer le palier.
- **Codex local** : généré dans `codex-complet.html`, ignoré par Git.
- **Tests** : **133 / 133**, lint OK.
- **Build** : `versionCode 51`, `versionName 0.20.4`. Aucune release GitHub.

## v0.20.3
- **Lot 3 — camp, sets et or** : camp en pourcentage (+1,5 % ATQ, +1,5 % PV, +1 % VIT par niveau), plafond **30 niveaux**, coût indexé sur le palier.
- **Sets en pourcentage** : 2/4/6 pièces donnent +4/8/12 % (ATQ/PV ou effet thématique), au lieu de valeurs plates.
- **Or** : le coût de camp augmente avec le palier ; le plafond de 30 niveaux évite l'accumulation sans usage.
- **Tests** : **131 / 131**, lint OK.
- **Build** : `versionCode 50`, `versionName 0.20.3`. Aucune release GitHub.

## v0.20.2
- **Lot 2 — objets et caps** : butin scalable par palier (`1 + 0,055 × (palier−1)`, cap ×6), raretés 1,15 / 1,5 / 1,9 / 2,4.
- **Amélioration additive** : +4 % de la statistique de base par niveau, plafond **+20 niveaux** au-dessus du drop ; les anciens objets restent compatibles et sont plafonnés à leur niveau actuel +20.
- **Caps** : vol de vie 25 %, réduction de dégâts 40 %, critique 75 %, dégâts critiques +100 %, dégâts gardiens +50 %, VIT 4,0.
- **VIT** : intervalle minimum 180 ms ; la fiche Stats affiche « MAX » quand la VIT est plafonnée.
- **Tests** : **128 / 128**, lint OK.
- **Build** : `versionCode 49`, `versionName 0.20.2`. Aucune release GitHub.

## v0.20.1
- **Lot 1 — courbe d'XP** : `xpNext = 120 × 1,09^(niveau−1)`, récompenses linéaires par palier (`1 + 0,12 × (palier−1)`), gardien ×10. Total 1 → 100 : **~6,8 M XP**, soit ~2 500–4 000 kills.
- **Rattrapage** : si le niveau est à plus de 4 paliers sous le palier courant, l'XP gagnée est majorée de 25 % jusqu'au retour à `palier − 4`.
- **Source de vérité** : `Balance.kt` + miroir `balance_constants.py` + vérification CI (`check_constants.py`).
- **Tests** : **125 / 125**, lint OK.
- **Build** : `versionCode 48`, `versionName 0.20.1`. Aucune release GitHub.

## v0.20.0
- **Courbe cible** : courbe des monstres et gardiens (combat ~18 s, ≥ 30 coups portés), interpolation entre l’ancienne courbe (≤ palier 20) et la cible (≥ palier 35), **ATQ recalibrée sur le build réel (~3 700 PV au palier 36)** : le build actuel gagne 59 % sans potion, 100 % avec.
- **Gardiens** : bouclier 40 % / 3 s, **enrage** après 15 s (+25 % ATQ toutes les 5 s, cap +75 %), bénédiction de défaite cumulative (+25 % par échec, cap +75 %).
- **Élites** : 6 % de chance, 1,8× PV, 1,15× ATQ.
- **Éclats** : plafond **24**, gardien +3, jalon +8, coffre +2, démontage 2/3/6/10, reforge **1** éclat, élite 20 % +1.
- **Rations** : gardien +2, coffre +2, monstre 10 % +1, auto-ration à 30 %, veillée gratuite 25 %.
- **Score d’objet** : PV pondérés ×0,6 pour que « Équiper le meilleur » ne privilégie plus un build glass cannon.
- **Monstres normaux** : ATQ cible −10 %, **sans soin automatique après la victoire** : l’attrition est conservée et les rations/potions restent utiles entre les combats.
- **Correctif** : une distance ou un prochain combat incohérents (sauvegarde/debug) ne bloquent plus le gardien ; la progression est normalisée au tick.
- **Tests** : **118 / 118**, lint OK.
- **Build** : `versionCode 47`, `versionName 0.20.0`.

## v0.19.1
- **Atelier** : vendre, démonter et reforger demandent désormais une **confirmation** (FR/EN). « Reforger encore » reste direct dans le panneau de résultat ; « Vendre les communs » est inchangé.
- **Tests** : **117 / 117**, lint OK.
- **Build** : `versionCode 46`, `versionName 0.19.1`.

## v0.19.0
- **Internationalisation FR/EN** : interface, journal, Codex, notifications, widget, dialogues de mise à jour et contenus dynamiques. En anglais, « Santé Connect » devient « Health Connect ».
- **Formats localisés** : séparateur de milliers (`7 464` / `7,464`), nombres compacts, dates (`jj/mm/aaaa` / `mm/dd/yyyy`), heures (24 h / 12 h), journal de synchronisation.
- **Manuel bilingue** : 36 captures anglaises, sélecteur FR/EN, génération Gradle des deux versions ; README unique FR puis EN.
- **Kit Play Store EN** : 5 captures, descriptions, mots-clés, notes de version et feature graphic.
- **Promo EN** : pitch et captures anglaises.
- **Widget** : héros avec l'équipement actuel, réserve de pas en gros chiffre, pas du jour, invite à synchroniser quand la réserve est vide. Il suit la langue de l'app et se rafraîchit en arrière-plan.
- **Correctifs** : ouverture des Réglages en anglais (format `%1$s`), textes du widget résolus par le lanceur, captures EN contaminées.
- **Sauvegarde** : v7 inchangée, aucune migration ajoutée.
- **Tests** : **117 / 117**, lint OK.
- **Build** : `versionCode 45`, `versionName 0.19.0`.

## v0.18.1
- **Correctif Codex** : les gardiens des biomes non découverts ne sont plus affichés comme découverts. La migration v6 effaçait les compteurs des monstres mais pas ceux des gardiens ; `bossKills`, `bossFirstSeen` et les entrées de bestiaire des gardiens sont maintenant nettoyés pour les biomes verrouillés.
- Les gardiens de jalon restent visibles uniquement à partir de leur palier fixe (Mère des Abysses au 25, L'Âme Première au 100).
- **Tests** : **115 / 115**.
- **Build** : `versionCode 44`, `versionName 0.18.1`.

## v0.18.0
- **Codex — 110 monstres uniques** : 13 variantes inter-biomes, 3 variantes internes et Manticore recolorée. Plus aucun nom n'est partagé entre plusieurs pools ni entre deux tiers d'un même biome. Le Codex affiche **110 créatures / 35 gardiens**.
- **Badge `NON DÉCOUVERT`** dans le Bestiaire pour les biomes non atteints, et **noms des biomes verrouillés** dans l'onglet Biomes, avec leur palier d'ouverture.
- **Chip `GARDIEN`** sur les entrées de gardiens, en complément du bandeau de combat et de la fiche.
- **Première rencontre** : biome, palier, tier et niveau enregistrés à la première victoire. Les fiches affichent les statistiques de cette rencontre ; Mère des Abysses et L'Âme Première ont un palier fixe (25 et 100).
- **Migration v6** : fusion des anciens noms suffixés (`Balrug · BLINDÉ`), copie des compteurs vers les variantes découvertes, suppression des compteurs des biomes non découverts, conservation de la première rencontre sur la variante d'origine. Les kills de gardien sont retirés du compteur de monstre (Option B). Sauvegarde `pre_migration_v5` avant migration.
- **Manuel** : compteurs du Codex et version de l'application injectés au build depuis `manuel/index.template.html`.
- **Assets** : 17 variantes recolorées, créditées dans `assets/CREDITS.md` ; `statue_hero.png` ajouté à la source `assets/env`.
- **Tests** : **113 / 113**, lint Android OK.
- **Build** : `versionCode 43`, `versionName 0.18.0`.

## v0.17.3
- **Atelier d'amélioration** : la fiche d'objet ouvre un atelier persistant. `AMÉLIORER` affiche le niveau suivant, le tableau `Équipé / Objet / Après`, le coût en or et éclats ; après validation, la feuille reste ouverte avec le gain appliqué, l'aperçu du niveau suivant et `CONTINUER À AMÉLIORER`.
- **Atelier de reforge** : `REFORGER` montre le pool complet (25 % aucun effet, 12,5 % par effet), applique le tirage pour 2 éclats, puis affiche `ancien → nouveau` avec `REFORGER ENCORE`. Le niveau, les statistiques et l'ensemble restent inchangés.
- **Tableau de statistiques sur la fiche d'objet** : `Statistique / Équipé / Cet objet` avec valeurs vertes ou rouges et gains, ou `Actuel / Après +1 niv.` pour un objet équipé avec la ligne `Héros` (ATQ et PV totaux). La valeur de vente reste sous le tableau.
- **Manuel** : nouvelle section « Atelier : comparer, améliorer, reforger », captures `item.jpg`, `atelier.jpg` et `codex_sets.jpg` actualisées.
- **Play Store** : cinquième capture `05-atelier.png`.
- **Build** : `versionCode 37`, `versionName 0.17.3`.

## v0.17.2
- **Collections d'ensembles permanentes** : une pièce découverte reste acquise même si elle est vendue, démontée ou fusionnée. Nouveau champ `setPiecesDiscovered` dans la sauvegarde (version 4), recalé automatiquement depuis l'équipement, le sac et le coffre au chargement ou à l'import.
- **Codex → Ensembles clarifié** : deux compteurs distincts, **Collection x/6** (permanente) et **Équipé y/6** (bonus 2/4/6). Le badge « BONUS ACTIF » ne s'affiche plus que si les pièces sont réellement équipées ; les slots manquants et le biome où farmer sont indiqués.
- **Fiche d'objet** : affiche « équipé y/6 · collection x/6 » ; le détail de l'ensemble reste masqué tant que l'objet n'est pas identifié, mais la pièce compte déjà dans la collection.
- **Carte Codex** : le compteur d'ensembles affiche désormais les collections **complètes** (6/6).
- **Manuel** : nouvelle section « Compléter une collection » avec les règles de drop, les deux compteurs et le tableau des onze ensembles (biomes, bonus 2/4/6).
- **Build** : `versionCode 36`, `versionName 0.17.2`.

## v0.17.1
- **Bouton de pause** : sous la synchronisation, il fige la marche, les combats, l'ouverture des coffres et les animations. Un second appui reprend exactement au même point.
- **Pause de session** : elle reste active en arrière-plan ; fermer complètement l'application la termine et la simulation d'absence reprend normalement.
- **Temps réel conservé** : la ferveur, les buffs temporisés, les coffres et le reset de minuit continuent de suivre l'horloge réelle.
- **Manuel** : nouvelle section « Pause de la marche » avec capture.
- 81 tests unitaires, lint Android OK.

## v0.17.0
- **Deux variantes de distribution** : `github` (APK avec mise à jour intégrée depuis GitHub) et `play` (AAB sans installateur d'APK ni vérification GitHub). Même nom de paquet et même clé release : la mise à jour croisée Play ↔ GitHub conserve les données.
- **Variante Play** : `REQUEST_INSTALL_PACKAGES` et le `FileProvider` d'installation sont retirés du manifeste ; la carte « Mises à jour », les dialogues et la vérification GitHub sont neutralisés (`BuildConfig.PLAY_DISTRIBUTION`).
- **Pack Play Store** (`playstore/`) : icône définitive composée avec les sprites du jeu (porte, Kaelen, Balrug, statue, lanterne), calques adaptive icon, 4 captures 1080×1920, feature graphic, titre, descriptions, lore, checklist et procédure de clé Play.
- **Manuel** : section « Durée de vie estimée » avec trois scénarios de marche (5 000, 8 000 et 10 000 pas par jour).
- **Build** : commandes `assembleGithubRelease` / `bundlePlayRelease` documentées.

## v0.16.0
- **Bandeau des effets actifs** : une seule ligne au-dessus du HUD bas, jusqu'à **6 effets** simultanés, avec la **durée restante en direct** (rafraîchie chaque seconde, même en pause). La largeur de chaque chip s'adapte au nombre d'effets, **plafonnée à un tiers**. Les bonus sont colorés, les malus apparaissent en rouge. Il remplace les anciennes chips discrètes à droite de la scène.
- **Fiche de créature dans le Codex** : appuyer sur un monstre ouvre une **popup dans le thème du jeu** avec son image, son biome, sa zone d'apparition, son niveau, ses PV, son ATQ, sa cadence, l'or et l'XP donnés, le nombre de victimes et la règle de biome appliquée. Les créatures non rencontrées restent verrouillées.
- **Fiche de gardien** : la même popup est disponible pour les gardiens, avec en plus leur capacité, ses effets réels et les modificateurs aléatoires possibles (RAPIDE, BLINDÉ, BERSERK, RÉGÉNÉRANT, VOLEUR).
- **Taille du texte** : les fiches du Codex utilisent la taille de texte choisie dans les réglages, comme les autres fenêtres de dialogue.
- 81 tests unitaires et lint Android OK.

## v0.15.0
- **Diagnostic de synchronisation** : nouvel écran dans **Réglages → Diagnostic**. Il montre la source active, la fenêtre d'import des 7 derniers jours avec l'état de chaque journée (crédité, aujourd'hui, avant connexion, aucun pas), les garde-fous appliqués (7 jours, 60 000 pas/jour, 100 000 pas par import, 250 pas/min) et un bouton de synchronisation manuelle. Lecture seule : aucun pas n'y est ajouté.
- **Journal de synchronisation horodaté** : les lignes portent désormais le jour **et l'heure** (`18/11 16:32 · OK · +12 pas`).
- **Santé Connect et arrière-plan** : le worker périodique ne tente plus la lecture Santé Connect. Android refuse la lecture en arrière-plan sans la permission `READ_HEALTH_DATA_IN_BACKGROUND`, ce qui remplissait le journal d'erreurs « lecture impossible » toutes les heures. La synchronisation Santé Connect se fait à l'ouverture et manuellement.
- **Cause réelle des échecs** : une lecture Santé Connect en échec conserve désormais l'exception (type et message), l'écrit dans le journal et dans logcat, au lieu d'un message générique.

## v0.14.0
- **Choix de la source de pas** : Garmin (Personal API) ou **Santé Connect**. Le choix se fait à l'onboarding et se change à tout moment dans **Réglages → Source de pas**, avec une carte par source, son état et son journal de synchronisation.
- **Santé Connect** : lecture locale des pas (`android.permission.health.READ_STEPS`), agrégation par origine (téléphone, montre, application de santé) en gardant le total le plus élevé par jour, sans double comptage.
- **Écran de justification Santé Connect** : Android 14+ exige une activité sur `VIEW_PERMISSION_USAGE` + `HEALTH_PERMISSIONS`. Sans elle, la demande d'autorisation était refermée aussitôt (« lecture des pas refusée »).
- **Changement de source sans double comptage** : le premier import de la nouvelle source sert de base, le total du jour ne recule jamais et aucun pas n'est recrédité.
- **Nouvelle fenêtre d'import** : la toute première synchronisation ne crédite que les **pas du jour**. Ensuite, le rattrapage lit **7 jours maximum**, borné par la **date de première connexion** (`historyStart`). Un oubli de synchro est donc rattrapé, sans démarrer le jeu avec une réserve héritée de la semaine passée.
- **Journal générique** : les messages de synchronisation suivent la source active (« Garmin synchronisé » ou « Santé Connect synchronisé »).
- **Démo web** : choix de la source de pas, fenêtre d'import (1re connexion = pas du jour, puis ≤ 7 jours) et simulation d'un oubli de synchronisation.
- **Build** : `compileSdk 36`, AGP 8.10.1, Health Connect 1.1.0 stable.

## v0.13.2
- **Sauvegarde atomique** : le fichier temporaire est écrit et synchronisé sur disque, puis déplacé sur `game_state.json` en un seul `rename`. L'ancien code supprimait le fichier principal avant de le remplacer : un arrêt du processus entre les deux pouvait faire repartir du `.bak` (ou d'une partie neuve).
- **Sauvegarde périodique pendant le jeu** : toutes les 30 s environ, et immédiatement à chaque changement de palier ou de niveau. Jusqu'ici rien n'était écrit entre deux événements : installer une mise à jour pouvait ramener le jeu avant un gardien déjà battu.
- **Sauvegarde avant l'installateur de mise à jour** : la progression est écrite sur disque juste avant de lancer l'installation de l'APK, qui tue le processus sans passer par `onPause`.

## v0.13.1
- **Réserve de pas visible** : une seconde jauge sous celle de la ferveur, avec la valeur (pleine à 4 000 pas).
- **Idle sur la réserve héritée** : la synchronisation Garmin est téléchargée **en parallèle** mais n'est **appliquée qu'à la fermeture du résumé**. La simulation d'absence travaille donc uniquement sur la réserve présente au moment de la fermeture, et plus jamais sur les pas qui viennent d'arriver.
- **Résumé systématique** dès 2 min d'absence, y compris réserve vide : le rapport explique alors que rien n'a avancé et annonce que les pas de la synchro arrivent ensuite.
- **Butin détaillé** dans le résumé : objets récupérés (nom, 8 max puis « … et N autres »), consommables, rations et éclats, en plus de l'or, des combats, paliers, gardiens, niveaux et coffres.
- **Message de synchro après fermeture** : « Garmin synchronisé · +N pas » (ou le rattrapage) n'apparaît qu'une fois le résumé refermé ; si aucun résumé n'est affiché, l'application est immédiate.

## v0.13.0
- **Consommation** : le décor animé se fige après 10 s sans pas (météo, aura de ferveur, balancements) et la simulation passe de 10 Hz à 2 Hz au repos. Mesuré sur appareil : **~60 fps → 2 fps**, CPU à l'écran **~60-70 % → ~30 %**, arrière-plan inchangé à 0 %.
- **Boucles supprimées** : l'horodatage d'activité n'écrit plus la sauvegarde toutes les 5 s (mémoire seule, toutes les 30 s) ; maintenance toutes les **2 h** (au lieu de 15 min), synchro de fond toutes les **60 min** avec backoff, widget toutes les 15 min.
- **Codex** : bandeau de couloir sous chaque biome découvert, dessiné par la **même fonction** que la scène (arches, torches, statues, props, sol).
- **Interface** : bouton « G » supprimé ; carte « Compte Garmin » déplacée des Stats vers les **réglages** ; devises réorganisées (or seul en haut, rations/éclats/réglages en bas) ; alerte « ! » affichée uniquement si Garmin n'est pas configuré ou si la clé approche de l'expiration.
- **Onboarding** : la page Garmin propose « CONNECTER GARMIN » et précise que sans clé la marche ne peut pas démarrer.
- **Manuel** : captures refaites (accueil, réglages, camp, objet, inventaire, codex) et nouvelle **légende numérotée** de l'écran principal.

## v0.12.1
- **Résumé d'absence rétabli** : la synchronisation Garmin est désormais effectuée **avant** la simulation d'absence. La réserve étant presque toujours vide à la fermeture (la marche l'a consommée), la simulation ne se déclenchait jamais et l'écran « Bon retour » n'apparaissait plus.
- La synchro de reprise est **silencieuse et attendue** : pas de toast avant le résumé, indicateur de synchronisation et `lastAdded` mis à jour, simulation lancée sur une réserve fraîche.
- Le jeu continue de tourner pendant l'appel réseau ; seule la simulation suspend la marche.
- Aucun changement de règle : 30 % des pas du jour, 4 minutes simulées, arrêt sur événement.

## v0.12.0
- **Progression hors ligne repensée** : la simulation ne consomme plus que **30 % des pas du jour** (et **4 minutes de jeu** au maximum), au lieu de 100 % du rythme jusqu'à 15 minutes. La réserve restante vous attend à l'ouverture.
- **Budget partagé** : la synchro de fond de 30 minutes puise dans le même quota ; une synchronisation manuelle ne simule plus rien, les pas importés restent à vivre à l'écran.
- **Arrêt sur événement** : la simulation s'interrompt sur une rencontre spéciale, devant le portail du gardien (s'il reste moins d'un palier de budget), sur un coffre ou une défaite, et laisse le reliquat.
- **Marche ralentie** : 140 → **60 pas/s** (30 sous 600 pas), pour que la consommation des pas soit visible.
- **Deux nouvelles notifications** : « Rencontre en attente » et « Gardien en attente », avec leurs cases dans les réglages ; elles ne se déclenchent que si l'application n'est pas à l'écran et respectent les heures calmes.
- **Forge corrigée** : améliorer, reforger, verrouiller et démonter fonctionnent désormais sur un **objet équipé** (le moteur ne cherchait que dans l'inventaire). Les messages disent ce qui manque (« Il manque 120 or et 1 éclat ») au lieu du générique « or ou éclat insuffisant ».
- **Aperçu d'amélioration** : le bandeau compare `ACTUEL → APRÈS +1 NIV.` avec des deltas colorés (vert/rouge) et chiffrés ; le bouton affiche le coût complet et se désactive quand il n'est pas payable.
- **Progression des objets** : chaque statistique non nulle gagne au moins +1 par niveau (8 % de 2 PV ou de 6 % crit. ne s'arrondissent plus à zéro).
- **Taille de texte « Maximal »** (2,0×), cumul system+app plafonné à 2,2×, et les fenêtres de dialogue suivent enfin le réglage. Croix de fermeture recentrée dans toutes les fenêtres, débordements corrigés en grand texte.
- **Campement** : titre « CAMPEMENT » (le feu veille en sous-titre), pastilles rations et éclats, et tente, feu et héros restent visibles au-dessus du panneau à toutes les tailles.
- **Portail du gardien** : porte plus haute que le gardien (132 × 116 dp), gardien à 96 dp, ovale décoratif supprimé au profit d'un halo.
- **Coffre** : croix et bouton « Masquer · le forçage continue », progression de la serrure sur la pastille du HUD, toast à l'ouverture.
- **Manuel et spécifications** mis à jour (règles d'absence, forçage de coffre).

## v0.11.0
- **Résumé d'absence** : à la réouverture, la réserve de pas s'écoule pendant la fermeture de l'application et un écran **« Bon retour »** récapitule l'absence.
- **Consommation** : 100 % du rythme actif, plafonnée à **60 000 pas** ou **15 minutes simulées**, au premier des deux atteint. La réserve restante est conservée.
- **Déclenchement** : absence d'au moins 2 minutes, réserve non vide, hors camp et hors rencontre spéciale.
- **Contenu** : durée, pas consommés, mètres, combats, or, paliers, gardiens, niveaux, coffres et réserve restante.
- **Rencontre spéciale** : la simulation s'arrête dessus et le résumé l'indique, sans résoudre la rencontre à votre place.
- **Défaite** : repli signalé dans le résumé, zone de farm retrouvée au retour.
- **Fusion Garmin** : si une synchronisation et une absence arrivent ensemble, un seul rapport combine les pas importés et la réserve.
- **Rapport persistant** : il reste disponible tant que « REPRENDRE LA MARCHE » n'a pas été utilisé ; quitter l'application ne le marque pas comme lu.
- **Anti-abus** : absence bornée à 7 jours, ferveur décrémentée selon le temps réel.
- **Manuel** : nouvelle section 19 avec capture de l'écran « Bon retour ».
- 74 tests unitaires (dont simulation d'absence, plafond et fusion), lint Android OK.

## v0.10.0
- **16 musiques d'ambiance 8 bits** : deux variantes de 3 minutes pour chacun des 8 biomes, générées pour le projet et publiées en **CC0**.
- **Lecture en boucle** avec démarrage à une position aléatoire à chaque ouverture, pour éviter la redondance.
- **Fondu court** au changement de biome.
- **Réglages musique** : toggle `Musique d'ambiance` et volume indépendant des effets sonores, **activée à 30 % par défaut**.
- **Cycle de vie** : pause automatique quand l'application passe en arrière-plan, reprise au retour.
- **Technique** : Media3 ExoPlayer, pistes OGG Vorbis mono 22 050 Hz, ~16 Mo ajoutés.
- **Générateur** : `tools/generate_music.py` permet de régénérer les 16 pistes.
- 70 tests unitaires et lint Android OK.

## v0.9.1
- **Icône de synchronisation Garmin redessinée** : deux flèches circulaires équilibrées au lieu du glyphe simple, plus lisible dans le petit bouton carré.

## v0.9.0
- **Codex** : nouvel écran de collection avec trois onglets — **Bestiaire** (créatures et gardiens découverts, silhouettes inconnues), **Ensembles** (pièces possédées par emplacement, bonus 2/4/6, prochain palier) et **Biomes** (règle, créatures, gardiens et objets découverts).
- **Suivi des collections** : les gardiens vaincus et les objets ramassés sont enregistrés. Les sauvegardes existantes récupèrent leurs gardiens depuis le bestiaire.
- **Mode Farm** : bouton `ACTIVER` / `DÉSACTIVER` dans la carte BIOME. Inactif par défaut. Le palier est verrouillé, le gardien revient, les jalons sont désactivés. Badge **FARM** dans le HUD.
- **Bouton de synchronisation compact** : petit carré en haut à gauche de la scène, aligné avec le SAC, avec icône ↻ et point d'état. La grosse barre du bas est supprimée.
- **Manuel** : captures du Codex, du mode farm et du nouveau bouton de synchro.
- 70 tests unitaires, dont le mode farm, la migration des gardiens et les helpers du Codex.

## v0.8.1
- **Correction du paper doll** : les heaumes rares/épiques utilisent désormais un vrai casque au lieu d'une couche de cheveux rouges. Les heaumes communs/inhabituels gardent le casque vert, les légendaires le heaume à cornes.
- **Couches d'armure distinctes** : cotte de mailles en acier, plate sombre, cuir, robe, carapace et armure de glace ont maintenant des sprites différents.
- **Casques et bottes différenciés** : heaume gravé, capuche elfique, casque vert, bottes de mousse, bottes des cimes et bottes de cuir/métal ne partagent plus la même couche.

## v0.8.0
- **Inventaire lisible** : barre de synchronisation compacte sur les onglets Inventaire/Améliorations, emplacements équipés cliquables et libellé d'ensemble sur les cartes de butin.
- **Paper doll fidèle** : l'apparence suit désormais la famille d'objet (épée, hache, masse, bâton, dague, lance, fouet ; cuir, maille, plate, robe ; capuche, heaume, couronne ; bottes de cuir ou de métal).
- **Règles de biome** : 8 modificateurs actifs pour le héros et les ennemis, affichés dans une carte BIOME de l'onglet Stats.
- **Gardiens mémorables** : capacités propres (drain, régénération, frappe lourde, blindage, souffle, racines, acide, pression) avec libellé sous la barre de vie et bandeau d'activation.
- **Manuel** : nouvelles captures du paper doll, de l'inventaire et d'un combat de gardien ; tableaux des règles de biome et des capacités.
- 63 tests unitaires, dont les règles de biome, les capacités de boss et les nouveaux assets.

## v0.7.0
- **8 biomes distincts** : Cryptes de Vael, Catacombes, Cavernes de cendre, Forge noyée, Cimes du Serment, Bois des Âmes, Abîme organique et Trône des Âmes.
- **Décors dédiés** : murs, sols, statues, props, portes runiques/scellées et météo propres à chaque biome (neige, cendres, spores, feuilles, étincelles, poussière).
- **Plus de 60 nouvelles créatures** réparties par biome et par distance dans le palier, avec des boss de biome et les gardiens de jalon.
- **Tables de butin par biome** : armes, armures, casques, bottes, gantelets et talismans thématiques.
- **8 nouveaux ensembles** : Ossature ancienne, Toile des catacombes, Cendre éternelle, Forge abyssale, Serment des cimes, Bois des âmes, Abîme organique et Trône des âmes.
- **2 nouveaux effets d'objet** : Vitalité et Précision.
- **4 nouveaux consommables** : Potion de hâte, Potion de force, Potion de régénération et Viande séchée.
- **Héros en paper doll** : l'équipement visible change le casque, l'armure, les bottes et l'arme affichés.
- **Retour visuel d'impact adouci** : halo radial autour de l'ennemi au lieu d'un grand carré translucide sur les fonds sombres.
- **Assets CC0 DCSS** vérifiés contre la liste des licences incertaines ; crédits mis à jour.
- 60 tests unitaires, dont les nouveaux tests de biomes, pools, butin, ensembles et présence des assets.

## v0.6.2
- **Mises à jour depuis GitHub** : vérification automatique au lancement (une fois par 24 h, active par défaut) et vérification manuelle dans `Réglages → Mises à jour`.
- **Installation in-app** : téléchargement de l'APK de la release, vérification **SHA-256** quand l'empreinte est publiée, puis installation confirmée via Android (FileProvider).
- **Après installation** : l'application propose d'ouvrir la page GitHub de la release pour lire les changements.
- Option pour désactiver la vérification automatique ; les versions ignorées ne réapparaissent pas seules.
- 12 tests unitaires ajoutés pour la comparaison de versions, le parsing des releases et le SHA-256.

## v0.6.1
- **Manuel utilisateur complet** en HTML (`manuel/index.html`) et intégré à l'application via `Réglages → Aide`.
- 11 captures d'écran et explication de toutes les mécaniques.
- **Plafond de rattrapage Garmin porté à 100 000 pas** par synchronisation (marathon/ultra couverts).
- **Inventaire plein** : le meilleur objet reste dans le sac, le moins bon part au coffre ; objets verrouillés protégés.
- Correction des notes de release GitHub (blocs de code mal échappés).

## v0.6.0
- **Sons 8 bits intégrés** : combat, critique, dégâts, niveau, gardien, coffre, consommable, victoire, défaite, forge.
- Sons originaux générés pour le projet, licence **CC0**.
- Réglage **Sons on/off**, **volume** et bouton **Tester le son**.
- Porte du gardien : libellé **« EN ATTENTE DE PAS »** quand il manque des pas avant les 100 m.
- Backlog : anglais, Room, Play Store, équilibrage, farm 0 pas et batterie faible restent explicitement non planifiés.

## v0.5.3
- **Catégorie Consommables** dans l'inventaire et le sac de scène.
- 12 consommables avec icônes dédiées : soins, ferveur, bombes, buffs temporaires.
- Butin : monstres, gardiens et coffres.
- Utilisation au camp, en exploration et en combat, avec buffs et compte à rebours.
- Carte **RESSOURCES** dans Stats : rations, éclats, or, consommables.
- Camp : héros, tente et feu repositionnés pour rester visibles au-dessus du panneau.

## v0.4.2
- Fenêtre **RÉSULTAT** après chaque rencontre spéciale : pari gagné/perdu, achat, offrande, soin.
- Plus de toasts empilés : un seul toast à la fois, remplacé par le suivant.
- Achat d'améliorations sans toast répétitif : la carte et l'or se mettent à jour directement.

## v0.4.0 — à venir

### Robustesse
- Le camp réinitialise le combat en cours (PV et timers de l'ennemi).
- Veillée gratuite alignée sur la spécification : +15 % PV.
- Décroissance de la ferveur rattrapée hors ligne.
- Worker de maintenance toutes les 15 minutes : expiration des coffres et rappels de clé.
- Notifications par catégorie, heures calmes 22:00–08:00, liens directs vers l'écran concerné.
- Aperçu et validation avant import d'une sauvegarde.
- Contrôle des pas anormaux (250 pas/min en moyenne).
- Backoff Garmin sur erreur 429 avec délai `Retry-After`.

### Boucle de jeu
- Simulation hors ligne accélérée : combats, or, paliers et victimes dans le récapitulatif.
- Onboarding en quatre écrans, revoyable depuis les réglages.
- Jalons complets : or, éclats, titres, journal de légende.
- Compteurs de vie : pas totaux, victimes, coffres, or gagné, série de jours, semaine.
- Facteur de profondeur après le palier 10.
- Campement enrichi : pas en attente, or, journal, inventaire.
- Bandeau de nouveau jour.

### Inventaire et forge
- Équiper le meilleur, tri, filtres, coffre de camp détaillé.
- Objets non identifiés, ensembles avec bonus 2/4/6 pièces.
- Forge : reforger un affixe, améliorer un objet, démonter en éclats.
- Vente automatique des communs (option).
- Effets légendaires et visuels de rareté.

### Contenu
- Biomes colorés avec particules météo animées.
- Rencontres spéciales supplémentaires, dont un pari risqué.
- Nouveaux monstres et gardiens, boss uniques aux paliers 10/25/50/100.
- Modificateurs de gardien : rapide, blindé, berserk, régénérant, voleur.
- Critique distinct, journal de légende et bestiaire.
- Exploits et série de jours.

### Technique
- Sauvegarde versionnée (version 2), validation et copie de secours.
- Tests Garmin avec MockWebServer (401, 429, réponses vides, JSON invalide).
- Tests moteur supplémentaires (camp, ferveur, simulation, forge, ensembles, série).
- CI Android avec tests, lint et APK debug ; workflow de release signée conditionnel.
- Mise à jour in-app via GitHub Releases.
- Mise en page adaptative paysage/tablette.
- Politique de confidentialité et licences accessibles depuis les réglages.

## v0.3.1
- Correctif : les overlays plein écran ne laissent plus passer les taps.
- Fermeture des dialogues empilés à l'ouverture d'un autre écran.

## v0.3.0
- Réglages, notifications on/off, animations réduites, vibrations, journal de sync,
  export/import.
- Ferveur avec décroissance et aura.
- Équiper le meilleur, vente des communs, verrouillage, fusion, effets légendaires,
  coffre de camp.
- Biomes colorés, rencontres spéciales, jalons, rang, modificateurs de gardien.
- CI Android et sauvegarde de secours.

## v0.2.0
- Historique Garmin 7 jours, récapitulatif hors ligne, serments, combat animé,
  journal complet, coffres 24 h / 2 en attente.

## v0.1.4
- Icône adaptative ronde, porte du gardien limitée aux 15 derniers mètres.

## v0.1.3
- Lisibilité : texte 1,35×, tableau de bord plus haut.

## v0.1.0
- Première version Android native avec Garmin Personal API.

