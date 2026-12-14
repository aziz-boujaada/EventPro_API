# 04 — HTTP Basic Authentication

HTTP Basic est un mécanisme d'authentification HTTP simple. Le client envoie
`username:password` encodé en Base64 dans l'en-tête :

```http
Authorization: Basic dXNlcm5hbWU6cGFzc3dvcmQ=
```

**Base64 n'est pas du chiffrement.** Toute personne qui peut lire la requête
peut décoder les identifiants. HTTP Basic doit être transporté sur HTTPS en
production. Évitez aussi d'inscrire de vrais mots de passe dans des scripts,
l'historique du terminal ou des journaux.

## Défi HTTP et réponses REST

Lorsque l'authentification est absente ou invalide, EventPro retourne 401 avec
un en-tête de défi :

```http
WWW-Authenticate: Basic realm="EventPro"
```

Le client peut alors demander des identifiants. Une authentification valide
mais sans le rôle requis retourne 403. Les deux erreurs ont un corps JSON
`ErrorResponse`; le message 401 est générique pour ne pas révéler l'existence
d'un compte.

## Stockage des mots de passe

Les comptes de démonstration sont encodés à la création avec BCrypt :

```java
UserDetails client = User.withUsername(username)
    .password(passwordEncoder.encode(password))
    .roles("CLIENT")
    .build();
```

BCrypt est un algorithme de hachage adaptatif avec sel. L'application ne doit
pas comparer un mot de passe à un texte BCrypt pré-calculé elle-même : le
`PasswordEncoder` vérifie le mot de passe fourni. Le mot de passe clair ne
devrait jamais être stocké en base.

## Comptes de démonstration

Les comptes fournis par la formation sont chargés uniquement avec le profil
`dev`. Pour les remplacer localement, définir `EVENTPRO_DEMO_<ROLE>_USERNAME`
et `EVENTPRO_DEMO_<ROLE>_PASSWORD`. Ne réutilisez jamais ces valeurs pour un
environnement réel.

Des exemples d'appels et les statuts attendus se trouvent dans
[tests-curl.md](./tests-curl.md).

## Références

- [RFC 7617 — The 'Basic' HTTP Authentication Scheme](https://www.rfc-editor.org/rfc/rfc7617)
- [Spring Security — HTTP Basic](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/basic.html)
- [Spring Security — Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)
- [RFC 9110 — HTTP Semantics](https://www.rfc-editor.org/rfc/rfc9110.html)
