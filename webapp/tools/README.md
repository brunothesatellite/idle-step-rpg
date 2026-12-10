# Outils webapp

Scripts autonomes du chantier webapp. Aucun fichier hors de `webapp/` n'est
modifié ; les sources Kotlin du moteur Android sont lues en lecture seule.

| Script | Rôle |
|---|---|
| `export_web_data.py` | Extrait le contenu des `.kt` du moteur et écrit `webapp/js/data/*.json`. |
| `validate_web_data.py` | Valide les JSON (schéma, comptages, IDs, références, encodage). |

## Commandes

```bash
python webapp/tools/export_web_data.py     # régénère webapp/js/data
python webapp/tools/validate_web_data.py   # contrôle le résultat
```

Les scripts remontent depuis leur propre emplacement vers la racine du dépôt :
ils fonctionnent quel que soit le répertoire courant (cwd). Prérequis :
Python 3.10+, bibliothèque standard uniquement.

Voir `webapp/js/data/README.md` pour le schéma des fichiers et les écarts
constatés par rapport au plan.
