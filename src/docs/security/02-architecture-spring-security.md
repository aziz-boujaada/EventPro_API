# 02 — Architecture Spring Security

Spring Security protège l'application Servlet au moyen d'une chaîne de filtres.
Les filtres examinent la requête avant que Spring MVC n'invoque un contrôleur.
Ils établissent le contexte d'authentification, appliquent les règles d'accès et
convertissent les échecs en réponses HTTP.

```mermaid
flowchart LR
    C[Client / Swagger UI] --> F[Servlet Filter Chain]
    F --> B[BasicAuthenticationFilter]
    B --> AM[AuthenticationManager]
    AM --> P[AuthenticationProvider]
    P --> U[UserDetailsService]
    P --> E[PasswordEncoder]
    B --> SC[SecurityContext]
    SC --> Z[AuthorizationFilter]
    Z -->|autorisé| MVC[Spring MVC Controller]
    Z -->|anonyme / interdit| H[EntryPoint ou AccessDeniedHandler]
    H --> R[JSON 401 / 403]
```

## Étapes d'une requête

1. Le client envoie une requête HTTP, éventuellement avec
   `Authorization: Basic ...`.
2. `BasicAuthenticationFilter` extrait les identifiants et demande leur
   validation à l'`AuthenticationManager`.
3. Un `AuthenticationProvider` trouve l'identité via un `UserDetailsService`
   et compare le mot de passe avec le `PasswordEncoder`.
4. L'authentification validée et ses autorités sont stockées dans le
   `SecurityContext` pour la requête courante.
5. `AuthorizationFilter` évalue les matchers HTTP et leurs rôles.
6. La requête autorisée atteint le contrôleur. Sinon, le point d'entrée REST
   renvoie 401 ou le gestionnaire d'accès refusé renvoie 403.

Dans EventPro, les erreurs de sécurité suivent le DTO `ErrorResponse` et le
serveur n'utilise pas de session HTTP pour conserver l'identité entre les
requêtes.

## Objets importants

- `SecurityFilterChain` configure les filtres et les règles appliquées.
- `Authentication` représente l'identité et ses autorités.
- `AuthenticationManager` coordonne l'authentification.
- `UserDetailsService` charge l'identité.
- `PasswordEncoder` compare les mots de passe sans les stocker en clair.
- `SecurityContextHolder` donne accès à l'identité de la requête.

## Références

- [Spring Security — Servlet Architecture](https://docs.spring.io/spring-security/reference/servlet/architecture.html)
- [Spring Security — Authentication Architecture](https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html)
