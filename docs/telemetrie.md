# Télémétrie locale et rapport d’équilibrage

> Depuis la version courante, la sauvegarde et un rapport dédié contiennent des
> données de combat locales. Aucun envoi réseau n’est effectué.

## Où trouver les données

- **Sauvegarde** : `Réglages → Sauvegarde → Exporter` (JSON complet).
- **Rapport d’équilibrage** : `Réglages → Sauvegarde → Exporter le rapport d’équilibrage`.
  Le fichier `marche-ames-rapport-equilibrage.json` contient les statistiques,
  l’équipement porté et la télémétrie, **sans journal, inventaire ni coffre**.

Le rapport est le format recommandé pour analyser une sauvegarde : il est plus
léger et ne contient pas les données de narration.

## Rétention

| Donnée | Limite |
|---|---:|
| Derniers combats détaillés | 100 |
| Jours agrégés | 60 |
| Événements de niveau | 200 |
| Paliers agrégés | 200 |

Ces limites bornent la taille du JSON. Les anciens combats sont supprimés au
profit des agrégats par palier et par jour.

## Structure `telemetry`

```json
{
  "schema": 5,
  "normalFights": 120,
  "normalWins": 118,
  "bossFights": 12,
  "bossWins": 10,
  "autoFusions": 9,
  "autoUpgrades": 14,
  "autoCampBuys": 6,
  "autoChests": 11,
  "autoHeals": 23,
  "tenacityMax": 3,
  "recentFights": [
    {
      "at": 1795610000000,
      "floor": 9,
      "biome": "crypts",
      "level": 24,
      "kind": "normal",
      "enemyId": "wight",
      "enemyLevel": 9,
      "elite": false,
      "tier": "mid",
      "win": true,
      "durationMs": 4200,
      "hpStart": 684,
      "hpEnd": 540,
      "damageTaken": 144,
      "healLifesteal": 0,
      "healRegen": 18,
      "healRation": 0,
      "healPotion": 0,
      "rations": 0,
      "potions": [],
      "buffs": [],
      "ferveur": 51,
      "tenacityStacks": 1,
      "bossPity": 0.03,
      "atk": 212,
      "maxHp": 684,
      "vit": 1.51,
      "crit": 47,
      "critDamage": 0.4,
      "regen": 5.4,
      "lifesteal": 0,
      "damageReduction": 0.2,
      "bossDamage": 0.25,
      "enemyHp": 1420,
      "enemyAtk": 38,
      "enemyIntervalMs": 1250,
      "modifier": "",
      "ability": "",
      "finalPhase": 0,
      "pressureAtMs": 0,
      "pressureStage2AtMs": 0,
      "healCut": 0,
      "burstAtMs": 0,
      "burstDamage": 0,
      "heroHits": 9,
      "enemyHits": 5,
      "xpGained": 112,
      "goldGained": 30
    }
  ],
  "floorStats": {
    "9": {
      "attempts": 18,
      "wins": 17,
      "losses": 1,
      "bossAttempts": 1,
      "bossWins": 1,
      "farmAttempts": 0,
      "farmWins": 0,
      "eliteAttempts": 2,
      "eliteWins": 1,
      "totalMs": 61200,
      "totalDamageTaken": 2880,
      "rations": 2,
      "potions": 1
    }
  },
  "levelHistory": [
    {
      "at": 1795610000000,
      "level": 25,
      "floor": 9,
      "xp": 120,
      "atk": 215,
      "maxHp": 702,
      "vit": 1.52,
      "crit": 47,
      "power": 780,
      "gearLevels": [10, 3, 4, 5, 3, 9]
    }
  ],
  "days": {
    "2026-11-25": {
      "day": "2026-11-25",
      "fights": 62,
      "wins": 61,
      "losses": 1,
      "bossFights": 8,
      "bossWins": 8,
      "totalMs": 112600,
      "damageTaken": 2100,
      "rations": 1,
      "potions": 0,
      "levelStart": 18,
      "levelEnd": 24
    }
  }
}
```

## Champs utiles pour l’analyse

- **TTK** : `recentFights[].durationMs` pour les victoires.
- **TTD** : `durationMs` pour les défaites (`win = false`).
- **PV perdus** : `hpStart - hpEnd`, ou `damageTaken` (qui inclut désormais
  les dégâts des capacités du gardien).
- **Sustain** : `healLifesteal`, `healRegen`, `healRation`, `healPotion`.
- **Pression** : `pressureAtMs`, `pressureStage2AtMs`, `healCut`, `burstAtMs`,
  `burstDamage`. La rampe pression/puissance vaut 0 au palier 1 et devient
  pleine au palier 81 ; le boss final 500 reçoit la pression pleine.
- **Build réel au combat** : `atk`, `maxHp`, `vit`, `crit`, `critDamage`,
  `regen`, `lifesteal`, `damageReduction`, `bossDamage`.
- **Ennemi** : `enemyHp`, `enemyAtk`, `enemyIntervalMs`, `modifier`, `ability`.
- **Progression** : `levelHistory` et `days[].levelStart/levelEnd`.
- **Par palier** : `floorStats` pour les taux de victoire et les coûts cumulés.
- **Replis** : `retreats` à la racine du rapport, et `floorStats[].losses` /
  `days[].losses` pour les défaites. Une défaite accorde 25 % de l’XP du combat
  (`recentFights[].xpGained` reflète déjà ce montant).
- **Ténacité** : `recentFights[].tenacityStacks`, et `tenacityMax` à la racine du
  rapport. Chaque pile vaut +5 % ATQ/PV (max 5).
- **Pitié** : `recentFights[].bossPity` et `bossPity` à la racine ; −7 %/défaite,
  plafond −25 %.
- **Élites** : `floorStats[].eliteAttempts` / `eliteWins`.
- **Auto-optimisation** : `autoFusions`, `autoUpgrades`, `autoCampBuys`,
  `autoChests`, `autoHeals` dans `telemetry`, et `autoOptimize` à la racine.
- **Soin vampire** : plafonné à 3 % des PV max par seconde ; `healLifesteal`
  mesure le soin réellement rendu.

## Schéma 7 — consommables, sorts et stats gaspillées

Le schéma 7 ajoute le suivi détaillé des consommables et des sorts ; les anciens
rapports restent lisibles avec des valeurs par défaut.

### Rapport racine

- `consumableStock`, `healConsumableStock`, `combatBuffStock` : stock à l'export.
- `consumablesAcquired7d`, `consumablesUsedCombat7d`, `consumablesUsedOther7d`,
  `consumablesDaysCovered` : flux agrégés sur les 7 derniers jours disponibles.
- `guardianAttemptsRecent`, `guardianConsumablesPerAttemptRecent`,
  `guardianConsumablesPerWinRecent`, `guardianAttemptsOver2Recent`,
  `guardianWins0to1ConsumablesRecent`, `guardianDefeatConsumablesRecent`,
  `guardianWinConsumablesRecent` : **pression de consommables par tentative**
  sur les combats de gardien des `recentFights`.
- `spellsCastRecent` : sorts lancés dans les `recentFights`.
- `statCapsOverflow` : dépassements des caps effectifs (`crit`, `vit`,
  `damageReduction`, `lifesteal`, `bossDamage`, `critDamage`) pour le build courant.
- `autoConsumableBuys` : cumul des achats automatiques de consommables.

### Combats et jours

- `FightSample` : `consumableUses` (compteur complet par id, non tronqué),
  `consumableTotal`, `consumableHealCount`, `consumableBuffCount`, `spellsUsed`,
  `consecutiveLossesOnFloor`. La liste historique `potions` reste limitée aux
  6 derniers ids pour l'affichage.
- `DayTelemetry` : `consumablesAcquired`, `consumablesUsedCombat`,
  `consumablesUsedOther`, `goldSpentConsumables`, `spellsCast`.

## Schéma 8 — auto-optimisation et jours suivis

Le schéma 8 ajoute le diagnostic de l'auto-optimisation et fiabilise le suivi
des jours de consommables ; les anciens rapports restent lisibles avec les
valeurs par défaut (jours legacy non couverts).

### Rapport racine

- `autoHeal` : réglage `autoHeal` actif au moment de l'export.
- `autoRerolls` : cumul des relances automatiques de modificateur de gardien.
- `autoReserveGold` : réserve d'or appliquée par l'auto-optimisation (maximum
  entre `reserveGold` et 3× le coût de la prochaine amélioration de camp).
- `autoConsumableBuyBlockedByReserve` : vrai si l'auto-soin est actif, qu'un
  stock cible d'achat n'est pas atteint et que la réserve bloque l'achat.
- `autoRerollBlockedByReserve` : vrai si l'auto est active au portail, que le
  modificateur est `RÉGÉNÉRANT`/`BERSERK` non relancé et que la réserve bloque.
- `consumablesDaysCovered` : ne compte plus que les jours réellement suivis
  (`DayTelemetry.consumablesTracked = true`), pas les jours legacy migrés.
  L'alerte de dérive 7 jours exige désormais au moins 3 jours suivis.

### Combats et jours

- `BalanceTelemetry.autoRerolls` : compteur cumulé des relances automatiques.
- `DayTelemetry.consumablesTracked` : vrai pour les jours créés ou mis à jour
  par la télémétrie enrichie ; faux pour les jours anciens non retouchés.

### Nouvelles alertes

- `gardiens trop faciles` seulement au-delà de 95 % de victoires ;
  `gardiens sans pression` si >90 % avec moins de 0,8 consommable par tentative.
- `pression consommables élevée` : moyenne >1,3 par tentative, ou plus de 25 %
  des tentatives à plus de 2 consommables, ou plus de 40 % des consommables
  brûlés sur les défaites.
- `défaites coûteuses`, `dérive consommables : dépenses > revenus (7 j)`,
  `consommables de soin épuisés`.
- `auto-optimisation : stats gaspillées` quand l'auto-optimisation est active et
  qu'un dépassement significatif est détecté.

## Schéma 9 — fin figée, serments par identifiant et premier essai

Le schéma 9 accompagne l’écran de fin enrichi et son rejeu depuis les réglages.

### Rapport racine / sauvegarde

- `endingSnapshot` : bilan complet figé capturé après la résolution de la victoire au palier 500 (héros, stats, jours, télémétrie, carnet de route, collections, économie, équipement copié, gardiens 481–500, exploits avec progression verrouillée, serments, date). Il est conservé après « Continuer sans fin » et alimente le rejeu depuis les réglages ainsi que l’export HTML figé.
- `oathsCompletedById` : nombre de réussites par identifiant de serment, suivi à partir de la sauvegarde v16. Les anciennes sauvegardes conservent `oathsCompleted` (total historique) et affichent un détail partiel marqué « suivi depuis la mise à jour ».
- `telemetry.bossFirstTryFloors` : ensemble des paliers dont la première victoire a été obtenue sans défaite préalable (compteur exact posé à la première victoire, conservé même si le palier est farmé ensuite). Pour les anciennes sauvegardes, repli sur `bossAttempts[floor] == 1 && bossWinsByFloor[floor] > 0`.
- `telemetry.schema` passe à **9** et la version de sauvegarde à **16** ; les champs absents des anciens rapports prennent des valeurs par défaut.

## Confidentialité

- Tout est **local** : aucun réseau, aucune permission supplémentaire.
- Le rapport dédié n’embarque ni journal, ni inventaire, ni coffre, ni clé Garmin.
- La sauvegarde complète reste le seul fichier contenant l’état de jeu intégral.

## Compatibilité

- Schéma de télémétrie : **9**.
- Version de sauvegarde : **16**.
- Ajouts schéma 7 : `baseStats` vs `stats` (buffs actifs), `bossDpsRatio`, `bossHpPower`, `bossAtkPower`, `bossBaseHp`, `bossEstimatedTtk`, `guardianDpsRatioAvg`, `guardianHpPowerAvg`, `guardianEffectiveDpsGainPct`, `bossRecentCount`.
- Ajouts schéma 8 : `autoHeal`, `autoRerolls`, `autoReserveGold`, `autoConsumableBuyBlockedByReserve`, `autoRerollBlockedByReserve`, `DayTelemetry.consumablesTracked`.
- Ajouts schéma 9 : `endingSnapshot`, `oathsCompletedById`, `telemetry.bossFirstTryFloors` (valeurs par défaut sur les anciennes sauvegardes).
- Les anciennes sauvegardes sont complétées avec des champs vides ; les nouvelles
  sauvegardes restent lisibles par les versions qui ignorent les champs inconnus.
