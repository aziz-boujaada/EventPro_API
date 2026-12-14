# 07 — UserDetails, providers et encoders

## `UserDetails` et `UserDetailsService`

`UserDetails` est la représentation de sécurité d'un compte : nom, mot de
passe encodé et autorités. `UserDetailsService` charge cette représentation
depuis une source de données. Le modèle JPA `User` d'EventPro est un modèle
métier; il n'est pas automatiquement un `UserDetails`.

Dans le profil `dev`, EventPro crée quatre comptes en mémoire et leur attribue
des rôles. Dans les autres profils, cette configuration ne crée pas ces comptes.
Le raccordement des utilisateurs métier PostgreSQL à l'authentification reste
à implémenter séparément.

```java
UserDetails organizer = User.withUsername(username)
    .password(passwordEncoder.encode(password))
    .roles("ORGANISATEUR")
    .build();
```

## `AuthenticationProvider`

Avec HTTP Basic, Spring Security remet les identifiants à un fournisseur
d'authentification. Un `DaoAuthenticationProvider` peut charger l'utilisateur
via `UserDetailsService`, puis vérifier le mot de passe avec le
`PasswordEncoder`. Une identité inconnue et un mauvais mot de passe doivent
produire la même réponse REST publique.

```text
HTTP Basic -> AuthenticationManager -> DaoAuthenticationProvider
           -> UserDetailsService + PasswordEncoder -> Authentication
```

## Encodage et BCrypt

Un hash de mot de passe n'est pas un chiffrement réversible. BCrypt inclut un
sel et un coût de calcul réglable, rendant le hachage plus coûteux à attaquer
par force brute. Utilisez l'abstraction `PasswordEncoder` plutôt qu'un hash
fait maison.

```java
PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
String encoded = passwordEncoder.encode(rawPassword);
boolean matches = passwordEncoder.matches(rawPassword, encoded);
```

Ne journalisez ni le mot de passe fourni ni sa valeur stockée. Les mots de passe
de démonstration EventPro sont des exemples de développement seulement; les
secrets de production doivent être injectés depuis l'environnement ou un
gestionnaire de secrets.

## Rôles et autorités

`roles("ADMIN")` construit l'autorité `ROLE_ADMIN`. Ainsi
`hasRole("ADMIN")` et `hasAuthority("ROLE_ADMIN")` vérifient la même valeur,
mais seul `hasRole` ajoute le préfixe automatiquement. N'écrivez pas
`hasRole("ROLE_ADMIN")`, qui risque de doubler le préfixe.

## Références

- [Spring Security — UserDetailsService](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/user-details-service.html)
- [Spring Security — DaoAuthenticationProvider](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/dao-authentication-provider.html)
- [Spring Security — Password Storage](https://docs.spring.io/spring-security/reference/features/authentication/password-storage.html)
- [Spring Security — Authentication Architecture](https://docs.spring.io/spring-security/reference/servlet/authentication/architecture.html)
