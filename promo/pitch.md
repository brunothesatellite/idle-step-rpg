# Pitch — La Marche des Âmes

## Titre pour Reddit

**RPG de marche sous Android où vos pas sont la seule ressource (gratuit, sans pub ni achats, sans IA, open source)**

## Texte principal (Reddit / Facebook)

Salut,

Je suis quelqu'un qui marche (un peu) et surtout qui court (beaucoup). Ancien développeur, je continue à bricoler diverses applications et jeux sur mon temps libre. Depuis un moment je cherchais un truc mélant course à pied / marche et jeu (genre Stepcraft pour les connaisseurs). Une sorte de jeu de rôle basé sur les pas que je fais chaque jour. J'ai fini par coder **La Marche des Âmes** (DungeonStep) : un RPG pixel art un peu (carrément) old-school où vous suivez un héro (Kaelen) qui combat dans un donjon infini. Sauf que sa seule ressource, ce sont **vos pas** !

Le principe est simple : **pas de pas, pas de progression**. Pas de pub, d'achat, de partage Instagram ou je ne sais quoi pour récupérer des pas. Le seul moyen ce sont vos vrais pas, dans votre vraie vie, même s'il fait moche dehors. Kaelen avance quand vous marchez, court quand vous courez, et s'arrête quand vous vous arrêtez. Les pas remplissent une réserve ; cette réserve sert à marcher dans le donjon, à lancer les combats, à ouvrir des coffres, à farmer. Quand la réserve est vide, Kaelen finit par s'arrêter.

C'est un jeu en partie « idle » dans le sens où vous n'avez pas besoin de rester le nez dessus : vous faites votre sortie, vous revenez, Kaelen a avancé (il consomme hors ligne un fraction des pas que vous avez effectué pour avancer et combattre seul), vous équipez, vous améliorez votre équipement / personnage, vous repartez. Mais ce n'est pas un jeu qui tourne tout seul : sans vos pas, il ne se passe rien. Et parfois il vaut mieux passer du temps à améliorer votre équipement pour progresser plus vite.

Ce que je voulais, et ce que je veux garder :

- **Pas de publicité.** (bien que Franck Leboeuf qui veut vendre votre voiture m'aurait fait marrer dans le jeu)
- **Pas d'achats in-app.** Tout est gratuit, et tout le restera, je suis un (presque) vieil imbécile qui a connu l'aube d'internet et qui croit encore au partage sans rémunération.
- **Pas de collecte de données.** L'appli n'a pas de serveur à elle, pas de compte chez moi, pas d'analytics. Les pas sont lus localement sur votre téléphone (Santé Connect), ou via votre source Garmin (clé API Garmin personnelle à fournir à l'application) si vous choisissez cette option. Rien n'est revendu (mentions complètes ici : [Politique de confidentialité — DungeonStep).](https://brunothesatellite.github.io/idle-step-rpg/privacy/)
- **Le code est entièrement disponible** sur GitHub. Vous pouvez lire, compiler, modifier, auditer (et corriger mes bugs !), forker.

Note sur l'utilisation de l'IA
- **Pas de contenu visuel généré par IA.** Tout est issue d'une librairie de Pixel Arts sous CC (voir https://github.com/brunothesatellite/idle-step-rpg/blob/main/LICENSES.md)
- **Pas d'audio généré par IA.** Tout est généré procéduralement par scripts
- **Pas de texte généré par IA.** J'ai écris le lore, le synopsis. Les noms de monstres traduits par Google Translate ont été vérifiés manuellement (mais il peut y avoir des erreurs)
- **Les spécifications fonctionnelles ne sont pas générées par IA.** J'écris moi même les spécifications fonctionnelles, logicielles, les règles et mécanique du jeu
- **Le code est en partie généré par IA.** J'écris mon code  en m'aidant d'IA (VS Code / Opencode / Orca), principalement pour les aspects IHM, Android / Kotlin n'étant pas mon coeur de métier
- **Les tests unitaires et la CI sont intégralement générés par IA.** 
- **Les scénarios de tests fonctionnels et les tests de bout-en-bout, smoke test, etc. sont fait manuellement.** Car comme on dit, la confiance n'exclut pas le contrôle...
- **La documentation utilisateur est générée par IA.** Le manuel utilisateur, le guide complet, le résumé des règles. Oui, j'avoue c'est tellement pratique de mettre ça à jour automatiquement
- **La vidéo de présentation a été montée par IA.** L'IA a servi au montage (assemblage des clip, synchronisation du texte avec l'audio) de la vidéo de présentation. 

Au départ, c'était un projet perso pour moi pour me marrer et quelques amis coureurs. Ça a bien grandi, et je suis content de pouvoir le partager plus largement. Je ne gagne rien dessus (je ne suis pas prêt de rembourser les 25€ nécessaires à l'ouverture du compte Google Play Store); si ça vous amuse, c'est déjà beaucoup.

Deux façons de l'installer :

- **Play Store** : https://play.google.com/store/apps/details?id=com.brunothesatellite.idlesteprpg
- **GitHub** (APK à installer manuellement, en sideloading ; Android vous affichera un avertissement, c'est normal) : https://github.com/brunothesatellite/idle-step-rpg/releases/latest

La version GitHub est mise à jour **plus souvent** que celle du Play Store (la validation d'une application sur le Play Store étant plus longue, je publie dessus bien moins régulièrement que sur Github).

Le projet et le code : https://github.com/brunothesatellite/idle-step-rpg

Une vidéo de présentation : https://www.youtube.com/shorts/E51AA6Y6Rg8

L'appli demande **Android 14 ou plus**. Si vous testez, n'hésitez pas à me dire ce qui vous plaît ou ce qui vous bloque. Je suis surtout curieux de savoir si la difficulté est bien dosée et que vous ne rencontrez pas de mur (j'ai fait de loooooongues simulations...)

Bonnes marches, bonnes courses !

## Version courte (groupes Facebook / posts rapides)

Salut,

Je vous partage un projet perso : **La Marche des Âmes**, un RPG pixel art où vos pas sont la seule ressource. Pas de pas, pas de progression ; pour faire avancer Kaelen (le héro), il faut marcher ou courir. C'est gratuit, **sans pub, sans achat in-app, sans contenu généré par IA (mais le dev a été assisté par IA : Opencode/Orca) et sans collecte de données**. Le code est open source.

Ca fonctionne sous Android 14+. Vous pouvez l'installer depuis le Play Store (https://play.google.com/store/apps/details?id=com.brunothesatellite.idlesteprpg) ou depuis GitHub en sideloading (https://github.com/brunothesatellite/idle-step-rpg/releases/latest). La version GitHub est mise à jour plus souvent. Le projet : https://github.com/brunothesatellite/idle-step-rpg

La déclaration concernant la (non) utilisation de vos données : [Politique de confidentialité — DungeonStep).](https://brunothesatellite.github.io/idle-step-rpg/privacy/)

Vidéo de présentation : https://www.youtube.com/shorts/E51AA6Y6Rg8

Si vous testez, je suis preneur de vos retours.

Note sur l'utilisation de l'IA
- **Pas de contenu visuel généré par IA.** Tout est issue d'une librairie de Pixel Arts sous CC (voir https://github.com/brunothesatellite/idle-step-rpg/blob/main/LICENSES.md)
- **Pas d'audio généré par IA.** Tout est généré procéduralement par scripts
- **Pas de texte généré par IA.** J'ai écris le lore, le synopsis. Les noms de monstres traduits par Google Translate ont été vérifiés manuellement (mais il peut y avoir des erreurs)
- **Les spécifications fonctionnelles ne sont pas générées par IA.** J'écris moi même les spécifications fonctionnelles, logicielles, les règles et mécanique du jeu
- **Le code est en partie généré par IA.** J'écris mon code  en m'aidant d'IA (VS Code / Opencode / Orca), principalement pour les aspects IHM, Android / Kotlin n'étant pas mon coeur de métier
- **Les tests unitaires et la CI sont intégralement générés par IA.** 
- **Les scénarios de tests fonctionnels et les tests de bout-en-bout, smoke test, etc. sont fait manuellement.** Car comme on dit, la confiance n'exclut pas le contrôle...
- **La documentation utilisateur est générée par IA.** Le manuel utilisateur, le guide complet, le résumé des règles. Oui, j'avoue c'est tellement pratique de mettre ça à jour automatiquement
- **La vidéo de présentation a été montée par IA.** L'IA a servi au montage (assemblage des clip, synchronisation du texte avec l'audio) de la vidéo de présentation.
  
## Captures (dans ce dossier)

- `capture-principale.png` — l'écran principal avec un combat
- `capture-combat.png` — le donjon, Kaelen, les combats et les dégâts.
- `capture-equipement.png` — l'écran d'équipement, « Équiper le meilleur » et le butin juste en dessous.
- `capture-atelier.png` — l'atelier d'amélioration : niveau suivant, comparaison et coût.
- `composition.png` — trois captures réunies, prête à poster.

## Version anglaise

Le pitch et les visuels anglais sont dans [`en/`](en/).

