# Évolution des objets — variante B

> **Statut : implémentée dans le code de développement (04/12/2026), pas encore publiée.**
> Date : 04/12/2026.

## 1. Principe

La variante B supprime les plafonds de butin hérités de l'ancien contenu
1–100 et applique une seule courbe de puissance de 1 à 500.

```text
powerScale(f) = min(16 ; 1 + 0,055 × (f − 1))
```

Elle est utilisée pour les statistiques **et** la valeur de puissance des
objets.

Le prix marchand est indexé sur la puissance et sur l'or d'un monstre normal :

```text
referenceValue(f) = valeur d'un objet rare moyen au palier f
prixMarchand = max(
    1,5 × valeurPuissance,
    0,50 × orMonstre(f) × (valeurPuissance / referenceValue(f))
)
valeurVente = max(valeurPuissance ; 0,40 × prixMarchand)
```

La limite d'amélioration devient continue :

```text
maxUpgradeLevels(f) = 20 + arrondi(0,04 × f)
```

## 2. Courbe de puissance

| Palier | Ancienne échelle | Variante B | Gain |
|---:|---:|---:|---:|
| 10 | ×1,50 | ×1,50 | identique |
| 50 | ×3,69 | ×3,69 | identique |
| 100 | ×6,00 | ×6,45 | +7 % |
| 200 | ×11,95 | ×11,95 | identique |
| 300 | ×12,00 | ×16,00 | +33 % |
| 500 | ×12,00 | ×16,00 | +33 % |

Un objet 200 reste 8× plus fort qu'un objet 10 ; un objet 500 devient 1,34×
plus fort qu'un objet 200.

## 3. Simulation

Matrice : `passif_plus`, `passif_auto_game`, `normal`, `optimise`, `hyper`
× 5 000 / 15 000 pas × **6 graines**. La baseline utilise l'échelle de butin
actuelle du jeu (×6 avant 101, ×12 après), corrigée dans le simulateur. La
variante B est testée avec le plafond ×16.

| Profil | Pas/j | Jours avant | Jours après | Replis avant | Replis après |
|---|---:|---:|---:|---:|---:|
| Passif + coffres | 5 000 | 147,5 | **139,4** | 348,5 | **170,5** |
| Passif + coffres | 15 000 | 53,3 | **47,2** | 642 | **274** |
| Passif + auto-jeu | 5 000 | 156,3 | **139,4** | 507,5 | **173,5** |
| Passif + auto-jeu | 15 000 | 51,0 | **48,4** | 491 | **339** |
| Normal | 5 000 | 197,9 | **155,5** | 1 170 | **412** |
| Normal | 15 000 | 59,1 | **51,2** | 910 | **416** |
| Optimise | 5 000 | 175,2 | **152,5** | 384 | **130** |
| Optimise | 15 000 | 56,1 | **51,0** | 373 | **164** |
| Hyper | 5 000 | 174,7 | **172,9** | 80 | **16** |
| Hyper | 15 000 | 58,5 | 58,5 | 150,5 | **66** |

Agrégat :

- **56/60 parties terminées avant, 60/60 après** ;
- palier médian à J30 : 188 → 186 ;
- palier médian à J60 : 324 → 316 ;
- palier médian à J100 : 424 → 420 ;
- progression plus rapide de **4 à 21 %** selon le profil ;
- replis encore réduits de **50 à 80 %** ;
- or gagné légèrement inférieur, car moins de combats de farm.

## 4. Lecture

- L'early/mid game est pratiquement inchangé.
- La variante B ×16 termine les 60 parties, contre 56/60 avant.
- Elle accélère surtout les profils qui souffraient de l'attrition
  (`normal`, `optimise`, `passif_plus`, `passif_auto_game`).
- Les replis restent présents : 412 pour `normal` contre 1 170 avant, 130 pour
  `optimise` contre 384, 170 pour `passif_plus` contre 348.
- `hyper` reste très confortable (16 replis), mais c'est déjà le profil qui
  cassait le moins.
- Le cap ×16 est le compromis retenu ; ×20 et au-delà suppriment trop
  d'attrition.

## 5. Réglage du plafond de puissance

Le plafond de ×30 rend les hauts paliers trop confortables. Des passes exploratoires à 3 graines sur ×24, ×20, ×16 et ×14 donnent :

| Plafond | Jours médians | Replis médians |
|---:|---:|---:|
| ×12 (actuel) | 100,2 | 262 |
| ×14 | 104,5 | 353 |
| ×16 | 98,2 | 220 |
| ×20 | 96,1 | 129 |
| ×24 | 96,2 | 126 |
| ×30 | 96,6 | 126 |

Lecture :

- ×30, ×24 et ×20 sont pratiquement équivalents : le seuil est entre ×12 et
  ×20, pas entre 20 et 30.
- ×16 reste proche du temps actuel (98,2 vs 100,2 jours) et conserve des
  replis (220 vs 262), tout en donnant un vrai gain de puissance aux objets
  de haut palier.
- ×14 est trop instable sur cette passe (un outlier à 1 923 replis) et ne
  restaure pas clairement la difficulté.
- ×20 et au-delà suppriment une grande partie de l'attrition.

## 6. Recommandation

Adopter la variante B avec :

- `powerScale = min(16 ; 1 + 0,055 × (f − 1))` ;
- prix marchand indexé sur l'or des monstres, indépendant du plafond ;
- niveaux d'amélioration continus 20 → 40.

Le prix reste indexé sur la puissance et l'économie ; seul le plafond de
combat est abaissé. Les paliers 1–200 restent inchangés.

Alternative : ×18 si les objets de fin de jeu paraissent encore trop faibles.
La passe 6 graines confirme ×16 ; il reste à valider sur appareil.
