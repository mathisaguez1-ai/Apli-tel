# Apli-tel

Application Android native en Kotlin qui affiche le temps passé sur chaque application pendant les 24 dernières heures.

## Fonctionnement

- Lecture des événements `UsageStatsManager` sur une fenêtre glissante de 24 heures.
- Calcul des sessions foreground/background, bornées exactement au début et à la fin de la fenêtre.
- Affichage du total par application, trié de la plus utilisée à la moins utilisée.
- Aucune donnée n’est envoyée sur le réseau : l’application ne demande aucune permission Internet.

## Configuration sur Android

1. Installez l’application.
2. Ouvrez Apli-tel et appuyez sur **Ouvrir les réglages d’accès**.
3. Autorisez **Accès à l’utilisation** pour Apli-tel, puis revenez dans l’application.

## Compilation

Ouvrez le projet avec Android Studio, ou lancez :

```bash
./gradlew testDebugUnitTest assembleDebug
```

L’APK de debug est généré dans `app/build/outputs/apk/debug/`.
