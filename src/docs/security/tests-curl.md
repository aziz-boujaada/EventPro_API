# Vérification HTTP Basic avec cURL

Les commandes ci-dessous utilisent `curl.exe`, le binaire cURL fourni avec les
versions récentes de Windows. Elles supposent que l'API tourne sur le port
8080 et que le profil `dev` est actif. Les identifiants de démonstration ne
doivent pas être réutilisés en production.

```powershell
$baseUrl = "http://localhost:8080"
```

## Catalogue public — 200

Le contrôleur de catalogue actuel expose `/api/events` :

```powershell
curl.exe -i "$baseUrl/api/events"
```

Le matcher `/api/v1/events/**` est également public, mais aucun contrôleur
n'expose actuellement cette route versionnée.

## Identité authentifiée — 200

```powershell
curl.exe -i -u "client:Client@123" "$baseUrl/api/v1/auth/me"
```

Réponse représentative :

```json
{
  "username": "client",
  "authorities": ["ROLE_CLIENT"]
}
```

## Requête anonyme — 401

```powershell
curl.exe -i "$baseUrl/api/v1/auth/me"
```

## Mot de passe invalide — 401

```powershell
curl.exe -i -u "client:incorrect" "$baseUrl/api/v1/auth/me"
```

## Nom d'utilisateur inconnu — 401

```powershell
curl.exe -i -u "unknown-user:incorrect" "$baseUrl/api/v1/auth/me"
```

Les deux échecs doivent renvoyer le même message générique :

```json
{
  "timestamp": "2026-12-07T12:00:00Z",
  "status": 401,
  "error": "Unauthorized",
  "message": "Authentication required",
  "path": "/api/v1/auth/me"
}
```

La date est fournie à titre d'exemple. Le corps ne précise jamais si le compte
existe.

## Rôle insuffisant — 403

```powershell
curl.exe -i -u "client:Client@123" "$baseUrl/api/v1/admin/dashboard"
```

Réponse JSON représentative :

```json
{
  "timestamp": "2026-12-07T12:00:00Z",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have permission to access this resource",
  "path": "/api/v1/admin/dashboard"
}
```

## Tableau de bord ADMIN — 200

```powershell
curl.exe -i -u "admin:Admin@123" "$baseUrl/api/v1/admin/dashboard"
```

Le JSON comprend les comptes réels des événements, réservations et utilisateurs
enregistrés en base.

## Création d'événement — 201 pour un organisateur

Le corps reprend les champs de `EventCreateRequest`. Utilisez des identifiants
d'organisateur et de catégorie existants; sinon l'opération métier peut échouer
après le contrôle d'accès.

```powershell
$event = @{
  title = "EventPro Demo"
  description = "Événement de démonstration"
  location = "EventPro Hall"
  startDate = "2027-01-02T10:00:00Z"
  endDate = "2027-01-02T12:00:00Z"
  salesOpeningDate = "2026-12-01T10:00:00Z"
  salesClosingDate = "2027-01-01T10:00:00Z"
  capacity = 10
  organizerId = 1
  categories = @(@{
    categoryId = 1
    unitPrice = 10.00
    totalQuantity = 10
    maxQuotaPerClient = 2
  })
} | ConvertTo-Json -Depth 5

curl.exe -i -u "organisateur:Orga@123" `
  -H "Content-Type: application/json" `
  -d $event "$baseUrl/api/events"
```

Un client qui soumet cette même requête sur `/api/events` obtient **403** avant
que le contrôleur métier ne soit appelé.

## En-tête `WWW-Authenticate`

Les réponses 401 portent `WWW-Authenticate: Basic realm="EventPro"`. Cet
en-tête est le défi HTTP Basic défini par RFC 7617 : il annonce le mécanisme et
le realm au client. Il ne contient pas les identifiants. Les réponses 403 ne
sont pas des défis d'authentification.

## Limites d'implémentation à connaître

- Les contrôleurs événement et réservation existants se trouvent sous
  `/api/events` et `/api/reservations`, tandis que la matrice de formation cite
  `/api/v1/...`. Les règles de rôle protègent les routes existantes
  correspondantes; les versions `/api/v1` métier ne sont pas déclarées par ces
  contrôleurs.
- L'action de contrôle existante est `PATCH /api/tickets/{code}/scan`, protégée
  pour `AGENT_CONTROLE` et `ADMIN`. Il n'existe pas de route
  `POST /api/v1/check-in`.
- Une création avec rôle accepté peut encore échouer à cause des données
  métier; les réponses de succès supposent que les références de base de
  données sont valides.

Référence : [RFC 7617](https://www.rfc-editor.org/rfc/rfc7617).
