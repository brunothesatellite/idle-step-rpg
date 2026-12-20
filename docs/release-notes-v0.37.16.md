# DungeonStep - La Marche des Âmes v0.37.16

> Inventaire repensé : un écran INVENTAIRE plein écran à deux onglets, partagé avec le tableau de bord et accessible depuis le HUD ou le camp.

## Inventaire plein écran à deux onglets

- **Écran INVENTAIRE** : l'ancien plein écran SAC devient INVENTAIRE avec deux onglets, **Équipement** et **Consommables**. Le bouton **Ouvrir en plein écran** de l'onglet Inventaire (icône d'agrandissement en haut à droite) ouvre la section active : Équipement depuis l'onglet Équipement, Consommables depuis l'onglet Consommables.
- **Tableau de bord et plein écran partagent** la section active, le tri, les filtres et l'ouverture du coffre ; la position de défilement reste propre à chaque surface. L'onglet Équipement reprend les six emplacements, le butin, les filtres et le coffre de camp ; l'onglet Consommables reprend les soins, les buffs et les effets actifs.
- **Accès rapides** : le bouton **SAC** du HUD ouvre directement l'inventaire sur l'onglet **Consommables**. Au camp, **INVENTAIRE** ouvre l'onglet **Équipement** et **POTIONS** l'onglet **Consommables**, par-dessus le camp ; fermer l'inventaire ramène au camp.
- **Navigation** : le plein écran reste sous les fiches objet et de coffre, gèle la marche et la synchronisation, et conserve l'onglet, le tri et les filtres en revenant d'une fiche.

## Documentation et captures

- **Vocabulaire harmonisé FR/EN** : inventaire, équipement et sac (`GLOSSARY.md`, guide complet, manuel, `docs/consommables.md`).
- **Captures actualisées FR/EN** : onglet Inventaire du tableau de bord (bouton Ouvrir en plein écran visible), onglet Consommables, écran INVENTAIRE plein écran sur Équipement et sur Consommables ; copies alignées dans le manuel et les assets embarqués.
- Guide complet et manuel régénérés (badges de version 0.37.16).

## Données et compatibilité

- **Sauvegarde v15** inchangée, aucune migration ; télémétrie **schéma 8** inchangée.
- **Règles et équilibrage inchangés** : gardiens, butin, consommables, auto-ration, modificateurs.
- **397 tests** unitaires (23 suites), lint Android OK, encodage propre, constantes (110 / 141) et documents alignés.
- Même `applicationId` (`com.brunothesatellite.idlesteprpg`) et même clé release (`CN=La Marche des Ames`) : mise à jour croisée Play ↔ GitHub sans perte de données.

## Installation

- **APK** : `La-Marche-des-Ames-v0.37.16.apk` (Android 14+).
- **AAB** : `La-Marche-des-Ames-v0.37.16.aab` pour Play.
- SHA-256 APK : ECA51AE62A503312D4CE3C131ECACC91BABCAA9ECA4B2487196580129889B3D9
- SHA-256 AAB : E8286609D0B23A26A03EBB2A440F3F263510298EE5F77D6AC9B5905537EF1EAF
- Application sideloadée, sans publicité, sans achat intégré, sans serveur éditeur.
- Manuel du joueur : [FR](https://brunothesatellite.github.io/idle-step-rpg/manuel/) · [EN](https://brunothesatellite.github.io/idle-step-rpg/manuel/en/)

## Guide complet (spoilers)

- [Guide complet FR](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/)
- [Complete guide EN](https://brunothesatellite.github.io/idle-step-rpg/guide-complet/en/)

## Validation

- **397 / 397** tests unitaires (23 suites), lint Android OK, `check_encoding.py`, `check_constants.py` (110 / 141), `check_hero_items.py` (315/315), `check_docs.py` OK.
- Parcours de l'inventaire vérifié sur l'AVD `MarcheTest` (API 35, 1080×2400) en français et en anglais : onglet Inventaire, plein écran Équipement, onglet et plein écran Consommables.

## English summary

v0.37.16 redesigns the inventory: the dashboard **Inventory** tab and the fullscreen **INVENTORY** screen share two tabs, **Equipment** and **Consumables**, the active section, sorting, filters and the camp stash, while keeping separate scroll positions. The expand button follows the active section; the HUD **BAG** button opens Consumables directly, and at camp INVENTORY and POTIONS open the inventory over the camp. Vocabulary, full guide, manual and FR/EN screenshots are updated. Rules and balance (guardians, loot, consumables, auto-ration, modifiers), save v15 and telemetry schema 8 are unchanged. 397/397 tests, Android lint, encoding, constants and docs checks pass. SHA-256 APK : ECA51AE62A503312D4CE3C131ECACC91BABCAA9ECA4B2487196580129889B3D9. SHA-256 AAB : E8286609D0B23A26A03EBB2A440F3F263510298EE5F77D6AC9B5905537EF1EAF.

---

Journal complet : [`CHANGELOG.md`](https://github.com/brunothesatellite/idle-step-rpg/blob/main/CHANGELOG.md).
