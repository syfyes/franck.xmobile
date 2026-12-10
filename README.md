# Stock 3D

Gestion du stock de pièces imprimées en 3D (une référence = une boîte), avec une app mobile et une API dédiée.

- `backend/` : API REST Spring Boot 4.1.2 (Java 17), Spring Security + JWT, JPA
- `mobile/` : app Expo SDK 58 / React Native (Expo Router)
- `docker-compose.yml` : PostgreSQL 18
- `docs/conception.md` : reformulation du besoin, diagrammes, API, sécurité, tests

## Lancer le projet

### 1. Base de données

```powershell
docker compose up -d
```

PostgreSQL écoute sur le port **5433**, pour ne pas entrer en conflit avec la base des exercices du cours.

### 2. Backend

```powershell
cd backend
.\mvnw spring-boot:run
```

L'API tourne sur `http://localhost:8080`. Au premier démarrage, des comptes et des références de démo sont créés :

| Compte | Mot de passe | Rôle |
|--------|--------------|------|
| `admin@stock3d.local` | `Admin123!` | ADMIN |
| `operateur@stock3d.local` | `Operateur123!` | OPERATEUR |

Ces comptes sont réservés à la démo. En production : `SEED_ENABLED=false`, et un vrai `JWT_SECRET` fourni par variable d'environnement.

### 3. App mobile

```powershell
cd mobile
npx expo start
```

- **Téléphone (Expo Go)** sur le même Wi-Fi que le PC : l'app trouve seule le backend (même IP que le serveur Expo, port 8080).
  Le pare-feu Windows doit autoriser Java sur le port 8080.
- **Navigateur** : touche `w` (le scan QR utilise la webcam).
- Pour une autre adresse de backend, créer `mobile/.env` contenant `EXPO_PUBLIC_API_URL=http://192.168.x.x:8080`.

## Tests

```powershell
cd backend
.\mvnw test
```

Les 39 tests tournent sur une base H2 en mémoire : Docker n'est pas nécessaire.

## Note réseau (Maven)

`backend/.mvn/jvm.config` fait utiliser à Java le magasin de certificats Windows. Sans cela, sur ce poste,
Maven échouait avec l'erreur `PKIX path building failed`.
