JARVIS MOBILE — prototype 0.2

CONTENU
- Interface mobile responsive
- Suggestions de conversation
- Dictée vocale et réponses parlées
- Application Android native (WebView locale)
- Ouverture des applications installées choisies par l'utilisateur
- Accès facultatif aux notifications Android
- Réponses de démonstration (pas encore d'IA connectée)
- PWA : manifest + service worker pour installation après hébergement HTTPS

IMPORTANT
Ce prototype ne se connecte pas encore à OpenJarvis ni à un modèle IA.
Ne place jamais de clé API ou mot de passe dans les fichiers front-end.
La future connexion devra passer par un serveur sécurisé.
La version Android n'envoie aucune donnée à un serveur. Les notifications ne sont
lues qu'après activation de l'accès dans les paramètres Android et une action
explicite dans Jarvis. Android n'autorise pas le contrôle universel ou silencieux
des autres applications.

POUR CONSTRUIRE L'APPLICATION ANDROID
1. Ouvrir le dossier android/ avec Android Studio.
2. Laisser Gradle synchroniser le projet, puis construire la variante debug.
3. Exécuter `cd android && ./gradlew :app:assembleDebug`, puis installer
   android/app/build/outputs/apk/debug/app-debug.apk sur le téléphone.
4. Au premier lancement, choisir « Continuer » pour afficher la demande Android
   d’accès au microphone, puis l’écran système pour activer l’accès aux notifications.
   Ces autorisations peuvent aussi être refusées ou reportées.
5. Les notifications ne sont affichées qu’après appui sur « Afficher mes notifications ».

La liste des applications sert uniquement à ouvrir une application choisie.
Jarvis ne lit pas le contenu des autres applications et n'utilise pas de service
d'accessibilité.

INSTALLER LA PWA SUR ANDROID (SANS APPLICATION NATIVE)
1. Héberger le contenu de ce dossier sur un hébergement HTTPS.
2. Ouvrir l'adresse du site dans Chrome sur Android.
3. Ouvrir le menu ⋮ puis choisir « Installer l'application » ou « Ajouter à l'écran d'accueil ».
4. Autoriser le microphone lorsque tu utilises la dictée.

Pour l'instant, le prototype sert à valider l'apparence et les interactions locales.
