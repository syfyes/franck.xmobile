# Conception — Stock 3D

## 1. Reformulation du besoin

**Contexte.** L'entreprise imprime des pièces en 3D. Chaque nouvelle référence est rangée dans une boîte
à chaussures, identifiée uniquement par un long nom écrit à la main :

```
piece GROSCLIENT - 12457 modèle 789 v1.2547 0.08mm ABS 2026-01-24
piece GROSCLIENT - 14457 modèle 789 v1.78   0.08mm ABS 2026-01-24
```

**Constats.**

- Beaucoup de nouvelles références par jour, très peu de pièces par référence.
- Pas de flux tendu : on n'a pas besoin de réapprovisionnement automatique.
- Le nom contient en réalité des **données structurées**, mais en texte libre : impossible de chercher,
  de filtrer ou de savoir si une boîte existe déjà.

| Partie du nom | Champ         | Exemple    |
|---------------|---------------|------------|
| GROSCLIENT    | client        | GROSCLIENT |
| 12457         | n° de pièce   | 12457      |
| modèle 789    | modèle        | 789        |
| v1.2547       | version       | 1.2547     |
| 0.08mm        | couche (mm)   | 0.08       |
| ABS           | matériau      | ABS        |
| 2026-01-24    | date d'impression | 2026-01-24 |

**Problèmes à résoudre → réponse apportée.**

| # | Problème | Réponse dans l'application |
|---|----------|----------------------------|
| 1 | Retrouver une pièce parmi des centaines de boîtes | Recherche multi-mots + filtres client / matériau / en stock |
| 2 | Savoir *où* est physiquement la boîte | Champ « emplacement » modifiable (« Déplacer ») |
| 3 | Identifier une boîte sans lire le nom | QR code unique affiché par l'app, collé sur la boîte, scanné par le téléphone |
| 4 | Connaître le stock d'une boîte | Quantité, boutons Ajouter / Retirer, impossible de passer en négatif |
| 5 | Savoir qui a pris quoi et quand | Historique des mouvements (auteur, date, commentaire) |
| 6 | Créer vite les nombreuses nouvelles références | Coller le nom existant → les champs se remplissent seuls |
| 7 | Éviter deux boîtes pour la même pièce | Nom normalisé + refus du doublon avec lien vers la boîte existante |
| 8 | Contrôler les accès | Connexion obligatoire, rôles ADMIN / OPÉRATEUR |

**Hors périmètre (volontairement — pas de sur-ingénierie).** Réapprovisionnement automatique, commandes,
facturation, gestion des imprimantes, multi-entrepôts.

## 2. Cas d'utilisation

```mermaid
flowchart LR
    OP([Opérateur])
    AD([Administrateur])

    subgraph Application Stock 3D
        UC1(Se connecter)
        UC2(Rechercher / filtrer les références)
        UC3(Scanner le QR code d'une boîte)
        UC4(Consulter une fiche et son historique)
        UC5(Créer une référence)
        UC5b(Pré-remplir depuis le nom existant)
        UC6(Ajouter / retirer des pièces)
        UC7(Déplacer une boîte)
        UC8(Supprimer une référence)
        UC9(Créer un compte utilisateur)
    end

    OP --> UC1 & UC2 & UC3 & UC4 & UC5 & UC6 & UC7
    UC5 -. extend .-> UC5b
    AD --> UC8 & UC9
    AD -. hérite de .-> OP
```

## 3. Architecture 3 tiers

```mermaid
flowchart LR
    subgraph Client["Tier 1 : Client mobile"]
        APP["App Expo / React Native<br/>Expo Router · expo-camera<br/>Jeton dans SecureStore"]
    end
    subgraph Serveur["Tier 2 : Serveur"]
        API["API REST Spring Boot 4<br/>Controller → Service → DAO<br/>Spring Security + JWT"]
    end
    subgraph BDD["Tier 3 : Données"]
        PG[("PostgreSQL 18<br/>(Docker)")]
    end
    APP -- "HTTP JSON<br/>Authorization: Bearer JWT" --> API
    API -- "JPA / Hibernate<br/>requêtes paramétrées" --> PG
```

## 4. Modèle de données

```mermaid
erDiagram
    APP_USER {
        int id PK
        string email UK
        string password "hash BCrypt"
        string role "ADMIN | OPERATEUR"
    }
    CLIENT {
        int id PK
        string nom UK
    }
    REFERENCE {
        int id PK
        string nom_complet UK "nom normalisé"
        int client_id FK
        string numero
        string modele
        string version
        decimal couche_mm
        string materiau
        date date_impression
        int quantite ">= 0"
        string emplacement
        string code_qr UK "UUID"
        datetime date_creation
        datetime date_dernier_mouvement
    }
    MOUVEMENT {
        int id PK
        int reference_id FK
        string type "ENTREE | SORTIE"
        int quantite "> 0"
        int quantite_apres
        datetime date
        int auteur_id FK
        string commentaire
    }
    CLIENT ||--o{ REFERENCE : "possède"
    REFERENCE ||--o{ MOUVEMENT : "historique"
    APP_USER ||--o{ MOUVEMENT : "effectue"
```

## 5. Scénario principal : sortir une pièce d'une boîte

```mermaid
sequenceDiagram
    actor O as Opérateur
    participant M as App mobile
    participant A as API Spring
    participant D as PostgreSQL

    O->>M: Scanne le QR code de la boîte
    M->>A: GET /reference/qr/{code} (JWT)
    A->>D: SELECT ... WHERE code_qr = ?
    D-->>A: référence
    A-->>M: 200 fiche (quantité = 3)
    O->>M: « − Retirer » 1, commentaire « Livraison »
    M->>A: POST /reference/{id}/mouvement {SORTIE, 1}
    A->>D: SELECT ... FOR UPDATE (verrou)
    alt stock suffisant
        A->>D: UPDATE quantite = 2 ; INSERT mouvement
        A-->>M: 200 (quantité = 2)
    else stock insuffisant
        A-->>M: 409 « Stock insuffisant »
    end
```

## 6. API REST

| Méthode | URL | Rôle | Description |
|---------|-----|------|-------------|
| POST | `/auth/login` | public | Connexion → jeton JWT |
| GET | `/user/me` | connecté | Utilisateur courant |
| GET / POST | `/user` | ADMIN | Lister / créer des comptes |
| GET | `/client` | connecté | Liste des clients (filtres) |
| GET | `/reference?texte=&client=&materiau=&enStock=` | connecté | Recherche |
| GET | `/reference/materiaux` | connecté | Matériaux utilisés (filtres) |
| GET | `/reference/{id}` | connecté | Fiche |
| GET | `/reference/qr/{code}` | connecté | Fiche depuis un QR code |
| POST | `/reference/analyse` | connecté | Découpe un nom en champs |
| POST | `/reference` | connecté | Création (409 si doublon) |
| POST | `/reference/{id}/mouvement` | connecté | Entrée / sortie (409 si stock insuffisant) |
| GET | `/reference/{id}/mouvement` | connecté | Historique |
| PUT | `/reference/{id}/emplacement` | connecté | Déplacer la boîte |
| DELETE | `/reference/{id}` | ADMIN | Suppression |

## 7. Sécurité

| Risque | Mesure |
|--------|--------|
| Accès sans compte | Toutes les routes sauf `/auth/login` exigent un JWT → 401 |
| Vol de mot de passe en base | Hash **BCrypt** (salé), jamais renvoyé par l'API (`@JsonIgnore`) |
| Jeton falsifié / expiré | Signature HMAC-SHA256 vérifiée, expiration 8 h, utilisateur rechargé à chaque requête |
| Secret dans le code | Clé JWT et mots de passe BDD lus depuis des variables d'environnement |
| Brute-force | Compte bloqué 15 min après 5 échecs (429) |
| Énumération des comptes | Même message que l'email existe ou non |
| Élévation de privilèges | `@IsAdmin` / `@IsUser` (`@PreAuthorize`) → 403 |
| Injection SQL | JPA / Criteria API : requêtes paramétrées ; `%` et `_` échappés dans les recherches |
| Données invalides | Bean Validation (`@Valid`, `@Pattern`, `@PastOrPresent`…) → 400 avec détail par champ |
| Fuite d'informations | Erreurs JSON génériques, pas de stacktrace ; `@JsonView` limite les champs exposés |
| Concurrence (2 sorties simultanées) | Verrou pessimiste `SELECT … FOR UPDATE` lors d'un mouvement |
| Stockage du jeton sur le téléphone | `expo-secure-store` (Keychain iOS / Keystore Android) |
| QR code devinable | UUID aléatoire, et lecture uniquement après authentification |

## 8. Tests (39 tests, `./mvnw test`)

- **`NomReferenceParserTest`** (unitaires, sans Spring) : les deux exemples du sujet, les variantes de saisie
  (accents, virgule, majuscules, espaces), les noms invalides, une date impossible, le nom canonique.
- **`ReferenceServiceTest`** (intégration, base H2) : création + historique, refus des doublons,
  entrées / sorties, **stock jamais négatif**, recherche multi-mots, filtres, caractères spéciaux.
- **`ApiSecuriteTest`** (MockMvc, de bout en bout) : 401 sans jeton / jeton falsifié / jeton expiré, blocage
  après 5 échecs, mot de passe jamais exposé, 403 pour un opérateur qui supprime ou crée un compte,
  400 détaillé, 409 doublon et stock insuffisant, scan QR.
