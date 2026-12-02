# RecoIA — frontend (Angular 22)

The student and admin web app of RecoIA. It talks to the backend **only through the gateway** (port 8080).

## Run it

Requirements: **Node.js 22.22+ or 24 LTS** (`node -v` to check).

```bash
npm install      # once: downloads Angular into node_modules/
npm start        # = ng serve  ->  http://localhost:4200
```

Start the backend first (config → discovery → business services → gateway).

## How the frontend reaches the backend

`proxy.conf.json` tells the Angular dev server: every request to `/api/...` or `/graphql`
must be forwarded to `http://localhost:8080` (the gateway).
So in the code we write `/api/books`, never `http://localhost:8080/api/books`, and the browser
sees one single origin (no CORS problem).

```
Browser (localhost:4200) --/api, /graphql--> ng serve proxy --> gateway :8080 --> microservices
```

## Structure

```
src/app/
  app.routes.ts          URL -> page, with guards (logged in? admin?)
  app.config.ts          HttpClient + the JWT interceptor
  branding.ts            app and chatbot names (change them here only)
  core/                  everything that is not visual
    models.ts            TypeScript interfaces = the JSON of the backend
    auth.service.ts      login, register, token in localStorage
    auth.interceptor.ts  adds "Authorization: Bearer <token>" to every request
    guards.ts            authGuard, adminGuard, guestGuard
    catalog.service.ts   catalog-service: GraphQL (students) + REST (admin)
    activity.service.ts  activity-service: views, ratings, favorites, feedback
    recommendation.service.ts  recommendations + Biblio
    user.service.ts      profile, students list
    chat.store.ts        the Biblio conversation, shared by the app
  shared/                REUSABLE COMPONENTS
    book-cover/          drawn cover, or the real image uploaded by the admin
    book-card/           a book in a list (+ buttons with <ng-content>)
    star-rating/         5 clickable (or read-only) stars
    chip-group/          selectable chips (subjects, filters)
    biblio-chat/         the chatbot panel
  layout/                the frames with the side rail (student / admin)
  pages/                 one folder per page
    login, signup, home, explore, book, favorites, profile
    admin/dashboard, admin/catalogue
```

## Angular features used (to explain)

- **Standalone components** (no NgModule), new control flow `@if` / `@for`.
- **Signals** (`signal`, `computed`): values that refresh the screen automatically when they change.
- `input()` / `output()` / `model()`: how a parent gives data to a reusable component and gets events back.
- **HttpClient + interceptor** for the token, **guards** for the protected pages.
- **GraphQL** with a simple `POST /graphql` (no extra library): see `catalog.service.ts`.
