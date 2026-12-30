# Keycloak : realm `edetech`

Contenu : 3 rôles (`APPRENANT`, `FORMATEUR`, `ETABLISSEMENT`), le client public `edetech-front` et 3 utilisateurs de test.

Le conteneur défini dans `backend/ApiGateway/keycloak/docker-compose.yml` importe ce realm automatiquement à sa création. Les étapes suivantes concernent un autre serveur Keycloak.

## Importer le realm à la main

1. Ouvrir la console http://localhost:8180 et se connecter. Si un realm `edetech` existe déjà, le sélectionner puis le supprimer (**Realm settings → Action → Delete**), sinon l'import échoue.
2. **Manage realms → Create realm → Browse**, puis choisir `backend/keycloak/edetech-realm.json`.
3. Cliquer sur **Create**, puis vérifier **Realm roles**, **Clients** (`edetech-front`) et **Users** (3 utilisateurs).

## Utilisateurs de test

| Utilisateur | Rôle | Lecture | Écriture (sujets, grilles, critères, descripteurs) |
|---|---|---|---|
| `apprenant1` | APPRENANT | oui | non (403) |
| `formateur1` | FORMATEUR | oui | oui |
| `etablissement1` | ETABLISSEMENT | oui | non (403) |

Les mots de passe sont dans `identifiants-test.local.md`. Ce fichier et `edetech-realm.json` sont ignorés par git : les transmettre à l'équipe autrement que par le dépôt.

## Activer la sécurité

Lancer la gateway **et** exam-content-service avec `--spring.profiles.active=keycloak`. Sans ce profil, les API restent ouvertes.

## Tester

```powershell
powershell -ExecutionPolicy Bypass -File .\test-tokens.ps1
```
