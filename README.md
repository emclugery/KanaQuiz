# KanaQuiz

C'est une application Android d'apprentissage du japonais un peu comme Duolingo (hiragana, katakana et kanji), réalisée dans le cadre des TP Android de l'ENSSAT.

On peut y parcourir les caractères avec leur prononciation, faire des quiz à choix multiples qui alimentent un **grade** sur 100 avec un graphique de progression, et affronter d'autres joueurs en **battle**, soit à deux sur le même téléphone, soit **en ligne** en rejoignant une room.

## Télécharger l'APK

**[https://github.com/emclugery/KanaQuiz/raw/master/apk/KanaQuiz.apk](apk/KanaQuiz.apk)** : APK prêt à installer (Android 7.0 ou plus récent).

Pour l'installer sur un téléphone, ouvre le fichier et autorise l'installation depuis des sources inconnues si Android le demande. Depuis un ordinateur, on peut aussi lancer `adb install apk/KanaQuiz.apk`.

Identifiant de l'application : `fr.enssat.kanaquiz.agrosboi_eclugery`.

---

## Sommaire

- [Prérequis](#prérequis)
- [Récupérer le projet](#récupérer-le-projet)
- [Configuration (`local.properties`)](#configuration-localproperties)
- [Lancer l&#39;application depuis Android Studio](#lancer-lapplication-depuis-android-studio)
- [Lancer l&#39;application en ligne de commande](#lancer-lapplication-en-ligne-de-commande)
- [Lancer les tests](#lancer-les-tests)
- [Structure du projet](#structure-du-projet)
- [Technologies utilisées](#technologies-utilisées)
- [Générer l&#39;APK](#générer-lapk)
- [Problèmes fréquents](#problèmes-fréquents)
- [Utilisation de l'IA](#utilisation-de-lia)
- [Crédits](#crédits)
- [Auteurs](#auteurs)

---

## Prérequis

| Outil                 | Version                                     | Remarque                                                              |
| --------------------- | ------------------------------------------- | --------------------------------------------------------------------- |
| Android Studio        | version récente compatible avec **AGP 9.4** | Il fournit le SDK Android et l'émulateur.                             |
| Android SDK           | **API 37** (compileSdk / targetSdk)         | À installer via _Tools → SDK Manager_.                                |
| JDK                   | **25** pour le démon Gradle                 | Téléchargé automatiquement par Gradle (toolchain _foojay_) si absent. |
| Gradle                | 9.6.0                                       | Inutile de l'installer : le wrapper `gradlew` est fourni.             |
| Appareil ou émulateur | **Android 7.0 (API 24) minimum**            |                                                                       |

Pour profiter de toutes les fonctionnalités :

- **Connexion Internet** : obligatoire pour la _Battle en ligne_, et au premier build pour télécharger les dépendances.
- **Voix japonaise pour la synthèse vocale** : sans elle, les boutons « Écouter » n'ont aucun effet. Sur l'appareil, va dans _Paramètres → Accessibilité / Système → Synthèse vocale → Moteur Google → Installer les données vocales → Japonais_.

## Récupérer le projet

```bash
git clone <url-du-dépôt> KanaQuiz
cd KanaQuiz
git checkout master      # branche de développement
```

> Le dossier à ouvrir dans Android Studio est **la racine `KanaQuiz/`**, celle qui contient `settings.gradle.kts` et `gradlew`. Il ne faut pas ouvrir le sous-dossier `app/`.

## Configuration (`local.properties`)

À la racine du projet (dans `KanaQuiz/`, à côté de `settings.gradle.kts`), le fichier `local.properties` doit contenir ces trois lignes :

```properties
sdk.dir=
battle.clientId=fr.enssat.kanaquiz.agrosboi_eclugery
battle.clientSecret=
```

| Clé                   | Valeur à mettre                                                                                                                                                                                                                                           |
| --------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `sdk.dir`             | Chemin du SDK Android sur ta machine, par exemple `/home/<utilisateur>/Android/Sdk` sous Linux ou `C\:\\Users\\<utilisateur>\\AppData\\Local\\Android\\Sdk` sous Windows. Android Studio remplit cette ligne tout seul à la première ouverture du projet. |
| `battle.clientId`     | Identifiant de l'application sur le serveur de battle en ligne : `fr.enssat.kanaquiz.agrosboi_eclugery`.                                                                                                                                                  |
| `battle.clientSecret` | Mot de passe du serveur de battle en ligne, fourni par l'enseignant. **Ne jamais le commiter.**                                                                                                                                                           |

Ce fichier n'est **pas versionné** (il est dans le `.gitignore`), parce qu'il contient un chemin propre à chaque machine et le mot de passe du serveur. Après un `git clone`, il faut donc le créer ou le compléter à la main.

Au build, `battle.clientId` et `battle.clientSecret` sont injectés dans `BuildConfig.BATTLE_CLIENT_ID` et `BuildConfig.BATTLE_CLIENT_SECRET` pour pré-remplir l'écran de connexion de la _Battle en ligne_. Après avoir modifié ces valeurs, il faut recompiler l'application. S'ils sont vides, l'application compile quand même, et on peut taper les identifiants directement dans l'écran de connexion.

## Lancer l'application depuis Android Studio

1. _File → Open…_ puis sélectionner le dossier `KanaQuiz/`.
2. Attendre la fin de la **synchronisation Gradle** (barre en bas de la fenêtre). Le premier passage télécharge les dépendances et peut prendre quelques minutes.
3. Choisir un appareil dans la barre d'outils : un émulateur (_Device Manager → Create device_, image système API 24 ou plus) ou un téléphone branché en USB avec le _débogage USB_ activé.
4. Sélectionner la configuration **`app`** et cliquer sur **Run** (bouton triangle vert).

## Lancer l'application en ligne de commande

Toutes les commandes se lancent **depuis la racine `KanaQuiz/`**. Sous Windows, remplacer `./gradlew` par `gradlew.bat`.

```bash
# Compiler l'APK de debug
./gradlew assembleDebug
# → l'APK est généré dans app/build/outputs/apk/debug/app-debug.apk

# Compiler et installer directement sur l'appareil / l'émulateur connecté
./gradlew installDebug

# Lancer l'application une fois installée
adb shell am start -n fr.enssat.kanaquiz.agrosboi_eclugery/.MainActivity
```

## Lancer les tests

Le projet contient deux dossiers de tests, ce qui est la structure standard d'un projet Android :

| Dossier                | Type                    | Où ça s'exécute                             | Commande                         |
| ---------------------- | ----------------------- | ------------------------------------------- | -------------------------------- |
| `app/src/test/`        | Tests unitaires (JUnit) | Sur l'ordinateur (JVM)                      | `./gradlew test`                 |
| `app/src/androidTest/` | Tests instrumentés      | Sur un appareil ou un émulateur **démarré** | `./gradlew connectedAndroidTest` |

- **Tests unitaires** : `BattleProtocolTest` vérifie l'encodage et le décodage des messages JSON de la battle en ligne.
- **Tests instrumentés** (demandés au TP 2) : `GradeStatsTest` écrit des résultats factices dans la base Room, puis vérifie le calcul du grade et l'affichage du graphique de progression. `CleanFakeResultsTest` supprime ces résultats factices sans toucher aux vrais.

> **Attention :** `GradeStatsTest` laisse ses résultats factices en base, pour qu'on puisse voir la courbe dans l'application. Lance `CleanFakeResultsTest` ensuite pour les retirer. Depuis Android Studio : clic droit sur la classe → _Run_.

Les rapports HTML sont générés dans `app/build/reports/`.

## Structure du projet

```
KanaQuiz/
├── build.gradle.kts              # Configuration Gradle commune
├── settings.gradle.kts           # Déclare le module :app
├── gradle/libs.versions.toml     # Catalogue des versions des dépendances
├── local.properties              # (non versionné) SDK + identifiants battle
└── app/
    ├── build.gradle.kts          # Configuration du module (SDK, dépendances, BuildConfig)
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml
        │   ├── res/raw/
        │   │   ├── kana_data.json        # Hiragana et katakana + romaji
        │   │   └── kanji_jouyou.json     # 2 136 kanji jōyō (sens, lectures, grade)
        │   └── java/fr/enssat/kanaquiz/agrosboi_eclugery/
        │       ├── MainActivity.kt       # Point d'entrée
        │       ├── data/
        │       │   ├── model/            # Kana, Kanji, DTO JSON
        │       │   ├── repository/       # Lecture des JSON, accès aux résultats
        │       │   ├── db/               # Base Room (résultats de quiz)
        │       │   └── remote/           # Socket.IO + protocole de la battle en ligne
        │       ├── domain/
        │       │   ├── quiz/             # Génération des questions
        │       │   └── stats/            # Calcul du grade et de la progression
        │       ├── ui/
        │       │   ├── screens/          # Écrans Compose + ViewModels
        │       │   ├── components/       # Carte de caractère, graphique, contenu de quiz
        │       │   └── theme/
        │       └── utils/TtsManager.kt   # Synthèse vocale japonaise
        ├── test/                         # Tests unitaires (JVM)
        └── androidTest/                  # Tests instrumentés (appareil)
apk/KanaQuiz.apk                          # APK prêt à installer
```

## Technologies utilisées

- **Kotlin 2.2** et **Jetpack Compose** (Material 3) pour l'interface
- **ViewModel** (AndroidX Lifecycle) pour l'état des écrans
- **Room** (avec KSP) pour enregistrer les résultats de quiz
- **kotlinx.serialization** pour lire les fichiers JSON et encoder les messages réseau
- **Socket.IO client** pour la battle en ligne
- **TextToSpeech** d'Android pour la prononciation

## Générer l'APK

L'APK fourni dans `apk/` est une version **debug** : elle est signée automatiquement avec la clé de debug d'Android Studio et s'installe directement. Pour le régénérer après une modification :

```bash
./gradlew assembleDebug
mkdir -p apk
cp app/build/outputs/apk/debug/app-debug.apk apk/KanaQuiz.apk
```

Le dossier `build/` est ignoré par Git, d'où la copie dans `apk/`. Pour que les identifiants de la battle en ligne soient pré-remplis dans l'APK, `local.properties` doit les contenir au moment du build.

## Problèmes fréquents

**« SDK location not found »** : `local.properties` n'existe pas ou ne contient pas `sdk.dir`. Ouvre le projet une fois dans Android Studio, ou crée le fichier à la main (voir [Configuration](#configuration-localproperties)).

**Les boutons « Écouter » ne font rien** : la voix japonaise n'est pas installée sur l'appareil (voir [Prérequis](#prérequis)).

**Battle en ligne : « clientId / clientSecret manquants » ou « Authentification refusée »** : les identifiants sont vides ou faux. Renseigne-les dans `local.properties` puis recompile, ou tape-les directement dans l'écran de connexion.

**Battle en ligne : « Connexion impossible »** : vérifie que l'appareil a accès à Internet. Sur émulateur, le réseau de l'ordinateur doit aussi être disponible.

## Utilisation de l'IA

On a utilisé l'IA (surtout Claude) pendant le projet, mais pas pour tout. La plus grande partie de l'appli, on l'a codée nous-mêmes. L'IA nous a aidés sur quelques points :

- corriger des erreurs de build Gradle ;
- écrire les tests du TP 2 (`GradeStatsTest` et `CleanFakeResultsTest`) ;
- faire l'écran de correction à la fin d'un quiz ;
- rédiger ce README.

À chaque fois, on a relu et compris le code avant de le garder, et on l'a testé sur émulateur et sur téléphone. Les grands choix du projet (organisation du code, calcul du grade, fonctionnement de la battle) viennent de nous. Le protocole de la battle en ligne a été décidé avec toute la promo.
