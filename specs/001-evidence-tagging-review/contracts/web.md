# Web and Service Contracts

**Status**: Proposed implementation contracts; existing URLs remain unchanged.  
**References**: [spec.md](../spec.md), [data-model.md](../data-model.md).

## Access and Trust

The existing configured administrator with `ROLE_ADMIN` is the only staff/reviewer
identity. Keep HTTP Basic and environment-sourced credentials; no identity service,
new roles, login framework or individual-account provisioning.

For staff-only operations require authenticated ADMIN at the HTTP boundary and enforce
the same policy in new service commands/filter methods. Derive reviewer identity from
the trusted Spring Security context, never a request field. Derive `canViewEvidence`
on the server; request booleans or hidden controls do not grant permission.

Anonymous responses must omit learner ID, unit code, review status, comment, reviewer
identity and review time, including hidden fields, data attributes, scripts and headers.
Never serialise the entity wholesale. Authentication-dependent pages/responses use
`Cache-Control: private, no-store` and `Vary: Authorization, Cookie`.

## Existing Contracts and Additions

### GET /

- Anonymous or authenticated with **no** `unitCode` parameter: existing newest-first
  gallery. Only ADMIN receives evidence tags/status and the new controls.
- Presence of `unitCode`, including an empty value: ADMIN required. Return the existing
  HTTP Basic challenge for no/invalid credentials; an authenticated non-admin is forbidden.
  The public gallery without this parameter is not restricted.
- Add a public, keyboard-accessible "Staff evidence access" link to `/?unitCode=` so the
  browser can obtain existing Basic authentication without a new login endpoint.
- An empty/whitespace code returns all photos after authentication. A nonblank code of
  1-32 code points applies trimmed, case-insensitive exact matching; no catalogue check.
  Unknown valid code: 200 with a no-matches message and clear-filter link to `/`.
- Overlong filter: 400 with a field error, retained attempted value and no applied
  result set; do not show "no matching photos" or falsely imply success.
- Database failure on the touched gallery/filter path: explicit error response/page
  (500) rather than the current catch-all empty-list success shape.

### POST /upload

Preserve multipart `files`, all existing upload validations and independent per-file
results. Add optional multipart `learnerId` and `unitCode`, shared by all files in this
submission. Validate both tags **before** invoking any file-save operation. Missing tags
preserve old clients.

Invalid tags: HTTP 400; keep `success: false` and `error`; add field-keyed `fieldErrors`
for accessible display. No files have been saved and no input is silently truncated.
File-specific failures continue to appear in the existing per-file response.

The existing successful/mixed-success response retains:

```json
{
  "success": true,
  "uploadedPhotos": [
    {
      "id": "photo-uuid",
      "originalFileName": "coursework.jpg",
      "filePath": "/uploads/compatibility-name.jpg",
      "uploadedAt": "existing-format-unchanged",
      "fileSize": 128,
      "width": 1,
      "height": 1
    }
  ],
  "failedUploads": [
    { "fileName": "invalid-file", "error": "Existing validation message" }
  ]
}
```

For authenticated ADMIN only, each successful entry may add `learnerId`, `unitCode` and
derived `reviewStatus` for safe immediate display. Use explicit response mapping, not
Jackson serialisation of Photo, and never expose the review triple to an anonymous caller.
No new credential requirement or CSRF token is added to the legacy upload contract.

The browser reads tag inputs before automatic file-selection/drop upload. Tags remain
available to correct/retry after an error. When a filter is active, upload feedback must
not prepend nonmatching cards. Refresh the current gallery after success under a filter,
with generic feedback preserved, so database case matching and result ordering remain
authoritative; ordinary unfiltered upload keeps immediate feedback and new-card display.
Do not insert user-supplied values with `innerHTML`/HTML template interpolation; use text
nodes for touched feedback/card rendering.

### GET /detail/{id}

Keep public image, original metadata, IDs/links and global previous/next navigation.
An unknown photo still redirects to `/`.

Only ADMIN receives tags, derived review status, saved review details and an unreviewed
item's review form. Use escaped `th:text` output and a visible UTC timezone. No client
field controls reviewer identity/time. The existing detail template is extended, not
replaced with another frontend.

### POST /detail/{id}/review (new)

| Input/result | Contract |
|--------------|----------|
| Form body | `comment` only as business input; 1-500 code points after trimming |
| Authentication | Existing ADMIN required; unauthenticated requests passing CSRF validation are challenged, non-admin denied |
| Request forgery protection | Cookie-backed Spring Security CSRF token required for this new POST only; missing/invalid token is 403, potentially before the authentication challenge |
| Success | 302 redirect to the unchanged `/detail/{id}` with generic success feedback |
| Invalid/blank/overlong comment | 400, render existing detail with retained comment and field error; no review write |
| Missing/deleted item | 404 with accessible failure feedback; no insertion |
| Already Reviewed | 409 with accessible conflict feedback; original review unchanged |
| Partial review triple | 500/integrity error; never overwrite or quietly treat as Unreviewed |
| Storage failure | 500 with generic feedback; rollback and no partial review |

Use a form-specific object or explicit field extraction, never bind arbitrary Photo
properties. Extra `reviewedBy`/`reviewedAt` values are not trusted or persisted.
Place the success message on the detail page: the current template lacks the
gallery-style flash-message block, so add accessible feedback there.

Use the existing Spring Security `CookieCsrfTokenRepository` and a narrow request matcher
for the new review action, with a Thymeleaf hidden token. Keep the existing stateless
authentication policy; no session-based login. Explicitly retain old upload/delete
token exemptions rather than globally changing their established contracts.

### POST /detail/{id}/delete

Keep authentication, redirect to `/`, and existing success/missing/failure feedback.
Deleting the one Photo row also removes all review data. A failed transactional deletion
preserves the surviving row and review. Do not add a review lock, archive or retention
condition that blocks an otherwise permitted deletion.

### GET /photo/{id}

Keep public photo bytes, MIME type, no-cache headers and current missing/error handling.
Do not add evidence tags or review values to response headers or bytes. The feature does
not redact already uploaded content or change existing original-filename metadata.

## Service Operations

Extend `PhotoService`/`PhotoServiceImpl`, not a new service framework:

- Preserve existing `uploadPhoto(file)` and other callers; delegate the old upload
  signature to the tagged overload with empty tags.
- A normalised `EvidenceTags` value is validated before any file save; the service also
  validates direct tagged uploads to prevent bypassing HTTP validation.
- `getPhotosByUnitCode`: ADMIN check, shared unit normalisation, blank-to-unfiltered,
  exact-match repository query; propagate validation/storage failures explicitly.
- `reviewPhoto`: ADMIN check and trusted reviewer extraction, trimmed comment validation,
  injected clock, guarded update, typed Reviewed/already-reviewed/missing outcomes.
  Invalid partial triples and database failures are explicit errors, not success values.
- Keep each file upload in its own existing transactional service call; do not make a
  multi-file controller loop one all-or-nothing transaction. Review has its own short
  service transaction; no BLOB mutation, snapshot clone or separate audit write.

## Accessibility Acceptance

Extend `index.html`, `detail.html`, `upload.js` and `site.css` with native labelled fields,
keyboard-operable file-picker alternative, filter/apply/clear and review buttons,
visible focus, non-colour review-state text, associated field errors, accessible live
feedback and appropriate focus movement after errors. Keep click/drop upload available.
Meet applicable WCAG 2.2 AA criteria, including contrast and target/focus behaviour;
automated HTML assertions do not replace keyboard and rendered-contrast verification.
