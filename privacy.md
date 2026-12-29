# NotiFlow — Privacy policy / Politique de confidentialité

NotiFlow is an independent open-source fork of NotiFilter. This notice applies to NotiFlow's Android application.

## English

### Notification data and permissions

- Notification access allows the app to read notification content and metadata (including app, title and text) and apply user-defined rules. Rules, preferences and notification history are processed and stored on the device.
- History may contain sensitive messages. Its retention can be configured, and the history can be cleared.
- Android's accessibility service is used for supported actions that require it. Other permissions enable features such as posting notifications, querying installed apps for filters and managing Do Not Disturb.
- The reviewed main Android manifest does not declare Internet permission. Notification processing is designed to happen on-device. If you use text-to-speech or open another app, the selected Android service or app may process data under its own privacy rules.

### Backup and crash reports

- Rules can be exported and imported as JSON. Treat exported configurations as personal data, especially if rules contain private text.
- Android backup is enabled in the reviewed manifest; depending on system settings and backup transport, app data may be backed up or transferred by Android. Manage this in Android settings.
- Crash reports are written locally and may include date, app version, device model, Android version, thread and exception details. The app lets the user view, copy or export them; this mechanism does not automatically email them to the developer. Review reports before sharing.

### Your controls and contact

You can revoke Notification Access and accessibility or other permissions in Android settings, delete rules or clear history, and clear the app's storage. Delete any exported copies separately. Without the relevant permissions, some features cannot operate.

For questions, use [GitHub Issues](https://github.com/bywilfried/NotiFlow/issues). Do not publish private notification content or unreviewed diagnostic reports.

## Français

### Notifications et autorisations

- L'accès aux notifications permet de lire leur contenu et leurs métadonnées (application, titre, texte) pour appliquer les règles de l'utilisateur. Les règles, préférences et historiques sont traités et conservés sur l'appareil.
- L'historique peut contenir des messages sensibles. Sa durée de conservation est configurable et il peut être effacé.
- Le service d'accessibilité sert aux actions qui le nécessitent. Les autres autorisations permettent notamment d'afficher des notifications, de lister les applications pour les filtres et de gérer le mode Ne pas déranger.
- Le manifeste Android principal examiné ne déclare pas d'autorisation Internet. Le traitement des notifications est conçu pour fonctionner localement. La synthèse vocale ou l'ouverture d'une autre application peut faire intervenir un service Android ou tiers soumis à ses propres règles de confidentialité.

### Sauvegardes et rapports de crash

- Les règles peuvent être exportées et importées en JSON. Protégez ces fichiers, notamment si les règles contiennent du texte privé.
- La sauvegarde Android est activée dans le manifeste examiné ; selon les réglages système et le service de sauvegarde, des données peuvent être sauvegardées ou transférées par Android. Gérez cette option dans les paramètres système.
- Les rapports de crash sont enregistrés localement et peuvent contenir la date, la version de l'application, le modèle, la version Android, le thread et les détails de l'exception. L'utilisateur peut les consulter, les copier ou les exporter. Ce mécanisme n'envoie pas automatiquement de courriel au développeur. Relisez-les avant tout partage.

### Contrôles et contact

Vous pouvez révoquer l'accès aux notifications, à l'accessibilité et les autres autorisations depuis Android, supprimer les règles, effacer l'historique ou le stockage de l'application. Supprimez séparément les exports. Certaines fonctions ne sont plus disponibles sans les autorisations nécessaires.

Pour toute question : [GitHub Issues](https://github.com/bywilfried/NotiFlow/issues). Ne publiez pas de notifications privées ni de rapports non vérifiés.

This notice is based on source review; it is not an exhaustive device or network audit. / Cette notice repose sur une lecture du code ; elle ne constitue pas un audit exhaustif sur appareil ou du réseau.
