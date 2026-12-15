# RFC CALCULATOR VAULT — Audit technique

Date : 15 décembre 2026

## Résumé

Le projet Kotlin/Jetpack Compose a été extrait à la racine du dépôt. L'architecture existante est conservée : calculatrice, coffre, Room/SQLCipher, Android Keystore, archives SMS/journal d'appels, sauvegarde chiffrée, WorkManager et authentification biométrique.

## Corrections apportées

- Ajout du Gradle Wrapper 8.10.2 et d'un workflow GitHub Actions pour exécuter les tests et publier l'APK debug comme artefact.
- Remplacement de la migration Room destructive par une migration version 1 vers 2 qui crée l'historique de sauvegarde sans supprimer les enregistrements existants. Aucune migration destructive de repli n'est configurée.
- Persistance synchrone et vérifiée de la clé de base chiffrée et des paramètres PIN; les tentatives de récupération PIN partagent désormais le verrouillage progressif.
- BiometricPrompt limité aux biométries fortes. Les nouveaux exports AES-GCM nécessitent une phrase secrète de huit caractères; les erreurs de déchiffrement d'enregistrements ne sont plus converties en contenu vide.
- Export local avec un nom unique pour éviter l'écrasement d'une sauvegarde créée dans la même seconde.
- Ajout d'une icône adaptative calculatrice/coffre, avec variante monochrome Android 13+.
- Les instantanés programmés indiquent les données lues et offrent un choix « Manual Only ». La permission de notification est demandée uniquement après opt-in à un calendrier.
- Suppression des permissions et composants de rôle SMS par défaut. Le récepteur SMS ne traitait pas le contenu du message reçu et le récepteur MMS était vide; demander ce rôle pouvait compromettre la réception des messages. L'import d'archives chiffrées dans le coffre reste disponible.

## Confidentialité et stockage

- Aucun droit `INTERNET` ou `ACCESS_NETWORK_STATE` n'est déclaré.
- Les permissions SMS, journal d'appels et contacts sont demandées depuis les fonctions correspondantes du coffre.
- Les archives locales sont stockées dans Room chiffré par SQLCipher; les notes sont aussi chiffrées avec AES-GCM/Keystore. Les fichiers `.rfcvault` sont chiffrés avec AES-GCM et une clé PBKDF2.
- Les sauvegardes Android du système excluent bases de données, préférences et fichiers privés.

## Vérification et limites

- Les fichiers XML Android ont été analysés syntaxiquement.
- Le workflow GitHub Actions du 15 décembre 2026 a réussi : tests unitaires, `assembleDebug` et téléversement de l'artefact APK (run `49501701847`). L'APK téléchargé est un ZIP valide.
- Le build local n'a pas pu être achevé : les dépôts Gradle/Maven n'étaient pas joignables dans cet environnement. Le JDK 17 et le wrapper sont présents.
- Aucune installation ni validation sur un Redmi Note 11 Pro+ 5G n'a été effectuée.
- La migration 1→2 doit être exercée sur une copie d'une base réellement créée par la version 1 avant diffusion. Si Android Keystore est invalidé ou si les données applicatives sont effacées, les données locales ne sont pas récupérables sans une sauvegarde `.rfcvault` valide.
- La restauration directe vers la base SMS système n'est pas prise en charge; les messages sont restaurés dans le coffre via une sauvegarde chiffrée.
