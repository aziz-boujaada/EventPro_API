# 06 — Form Login (documentation uniquement)

> **Form Login n'est pas implémenté dans EventPro.** La chaîne actuelle utilise
> HTTP Basic pour l'API. Cette page compare les approches pour expliquer le
> rôle de Spring Security; elle ne demande pas d'ajouter un formulaire ou des
> routes de connexion.

## Comparaison

| Sujet | HTTP Basic actuel | Form Login (concept) |
| --- | --- | --- |
| Échange | En-tête `Authorization` à chaque requête | Formulaire envoyé au point de connexion |
| Réponse habituelle | 401 et défi `WWW-Authenticate` | Redirection ou page de connexion |
| Client typique | API, outil de test ou Swagger UI | Application web avec navigation |
| État | EventPro est stateless | Peut s'appuyer sur une session |
| Protection CSRF | Évaluer les identifiants Basic gérés par navigateur | Généralement requise pour formulaires et sessions |

Form Login implique généralement une interface HTML, la gestion d'une session,
des redirections, une politique de sortie et une protection CSRF. Une API REST
ne devrait pas renvoyer une page HTML à la place de ses erreurs JSON.

## Exemple conceptuel uniquement

Dans une application différente, une configuration pourrait ressembler à ceci :

```java
http.formLogin(form -> form
    .loginPage("/login")
    .permitAll());
```

Cet extrait est pédagogique : EventPro ne déclare pas `formLogin`, ne sert pas
de page `/login` et ne crée pas de session utilisateur.

## Références

- [Spring Security — Form Login](https://docs.spring.io/spring-security/reference/servlet/authentication/passwords/form.html)
- [Spring Security — CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html)
