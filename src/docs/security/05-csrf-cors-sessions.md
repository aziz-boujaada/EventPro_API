# 05 — CSRF, CORS et sessions

## CSRF

Une attaque CSRF pousse un navigateur à envoyer une requête vers un site où
l'utilisateur est déjà authentifié, en profitant d'identifiants envoyés
automatiquement (par exemple un cookie de session).

EventPro désactive actuellement la protection CSRF dans sa chaîne Servlet. Le
choix repose sur une API stateless sans authentification par cookie et sur un
client frontend qui fournit explicitement l'en-tête `Authorization`. **Le mode
stateless seul ne protège pas contre CSRF** : les navigateurs peuvent mémoriser
et renvoyer des identifiants Basic. Si l'API accepte une authentification
ambiante depuis un navigateur ou ajoute des cookies, réévaluer cette décision
et activer une protection CSRF adaptée.

## CORS

CORS est un mécanisme navigateur qui autorise ou refuse à un script d'une
origine de lire une réponse d'une autre origine. Ce n'est ni une authentification
ni une autorisation serveur. Les contrôles de rôles EventPro restent requis.

La configuration backend autorise uniquement `http://localhost:4200`, les
méthodes API utilisées et les en-têtes explicités. Les credentials CORS sont
désactivés. Les requêtes préliminaires `OPTIONS` sont traitées par le filtre
CORS avant l'autorisation normale.

```mermaid
sequenceDiagram
    participant A as Angular localhost:4200
    participant B as Browser
    participant S as EventPro API
    A->>B: POST avec Authorization et JSON
    B->>S: OPTIONS (Origin, Access-Control-Request-Method)
    S-->>B: Allow-Origin et Allow-Methods
    B->>S: POST réel avec Authorization
    S-->>B: Réponse API
```

Un navigateur ne doit pas interpréter une réponse CORS autorisée comme une
preuve que l'utilisateur a le bon rôle; l'API prend elle-même cette décision.

## Sessions

La stratégie `STATELESS` signifie que Spring Security ne crée pas de session
pour sauvegarder le contexte d'authentification. Un client HTTP Basic doit
envoyer ses identifiants à chaque requête. Cela n'empêche pas les autres
composants de l'application de gérer leurs propres états métier.

## Références

- [Spring Security — CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
- [Spring Security — CORS](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html)
- [WHATWG Fetch — CORS protocol](https://fetch.spec.whatwg.org/#http-cors-protocol)
- [Spring Security — Session Management](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html)
