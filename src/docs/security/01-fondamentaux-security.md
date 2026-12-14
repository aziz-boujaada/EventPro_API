# 01 — Fondamentaux de la sécurité

## Les deux questions essentielles

L'authentification établit **qui** appelle l'API. L'autorisation décide **ce que
cette identité a le droit de faire**. Une authentification réussie ne donne donc
pas automatiquement accès à toutes les opérations.

Dans EventPro, une identité HTTP Basic validée peut porter des autorités comme
`ROLE_CLIENT` ou `ROLE_ADMIN`. Une règle telle que `hasRole("ADMIN")` autorise
uniquement l'autorité `ROLE_ADMIN` : Spring Security ajoute le préfixe `ROLE_`
à l'argument de `hasRole`.

```java
.requestMatchers(HttpMethod.GET, "/api/v1/admin/**").hasRole("ADMIN")
.requestMatchers(HttpMethod.POST, "/api/v1/reservations")
    .hasAnyRole("CLIENT", "ADMIN")
.anyRequest().authenticated()
```

Le dernier matcher est volontairement restrictif : une route non listée exige
elle aussi une authentification. Les règles plus spécifiques précèdent les
règles générales.

## Rôles EventPro

| Rôle | Exemples de responsabilités prévues |
| --- | --- |
| `ADMIN` | Accès au tableau de bord administratif |
| `ORGANISATEUR` | Création et publication d'événements |
| `AGENT_CONTROLE` | Contrôle d'un billet à l'entrée |
| `CLIENT` | Réservations, paiements et demandes de remboursement |

Ce tableau décrit la matrice de l'API, pas une vérification de propriété métier.
Par exemple, une règle de rôle ne vérifie pas qu'une réservation appartient au
client connecté.

## Réponses de sécurité

- **401 Unauthorized** : les informations d'authentification sont absentes ou
  invalides. Le corps REST EventPro reste générique et ne révèle pas si un nom
  d'utilisateur existe.
- **403 Forbidden** : l'utilisateur est authentifié mais n'a pas le rôle
  demandé.
- **200, 201, 404, ...** : résultats métier de la route après le contrôle de
  sécurité.

## Distinguer une autorité d'un rôle

Une autorité est une permission attribuée à une identité. Un rôle est une
convention de nommage pour un ensemble d'autorisations. Avec `User.roles("CLIENT")`,
Spring construit `ROLE_CLIENT`; avec `hasRole("CLIENT")`, le préfixe est ajouté
automatiquement. `hasAuthority("ROLE_CLIENT")` attend au contraire la valeur
complète.

## Références

- [Spring Security — Authorization](https://docs.spring.io/spring-security/reference/servlet/authorization/index.html)
- [Spring Security — Authorize HTTP Requests](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html)
- [RFC 9110 — HTTP Semantics, status codes](https://www.rfc-editor.org/rfc/rfc9110.html)
