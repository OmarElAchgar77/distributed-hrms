# Démarrage de l'infrastructure HRMS

## 1. Configurer le fichier `.env`

Dans le dossier `infrastructure/`, crée (ou complète) le fichier `.env` :

```env
KEYCLOAK_SERVICE_NOTIFICATION_SECRET=dev-secret-notification
```

> Cette valeur est pour le développement local uniquement. Ne jamais l'utiliser en production, et ne pas commiter le `.env`.

## 2. Supprimer le realm `hrms` dans Keycloak

Keycloak n'importe `realm-export.json` que si le realm n'existe pas déjà. Si tu as une ancienne version, il faut le supprimer pour forcer le réimport.

1. Démarre Keycloak : `docker compose up -d keycloak`
2. Ouvre la console admin : http://localhost:8081
3. Va dans le realm **hrms** > **Realm settings**
4. Menu `⋮` en haut à droite > **Delete**
5. Redémarre Keycloak pour réimporter le realm :

```bash
docker compose restart keycloak
```

Attends que Keycloak soit démarré, puis vérifie que le realm `hrms` réapparaît.

> Le réimport efface les modifications faites à la main dans la console (utilisateurs de test, clients modifiés, etc.).

## 3. Démarrer les services

```bash
docker compose up -d --build
```

## 4. Vérifier

- Keycloak : realm `hrms` présent, client `notification-service` avec **Client authentication** et **Service accounts roles** activés
- Notification service : http://localhost:8087/actuator/health
- Aucune erreur `unauthorized_client` dans les logs :


## Dépannage

| Problème | Solution |
|---|---|
| `Invalid client or Invalid client credentials` | La valeur du `.env` ne correspond pas au secret du client dans Keycloak. Vérifie le `.env`, puis supprime le realm et redémarre Keycloak. |
| `Public client not allowed to retrieve service account` | Le realm n'a pas été réimporté. Refais l'étape 2. |
| Le realm ne se réimporte pas | Vérifie que la commande Keycloak contient `--import-realm` et que `realm-export.json` est bien monté dans `/opt/keycloak/data/import/`. |
| Changement du `.env` non pris en compte | `docker compose up -d --force-recreate notification-service keycloak` |