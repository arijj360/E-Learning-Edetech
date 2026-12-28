# Keycloak (développement local)

```bash
cd backend/keycloak
docker compose up -d      # démarrer
docker compose down       # arrêter (les données sont conservées)
docker compose down -v    # tout effacer : le realm sera réimporté au prochain démarrage
```

| | |
|---|---|
| Console admin | http://localhost:8180/admin (`admin` / `admin`) |
| Realm | `oral-platform` |
| Issuer (JWT) | `http://localhost:8180/realms/oral-platform` |
| JWKS | `http://localhost:8180/realms/oral-platform/protocol/openid-connect/certs` |
| Client web | `oral-web` : public, Authorization Code + PKCE S256 obligatoire |
| Client interne | `analysis-service` : confidentiel, client credentials, rôle `SERVICE` |

## Rôles et utilisateurs de test

| Utilisateur | Mot de passe | Rôle (realm) | `user_id` |
|---|---|---|---|
| `apprenant` | `apprenant` | `APPRENANT` | 42 |
| `apprenant2` | `apprenant2` | `APPRENANT` | 43 |
| `formateur` | `formateur` | `FORMATEUR` | 1 |
| `etablissement` | `etablissement` | `ETABLISSEMENT` | 2 |

Les rôles sont dans le JWT sous `realm_access.roles`.

L'attribut `user_id` est l'identifiant numérique utilisé par les services, copié dans le claim `user_id`.
Il est à remplir pour chaque nouvel utilisateur (*Users > … > Details*) et **doit être unique** : Keycloak ne le vérifie pas.
Seul un admin peut le modifier.

## Obtenir un token (Postman / curl)

Le client `oral-web` accepte aussi le grant `password`, uniquement pour tester en local :

```bash
curl -X POST http://localhost:8180/realms/oral-platform/protocol/openid-connect/token \
  -d grant_type=password -d client_id=oral-web \
  -d username=apprenant -d password=apprenant
```

Token du compte de service (appels internes) :

```bash
curl -X POST http://localhost:8180/realms/oral-platform/protocol/openid-connect/token \
  -d grant_type=client_credentials -d client_id=analysis-service -d client_secret=analysis-service-dev-secret
```

Dans Postman, on peut aussi utiliser *Authorization Code (With PKCE)* avec le callback `https://oauth.pstmn.io/v1/callback`.

## Ce que vérifie la gateway

Tout appel via `http://localhost:8089` doit envoyer `Authorization: Bearer <access_token>` avec le rôle
`APPRENANT`, `FORMATEUR` ou `ETABLISSEMENT` : sinon `401` (token) ou `403` (rôle).
Seuls Swagger, les `/v3/api-docs`, `/actuator/health` et `/actuator/info` sont publics.
Le token est transmis au service, qui applique ses propres règles.

## Modifier le realm

`realm/oral-platform-realm.json` n'est importé que si le realm n'existe pas encore.
Après une modification du fichier : `docker compose down -v && docker compose up -d`.
Pour garder des changements faits dans la console, exporte le realm (*Realm settings > Action > Partial export*) dans ce fichier.
