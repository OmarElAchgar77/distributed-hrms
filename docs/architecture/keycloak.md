# Keycloak dans HRMS 

## 1. Lancer Keycloak

```bash
git pull
docker compose up -d
```

- Console admin : http://localhost:8081
- Login : `KEYCLOAK_ADMIN` / `KEYCLOAK_ADMIN_PASSWORD` (fichier `.env`)
- Realm : **hrms** (le sélectionner dans la liste déroulante en haut à gauche, pas `master`)

## 2. Utiliser `keycloak/hrms-realm.json`

Ce fichier contient tout : realm, clients, rôles, utilisateurs. **Rien à créer à la main.**

- Docker l'importe automatiquement (`--import-realm`) **uniquement si la base est vide**.
- Si le realm existe déjà (log : `already exists. Import skipped`), il faut supprimer le volume de la base pour que Keycloak réimporte le fichier :

```bash
docker compose down
docker compose down -v keycloack
```


## 3. Dépendances (pom.xml)

```xml
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-oauth2-resource-server</artifactId>
</dependency>
```

## 4. application.properties

```properties
spring.security.oauth2.resourceserver.jwt.issuer-uri=http://localhost:8081/realms/hrms
spring.security.oauth2.resourceserver.jwt.jwk-set-uri=http://localhost:8081/realms/hrms/protocol/openid-connect/certs
```


## 5. SecurityConfig / JwtAuthConverter (à copier dans chaque microservice)

```java
@Configuration
@EnableWebSecurity
@EnableMethodSecurity(prePostEnabled = true)
public class SecurityConfig {
    private JwtAuthConverter jwtAuthConverter;
    SecurityConfig(JwtAuthConverter jwtAuthConverter) {
        this.jwtAuthConverter= jwtAuthConverter;
    }
    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity httpSecurity) throws Exception {
        return httpSecurity.
                csrf(cs -> cs.disable()).
                sessionManagement(sm->sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/v3/api-docs/**",
                                "/v3/api-docs.yaml",
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/actuator/health"
                        ).permitAll()
                        .anyRequest().authenticated()
                ).
                oauth2ResourceServer(o2->o2.jwt(jwtConfigurer ->
                        jwtConfigurer.jwtAuthenticationConverter(jwtAuthConverter)))
                .build();
    }
}
```

```java
@Component
public class JwtAuthConverter implements Converter<Jwt, AbstractAuthenticationToken> {
    private final JwtGrantedAuthoritiesConverter jwtGrantedAuthoritiesConverter=new JwtGrantedAuthoritiesConverter();
    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = Stream.concat(
                jwtGrantedAuthoritiesConverter.convert(jwt).stream(),
                extractResourceRoles(jwt).stream()
        ).collect(Collectors.toSet());
        return new JwtAuthenticationToken(
                jwt,
                authorities,
                jwt.getClaimAsString("preferred_username")
        );
    }

    private Collection<GrantedAuthority> extractResourceRoles(Jwt jwt) {

        Map<String, Object> realmAccess = jwt.getClaim("realm_access");

        if (realmAccess == null || realmAccess.get("roles") == null) {
            return Set.of();
        }

        Collection<String> roles =
                (Collection<String>) realmAccess.get("roles");

        return roles.stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }}


```


## 6. Protéger les endpoints

```java
@PreAuthorize("hasAuthority('HR_ADMIN')")                    // utilisateur
@PreAuthorize("hasAnyAuthority('HR_ADMIN','MANAGER')")       // plusieurs rôles
@PreAuthorize("hasAuthority('SERVICE')")                     // endpoints /internal/** (service -> service)
```

Toujours `hasAuthority` (jamais `hasRole`).

## 7. Rôles et utilisateurs de test

| Rôle | Utilisateur | Mot de passe |
|---|---|---|
| `HR_ADMIN` | `ahmedhr` | `Test123!` |
| `MANAGER` | `salimmg` | `Test123!` |
| `EMPLOYEE` | `karimemp` | `Test123!` |
| `CANDIDATE` | `ali` | `Test123!` |
| `SERVICE` | service accounts des microservices | (client secret) |

## 8. Obtenir un token avec Postman

**Requête :** `POST http://localhost:8081/realms/hrms/protocol/openid-connect/token`

Onglet **Body** -> **x-www-form-urlencoded** :

| Key | Value |
|---|---|
| `grant_type` | `password` |
| `client_id` | `hrms-client` |
| `username` | `salimmg` |
| `password` | `Test123!` |

(Une ligne par clé : `username` et `password` sont deux lignes séparées.)
Cliquer sur **Send** : la réponse contient `access_token`, à copier.

**Utilisation :** dans la requête vers le microservice, onglet **Authorization** -> Type **Bearer Token** -> coller le token.
Ou dans **Headers** : `Authorization: Bearer <access_token>`.

Le token expire au bout de 5 minutes : refaire **Send** pour en obtenir un nouveau.

### Token d'un service (service -> service)

Même URL, Body :

| Key | Value |
|---|---|
| `grant_type` | `client_credentials` |
| `client_id` | `leave-service-client` |
| `client_secret` | `dev-secret-leave` |

Secrets de dev : `dev-secret-employee`, `dev-secret-leave`, `dev-secret-payroll`, `dev-secret-recruitment`.

## 9. Codes d'erreur

| Code | Signification |
|---|---|
| 401 | Token absent, expiré ou invalide |
| 403 | Token valide mais rôle insuffisant |
| `invalid_grant` | username/password incorrect (ou `credentials` vide dans le JSON) |
| `unauthorized_client` | `Direct access grants` désactivé (user) ou `Service accounts` désactivé (service) |
| `invalid_client` | `client_secret` incorrect |

