# 03 — Configuration Spring Security

EventPro utilise une configuration Java explicite. Elle désactive les sessions,
configure HTTP Basic, le CORS de développement frontend et des règles
d'autorisation ordonnées.

```java
http
    .cors(cors -> cors.configurationSource(corsConfigurationSource))
    .sessionManagement(session -> session
        .sessionCreationPolicy(SessionCreationPolicy.STATELESS))
    .csrf(csrf -> csrf.disable())
    .httpBasic(basic -> basic
        .realmName("EventPro")
        .authenticationEntryPoint(authenticationEntryPoint))
    .authorizeHttpRequests(auth -> auth
        .requestMatchers(HttpMethod.GET, "/api/v1/events/**").permitAll()
        .requestMatchers(HttpMethod.POST, "/api/v1/events")
            .hasAnyRole("ORGANISATEUR", "ADMIN")
        .requestMatchers(HttpMethod.GET, "/api/v1/admin/**")
            .hasRole("ADMIN")
        .requestMatchers("/swagger-ui/**", "/v3/api-docs/**").permitAll()
        .anyRequest().authenticated());
```

L'exemple montre la politique versionnée demandée. Les contrôleurs métier
actuels exposent encore plusieurs routes sous `/api/...`; leurs routes
existantes correspondantes reçoivent aussi les règles de rôle applicables.
L'API n'a pas de contrôleur pour `/api/v1/check-in`; le scan de billet existant
est `PATCH /api/tickets/{code}/scan`.

## Développement et production

Les quatre utilisateurs de démonstration sont déclarés dans
`application-dev.properties` et créés uniquement avec le profil `dev`.
Les valeurs par défaut de ce fichier sont des identifiants de formation, pas
des identifiants de production; chaque nom et mot de passe peut être surchargé
par une variable d'environnement `EVENTPRO_DEMO_*`.

```powershell
$env:SPRING_PROFILES_ACTIVE = "dev"
.\mvnw.cmd spring-boot:run
```

Sans le profil `dev`, le fournisseur de démonstration ne crée aucun compte. Le
projet n'intègre pas encore son modèle d'utilisateurs PostgreSQL à
`UserDetailsService`; l'authentification par compte réel n'est donc pas fournie
hors développement.

## Matrice demandée

| Méthode | Route versionnée | Accès |
| --- | --- | --- |
| GET | `/api/v1/events/**` | Public |
| POST | `/api/v1/events` | ORGANISATEUR, ADMIN |
| PUT | `/api/v1/events/{id}/publish` | ORGANISATEUR, ADMIN |
| POST / GET | `/api/v1/reservations/**` | POST: CLIENT, ADMIN; GET: CLIENT, ADMIN |
| POST / GET | `/api/v1/payments/**` | POST: CLIENT, ADMIN; GET: CLIENT, ADMIN |
| POST | `/api/v1/refunds` | CLIENT, ADMIN |
| POST | `/api/v1/check-in` | AGENT_CONTROLE, ADMIN |
| GET | `/api/v1/admin/**` | ADMIN |
| GET | `/api/v1/auth/me` | Tout utilisateur authentifié |
| Autres | Toutes les autres routes | Authentification requise |

Les matchers de la matrice sont configurés. La vérification d'une réponse
métier nécessite toutefois que la route soit aussi implémentée par un
contrôleur.

## Références

- [Spring Security — Authorize HTTP Requests](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html)
- [Spring Security — HTTP Basic](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html)
- [Spring Security — CORS](https://docs.spring.io/spring-security/reference/servlet/integrations/cors.html)
