# RFC CALCULATOR VAULT — Audit technique préliminaire

Date : 15 décembre 2026

## Résumé

Le projet contient une architecture Android Kotlin/Jetpack Compose structurée : calculatrice, écran coffre, Room/SQLCipher, Android Keystore, export chiffré, collecteurs SMS/journal d'appels et WorkManager.

**Statut : non validé pour une utilisation avec des données personnelles réelles.** L'archive a été inspectée statiquement, mais aucune compilation ni exécution sur appareil n'a été possible dans l'environnement d'audit (Android SDK et Gradle non installés, téléchargement externe indisponible).

## Points positifs constatés

- Aucun droit `INTERNET` déclaré dans `AndroidManifest.xml`.
- Le code utilise Android Keystore et AES/GCM pour protéger certaines clés et données.
- Le coffre utilise Room avec SQLCipher.
- L'export `.rfcvault` dispose d'un mécanisme de chiffrement par phrase secrète.
- Les demandes `READ_SMS` et `READ_CALL_LOG` sont lancées depuis l'interface du coffre après déverrouillage.
- Les fichiers XML principaux du manifeste et des règles de sauvegarde sont syntaxiquement valides.
- Un workflow GitHub Actions existe pour lancer les tests unitaires et produire un APK debug.

## Problèmes et risques à traiter

### Bloquant — compilation non vérifiée

Le ZIP ne contient ni `gradlew` ni `gradle/wrapper/gradle-wrapper.jar`. Le workflow GitHub installe Gradle 8.10.2 séparément et n'a donc pas besoin du wrapper, mais une compilation locale avec `./gradlew` ne fonctionnera pas telle quelle. Ajouter le wrapper officiel depuis une installation Gradle fiable ou utiliser explicitement Gradle installé.

### Élevé — migration destructive de la base

`VaultDatabase.kt` utilise `fallbackToDestructiveMigration()`. Si une future version change le schéma sans migration, Room peut supprimer la base existante et donc les archives locales. Avant diffusion, remplacer ce comportement par des migrations Room explicites et tester les mises à niveau avec une copie de base.

### Élevé — rôle d'application SMS incomplet

Le manifeste déclare les composants nécessaires pour demander le rôle SMS par défaut. Cependant, `SmsDeliverReceiver` déclenche une synchronisation de lecture, et `WapPushDeliverReceiver` est vide. Le traitement complet attendu d'une application SMS par défaut n'est pas démontré. Ne pas demander le rôle SMS par défaut et ne pas utiliser la fonction de restauration vers la base SMS système tant que le flux SMS complet n'a pas été implémenté et testé. Pour l'archivage personnel, privilégier la lecture autorisée via `READ_SMS` sans devenir l'application SMS par défaut.

### Moyen — permissions à justifier

`SEND_SMS` et `RECEIVE_SMS` sont déclarées alors que le parcours principal est l'archivage local. Vérifier si elles sont strictement nécessaires. Les permissions SMS et Call Log sont sensibles et soumises aux règles Android/Google Play; leur présence dans le manifeste ne garantit pas leur approbation ni leur disponibilité sur tous les appareils.

### Moyen — sauvegarde automatique en arrière-plan

`AutoBackupWorker` lit les données du téléphone même lorsque l'interface du coffre n'est pas ouverte. C'est cohérent avec une sauvegarde automatique activée par l'utilisateur, mais l'écran de réglages doit expliquer clairement cette collecte en arrière-plan et permettre de désactiver le planificateur. Vérifier le comportement après redémarrage, révocation de permissions et verrouillage du coffre.

### Moyen — récupération et perte de clé

Les données protégées par Android Keystore peuvent devenir irrécupérables si la clé est invalidée ou si les données de l'application sont effacées. Tester le scénario de restauration depuis un fichier `.rfcvault` sur une installation propre, avec la phrase secrète de sauvegarde. Ne jamais promettre une récupération sans tester ce parcours.

## Vérifications à exécuter avant diffusion

1. `gradle testDebugUnitTest` avec JDK 17, Android SDK 35 et Gradle 8.10.2.
2. `gradle assembleDebug` puis installation de l'APK sur le Redmi Note 11 Pro+ 5G.
3. Tester la création du PIN, les tentatives incorrectes, la récupération et le verrouillage automatique.
4. Tester les autorisations SMS/Call Log accordées, refusées puis révoquées.
5. Tester l'archivage local, les doublons, l'export chiffré et l'import sur une installation propre.
6. Tester le comportement hors ligne et vérifier qu'aucune donnée ne quitte l'appareil.
7. Tester les mises à jour avec une base contenant déjà des archives, après mise en place de migrations Room.

## Conclusion

Le projet est une base de développement prometteuse, mais le ZIP seul ne prouve pas que l'APK compile, que toutes les fonctions fonctionnent ou que la restauration SMS est sûre. Ne pas y importer des messages ou journaux d'appels sensibles avant compilation, tests sur appareil et correction des points élevés ci-dessus.
