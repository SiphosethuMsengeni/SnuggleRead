# Fixes applied

## Frontend ↔ backend mismatches (things that were broken)
- Admin dashboard called `/books`, `/books/{id}`, `/reports/sales`, none of which exist. Now uses
  `/api/book/all`, `/api/book/create`, `PUT /api/book/{id}`, `/api/book/delete/{id}`, `/api/admin/reports/sales`.
- Admin login (`/auth/login`) returned only a token, so the app never knew the user was an admin
  ("You are not an admin"). It now returns `{ user, token }` like the customer login.
- Login page "admin" tab checked `isAdmin()` before the user state updated, so admins landed on `/`.
- Admin dashboard guard used `!isAdmin` (a function, always truthy), so it never protected the page.
- Admin book covers used a non-existent `coverUrl` field; now loaded from `/api/book/{id}/image`.
- Sales report: backend returned genres as an object, the dashboard expects a list. Backend now returns a list.
- Book cover upload posted to `/book/...` instead of `/api/book/...`.
- Contact page / newsletter posted to `/contacts` (wrong path, and the login-credential table).
  New public endpoint `POST /api/messages` stores these messages.
- A wrong password triggered the global 401 handler, which reloaded to /login and hid the error message.
- Refreshing any page briefly treated the user as logged out (session loaded in an effect), kicking
  them to /login from Orders/Profile.
- Profile page never sent the new password, so password changes silently did nothing.
- `Users.js` used `/users/...` paths (page isn't routed, but paths are fixed).
- All ESLint warnings fixed, so `CI=true npm run build` passes.

## Backend bugs
- Expired/invalid JWT caused a 500 on every request (including public book listing) instead of a 401.
- Removed duplicate `JwtAuthenticationFilter`; `JwtAuthFilter` now runs only inside the security chain.
- `PUT /api/book/update` saved the raw request body: it wiped cover images and, via orphanRemoval,
  deleted that book's order lines. It now updates fields on the stored book.
- Deleting a book cascaded into customers' past orders. Now returns 409 if the book has been ordered.
- Cancelling an order now puts the stock back.
- Duplicate email registration was allowed, which later made login fail with a 500. Now returns 409.

## Security
- `/auth/register` let anyone register with `"role": "ADMIN"`. Role is now always CUSTOMER.
- Any logged-in user could edit, view or deactivate any other user. Now self-or-admin only.
- Profile updates forced role to CUSTOMER, demoting admins who edited their profile. Role is now kept.
- `/api/contacts` let any logged-in user list all emails + password hashes or overwrite another
  user's password. Now admin-only.
- Password hashes are no longer included in any JSON response.
