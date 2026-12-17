# AmethysteSpawners

Plugin Paper **1.21.11** (Java 21) : spawners custom avec piles de mobs, raretés, spawners aléatoires.

## Compiler le jar avec GitHub (rien à installer)

1. Crée un dépôt GitHub (vide ou existant).
2. Glisse-dépose **le contenu** de ce dossier dans la page *Add file → Upload files* du dépôt,
   **y compris le dossier `.github`** (sur Mac : `Cmd + Maj + .` dans le Finder pour afficher les dossiers cachés).
   Ou en ligne de commande : `git add . && git commit -m "v1" && git push`.
3. Onglet **Actions** : le workflow *Build* se lance tout seul à chaque envoi.
4. Quand il est vert, ouvre l'exécution → section **Artifacts** → télécharge `AmethysteSpawners`
   (un zip contenant `AmethysteSpawners-1.2.0.jar`).
5. Mets le jar dans `plugins/` du serveur et redémarre.

Release automatique : crée un tag `v1.1.0` (`git tag v1.1.0 && git push --tags`) et le jar est
attaché à une Release GitHub.

En local : `mvn clean package` → jar dans `target/`.

## Fonctionnement

- Le spawn vanilla de **tous** les spawners est annulé. Le plugin prend le relais.
- Toutes les 5 s, chaque spawner proche d'un joueur (2 chunks) cherche un bloc libre dans 4 blocs
  (sans condition de lumière ni de sol) et y fait apparaître un mob **sans IA mais avec physique**
  (gravité, recul, poussée par les joueurs et l'eau).
- Si une pile du même type existe dans 10 blocs, le mob est ajouté à la pile (compteur affiché
  au-dessus). Chaque mob garde ses variantes (couleur de mouton...) et réapparaît à la mort du précédent.
- Quand plus aucun spawner actif n'est à portée d'un joueur, les piles sont détruites.
- Les piles vivent uniquement en mémoire. L'id du spawner est stocké dans le bloc spawner lui-même
  (pas de base de données).

## Commandes (permission `amethystespawners.admin`)

| Commande | Effet |
| --- | --- |
| `/spawners give <joueur> <id> [quantité]` | Donne un spawner ou un spawner aléatoire |
| `/spawners list` | Liste les ids |
| `/spawners reload` | Recharge `config.yml` |

## Configuration

Tout est dans `plugins/AmethysteSpawners/config.yml` : réglages du moteur, raretés (en-tête, étoiles,
décalage, tooltip), spawners (nom, rareté, poids, matériau, item model, custom model data, lore)
et spawners aléatoires (global ou par rareté, avec message si le pool est vide).

Les glyphes ItemsAdder (`:commun:`, `:etoiles_rare:`...) sont convertis automatiquement si ItemsAdder est installé.

## À tester en jeu au premier lancement

- Recul et poussée d'un mob de pile (`setAware(false)`).
- Variantes d'une pile : plusieurs moutons de couleurs différentes, tuer le visible, vérifier le suivant.
- Rendu des glyphes et du tooltip sur un spawner (rareté, étoiles, décalage).
- Pose d'un spawner de base `PAPER` (clic droit sur un bloc).
- La rareté `admin` n'est pas utilisable tant que le glyphe et le tooltip orange ne sont pas dans le pack.

## Ramassage des spawners (v1.1.0)

Casser un spawner avec une pioche **Toucher de soie** le récupère sous forme d'item (identique à `/spawners give` :
nom, rareté, lore). La pioche doit avoir au moins `pickup.min-durability` de durabilité restante (50 par défaut) et
perd `pickup.durability-cost` (50) à chaque spawner. Sinon la casse est annulée et le message
`pickup.not-enough-durability-message` est envoyé. Tout se règle dans la section `pickup:` de `config.yml`.

## Correctifs de mobs (v1.2.0)

Section `mob-fixes` de `config.yml` (lue au démarrage uniquement, pas par `/spawners reload`) :

- **`fluid-push`** : les mobs sans physique de fluide en vanilla (poissons, calmars, dauphins, gardiens...) sont
  poussés par le courant de l'eau, avec le même calcul que le vanilla. Types, force et intervalle réglables.
- **`spawn-safety`** : un mob dont la hitbox chevauche des blocs à son apparition (araignées, piglins zombifiés...)
  est déplacé vers la position libre la plus proche. S'il n'y en a pas, il est supprimé (`on-failure: KEEP` pour le garder).
  Les œufs de spawn, distributeurs et commandes sont ignorés par défaut ; le shulker est exclu.

Sans la section dans `config.yml`, les valeurs par défaut du code s'appliquent.
