# Snuggle Read

Snuggle Read is a React bookstore frontend backed by a Spring Boot API.

## Project layout

- `frontend/` - React application
- `adp3/adp3/` - Spring Boot backend

## Run locally

1. Start a MySQL server and create/configure the `bookstoredb` database.
2. Set `APP_JWT_SECRET`, `APP_ADMIN_EMAIL`, and `APP_ADMIN_PASSWORD` in the backend environment. These are required and have no committed defaults.
3. From `adp3/adp3/`, run `mvn spring-boot:run`. The API listens at `http://localhost:8081/bookstore`.
4. From `frontend/`, run `npm ci` and `npm start`. The React development proxy forwards `/bookstore` requests to the backend.

## Deploy the frontend to GitHub Pages

GitHub Pages hosts static files only; it cannot run the Spring Boot API or its database. Deploy the backend and database to a Java-compatible hosting provider first, and make the API available over HTTPS, then configure:

1. In the GitHub repository, add the Actions **variable** `REACT_APP_API_URL` with the full backend base URL, for example `https://api.example.com/bookstore`.
2. Configure the backend environment:
   - `APP_CORS_ALLOWED_ORIGINS=https://OWNER.github.io` (or your custom frontend origin; do not include a path).
   - `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, and `SPRING_DATASOURCE_PASSWORD` for the hosted database.
   - `APP_JWT_SECRET` with a unique, strong secret.
   - `APP_ADMIN_EMAIL` and `APP_ADMIN_PASSWORD` for the initial administrator account.
3. In repository **Settings → Pages**, choose **GitHub Actions** as the build and deployment source.
4. Push to `main` or `master`, or manually run the **Deploy frontend to GitHub Pages** workflow.

The frontend uses hash-based routes so direct navigation and refreshes work on GitHub Pages. Do not commit production credentials, JWT secrets, or database passwords.
