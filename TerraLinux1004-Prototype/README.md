# TerraLinux1004 Prototype 0.1

Prototype Android (minSdk 23) d'un bureau tactile en mode portrait.

## Inclus
- Bureau plein écran avec cible 800 x 1280 (la densité et la taille réelles restent celles de l'appareil).
- Barre de navigation tactile.
- Lanceur d'applications de démonstration.
- Terminal simulé (`help`, `uname`, `gpu`, `clear`).
- Surface `GLSurfaceView` demandant un contexte OpenGL ES 3.x.

## Important
Le terminal est volontairement simulé : il n'exécute pas de commandes shell et ne fournit pas un environnement Linux.
L'application ne demande aucun accès root et n'ouvre pas directement `/dev/mali0`.
Le `EGLContextFactory` demande explicitement un contexte OpenGL ES 3.1 via `EGL_KHR_create_context`, puis retombe sur ES 3.0 si cette demande échoue. La version effective et le renderer sont journalisés sous le tag `TerraLinux1004` et doivent être vérifiés sur l'appareil.
La version initiale est un squelette fonctionnel à compiler et tester, pas un APK précompilé.

## Compilation
- Android Studio récent
- JDK 17
- Android SDK 34
- Gradle 8.2+ (wrapper à générer avec Android Studio ou `gradle wrapper`)

Ouvrir ce dossier dans Android Studio, synchroniser Gradle, puis lancer `app` sur l'appareil Android.
