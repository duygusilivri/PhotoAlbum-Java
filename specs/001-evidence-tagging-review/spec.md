# Feature Specification: Evidence Tagging and Moderation Review

**Feature Branch**: `001-evidence-tagging-review`

**Created**: 2026-12-16

**Status**: Draft - ready for planning; human review pending

**Input**: User description: "Add evidence tagging and moderation review to the photo
gallery. Centre staff upload photos of learner coursework as evidence. Each upload can
be tagged with a pseudonymous learner ID and a unit code. Staff can filter the gallery
by unit code. A reviewer can mark an item as Reviewed with a short comment, and the
system records who reviewed it and when. Keep the current upload, gallery, detail and
delete behaviour and URLs unchanged."

**Human Review**: Pending; this specification, its implementation plan and the pull
request require human approval before merge.

## Scope Baseline

The scope comes from the requested journeys, the repository constitution and inspection
of the existing gallery, upload, detail, delete and photo-delivery contracts. There are
five existing URL contracts to preserve and three additions: optional evidence tags,
unit-code filtering and a recorded moderation review.

**Actors**: Centre staff upload and find coursework evidence. A reviewer records a
moderation decision. For this feature, both use the existing administrator account.
Existing gallery visitors retain their current read access to photos, not the new
evidence metadata.

**In scope**: Optional tags during upload; displaying saved tags; filtering the gallery
by one unit code; marking an individual item Reviewed with a comment, reviewer identity
and timestamp; compatibility for existing untagged photos and existing clients.

**Out of scope**: Individual reviewer accounts, new roles or an account-management
system; learner names or learner-directory lookup; automatic moderation;
approval/rejection workflows; review assignment; bulk review; tag editing after upload;
reopening, editing or keeping a history of completed reviews; retained review audits
after evidence deletion; in-place photo replacement; changes to existing photo-reading,
upload or delete permissions.

### Existing URL Contracts

| Existing contract | Behaviour that remains available |
|-------------------|----------------------------------|
| `GET /` | Open the gallery; omitting the new filter continues to show all photos in the existing order. |
| `POST /upload` | Upload one or more files, including requests without new tags; preserve existing response fields and per-file success/failure reporting. |
| `GET /detail/{id}` | View the photo, existing metadata and previous/next navigation; an unknown item continues to redirect to the gallery. |
| `POST /detail/{id}/delete` | Delete the photo and its associated review from existing gallery/detail controls and redirect to the gallery with feedback; existing authentication requirements remain. |
| `GET /photo/{id}` | Existing image links continue to return photo content; missing content remains not found. |

These are compatibility constraints, not a design for new interfaces. The current
gallery, detail pages and photo content are publicly readable; upload and delete require
authentication. The current application has a single configured administrator account,
so recording its username identifies an account, not necessarily an individual person.

### Resolved Product Decisions

- **Reviewer identity and permission**: The user chose the existing administrator
  account. Record its authenticated username and the system time. This is account-level
  attribution, not proof of which individual used shared credentials. No separate
  reviewer role or individual account model is part of this feature.
- **Metadata visibility**: The user chose authenticated staff/reviewers only. All new
  learner/unit tags, review status, comment, reviewer username and review time, together
  with unit filtering, are restricted to users authenticated as the existing administrator.
  Existing public photo/gallery/detail access is unchanged.

## Clarifications

### Session 2026-12-16

- Q: When evidence is deleted or replaced, what happens to its review? → A: Delete the
  review with its evidence. A replacement upload is a new item, starts Unreviewed and
  inherits no review details; no separate audit is retained.
- Q: What maximum review comment length is required? → A: 500 characters after trimming
  surrounding whitespace; blank comments are invalid and longer comments are rejected,
  never truncated.
- Q: How should unit codes be validated? → A: Optional free text, 1-32 characters after
  trimming when supplied, with no format or catalogue check. Blank means no tag or filter;
  matching is case-insensitive and exact after trimming.

## User Scenarios & Testing *(mandatory)*

### User Story 1 - Keep Existing Photo Journeys Working (Priority: P1)

An existing gallery user continues to upload, browse, open and delete photos using the
same controls and links, without supplying evidence tags or completing a review.

**Why this priority**: Evidence management must not break established photo workflows
or invalidate existing links.

**Independent Test**: Exercise all five existing URL contracts with an existing untagged
photo and a new upload that omits both tags.

**Acceptance Scenarios**:

1. **Given** existing photos without tags or reviews, **When** a visitor opens the
   unfiltered gallery and an existing detail link, **Then** the photos, original metadata,
   image links and previous/next navigation continue to work.
2. **Given** a staff member allowed to upload, **When** they submit valid photos without
   either new tag, **Then** the upload succeeds as before and each new item is Unreviewed.
3. **Given** a permitted delete operation on either a reviewed or unreviewed photo,
   **When** the user deletes it using an existing control, **Then** the photo and any
   associated review comment, reviewer identity and review time are removed, no separate
   review audit remains, and the existing gallery redirect and feedback are preserved.
4. **Given** a mixture of valid and invalid files, **When** they are uploaded together,
   **Then** existing validation and per-file success/failure reporting remain intact.
5. **Given** an unauthenticated caller, **When** they use an existing upload or delete
   action, **Then** the current authentication requirement is not weakened.
6. **Given** a photo that has tags and a completed review, **When** an unauthenticated
   visitor opens its gallery card, detail view or image link, **Then** the existing photo
   experience works without exposing any new evidence metadata, review controls or filter.

### User Story 2 - Tag Coursework Evidence During Upload (Priority: P1)

Centre staff add a pseudonymous learner ID and a unit code when uploading coursework
photos so the evidence can be identified without storing learner names.

**Why this priority**: Evidence needs a learner reference and unit context while keeping
the current optional, multi-photo upload journey.

**Independent Test**: Upload photos with both tags, either tag alone and neither tag;
revisit each item and confirm that the submitted associations persist.

**Acceptance Scenarios**:

1. **Given** a valid photo, learner ID `L-1042` and unit code `UNIT-03`, **When** staff
   upload the photo, **Then** the item retains both tags after refresh and reopening.
2. **Given** several valid photos selected in one submission, **When** staff supply a
   learner ID and unit code for that submission, **Then** every successfully uploaded
   photo receives the same supplied tags and failed files create no evidence records.
3. **Given** an omitted or whitespace-only tag, **When** staff upload a valid photo,
   **Then** that tag is absent rather than required or replaced with a made-up value.
4. **Given** an overlong tag, **When** staff attempt the upload, **Then** an accessible
   field-level error explains the limit and no photo is saved with a truncated or invalid
   tag. Staff can correct the value and retry.
5. **Given** staff authenticated as the existing administrator, **When** they open an
   item's detail view, **Then** they can distinguish its learner ID, unit code and missing
   tags from the original photo metadata.
6. **Given** a unit code of 1 or 32 characters after trimming, including spaces or
   punctuation within a free-text code, **When** staff upload a valid photo, **Then**
   the code is accepted without requiring a prescribed format or approved-list match.
7. **Given** a unit code of 33 characters after trimming, **When** staff submit an upload,
   **Then** the submission is rejected with a field-level limit error before photos are
   saved; the code is not truncated or silently omitted.

### User Story 3 - Record a Moderation Review (Priority: P1)

A reviewer authenticated as the existing administrator opens an evidence item, writes a
short comment and marks it Reviewed. Authenticated staff can see the decision, the
administrator username that made it and when.

**Why this priority**: A review needs a reliable attribution and time, not just a visual
status change.

**Independent Test**: Review an unreviewed item as a permitted reviewer, revisit it and
verify that status, comment, reviewer identity and timestamp remain consistent. Exercise
comment lengths of 0, 1, 500 and 501 characters after trimming.

**Acceptance Scenarios**:

1. **Given** an Unreviewed item and a reviewer authenticated as the existing administrator,
   **When** the reviewer submits a valid comment and confirms Reviewed, **Then** the
   item becomes Reviewed and the
   comment, authenticated administrator username and system-recorded review time are
   recorded together.
2. **Given** a Reviewed item and authenticated staff, **When** they revisit its detail
   view, **Then** they see the saved comment, reviewer identifier and
   review time with an explicit timezone; the gallery identifies the item's review state.
3. **Given** a comment that is empty after trimming or contains 501 or more characters
   after trimming, **When** a reviewer submits it, **Then** a clear, accessible error is
   shown, no comment is truncated and the item remains Unreviewed.
4. **Given** a caller not authenticated as the existing administrator, **When** they
   attempt to submit a review, **Then** access is denied and no status, comment, reviewer
   identity or timestamp changes.
5. **Given** an item already Reviewed, **When** a review is resubmitted or two reviewers
   submit concurrently, **Then** at most one completed review is retained, no review
   attributes are silently overwritten, and the later caller is told it is already reviewed.
6. **Given** an item deleted before review submission or a failed save, **When** a review
   is submitted, **Then** the reviewer receives an explicit failure and no partial or
   orphaned review is presented as successful.
7. **Given** an authenticated administrator, **When** a review submission tries to supply
   a different reviewer username or review time, **Then** the saved attribution and time
   come only from the authenticated account and the system, not the supplied values.
8. **Given** an unauthenticated visitor, **When** they request new evidence or review
   metadata directly rather than through visible controls, **Then** none is disclosed.
9. **Given** previously Reviewed coursework, **When** staff upload a replacement photo,
   even with the same filename or content, **Then** the upload creates a new Unreviewed
   item with no inherited comment, reviewer identity or review time. The old review
   remains attached only to the old photo until that photo is deleted.
10. **Given** a Reviewed item whose deletion fails, **When** staff reopen the surviving
    item, **Then** its review is unchanged and the deletion was not reported as successful.
11. **Given** an Unreviewed item and an authorised reviewer, **When** a submitted comment
    has exactly 1 or 500 characters after trimming, **Then** the review is accepted and
    the complete trimmed comment is retained.

### User Story 4 - Find Evidence for a Unit (Priority: P2)

Staff authenticated as the existing administrator enter a unit code to narrow the gallery
to relevant coursework evidence and clear the filter to return to the existing full gallery.

**Why this priority**: Unit filtering reduces browsing effort without introducing a
separate gallery or changing existing links.

**Independent Test**: As authenticated staff, prepare photos with two different unit
codes and an untagged photo; filter by each code, a nonexistent code and an empty value.

**Acceptance Scenarios**:

1. **Given** items tagged `UNIT-03`, `UNIT-04` and no unit, **When** staff filter by
   `UNIT-03`, **Then** only `UNIT-03` items appear, retaining their existing relative order.
2. **Given** a unit code with different letter case or surrounding whitespace, **When**
   staff filter by it, **Then** the same items match as for the trimmed, case-insensitive
   exact code; partial codes do not match.
3. **Given** an active filter with no matching evidence, **When** the gallery is displayed,
   **Then** a clear empty-state message and a way to clear the filter are available.
4. **Given** an active filter, **When** staff clear it or open the gallery without a
   filter, **Then** all photos are available again, including items without a unit code.
5. **Given** an item opened from a filtered gallery, **When** its existing detail link
   or previous/next controls are used, **Then** the existing detail URL and global
   previous/next navigation behaviour are unchanged.
6. **Given** an unauthenticated caller, **When** they attempt to apply a unit filter
   directly, **Then** authentication is required and no matching subset, unit information
   or result count is disclosed; the ordinary unfiltered public gallery remains available.
7. **Given** a nonblank unit code of at most 32 characters that matches no stored item,
   **When** staff apply the filter, **Then** the code passes validation and the gallery
   shows the no-matches state rather than an invalid-code error.
8. **Given** a unit filter of 33 characters after trimming, **When** staff apply it,
   **Then** an accessible length error is shown, the invalid filter is not applied and
   the result is not misrepresented as no matches.

### Edge Cases

- Old photos have neither tag nor review: show absent tags and Unreviewed, never fabricated
  learner associations, reviewer identities or review times.
- A mixed-success multi-file upload applies tags only to files that actually persist.
- Learner IDs differing by case remain distinct opaque identifiers; unit-code matching
  ignores case and surrounding whitespace but is not a substring search.
- Unit codes have no prescribed pattern or approved-list membership requirement.
  Internal spaces and punctuation are valid within the 32-character limit; an unknown
  valid-length code yields no matches, whereas an overlong filter is a validation error.
- Comments and tag values containing display-sensitive characters are treated as text,
  not executable or formatting instructions.
- A failed unit-filter request shows an error rather than claiming that no evidence exists.
- Restricted metadata must not leak through public responses, page markup, image
  responses or a previously authenticated view served to an unauthenticated visitor.
- Deleting a Reviewed item remains allowed under existing delete permissions; this feature
  does not add retention locks or require moderation before deletion. Successful deletion
  removes its entire review without retaining a separate audit; failed deletion leaves
  the surviving item and its review intact.
- A replacement is a new upload, not an in-place content update. It starts Unreviewed,
  even if its filename or bytes match an old item; a review never transfers between items.
- Repeated review submissions and simultaneous review attempts cannot overwrite the first
  completed review or produce mixed reviewer/comment/time attributes.

## Requirements *(mandatory)*

### Functional Requirements

- **REQ-001**: The system MUST preserve the five existing URL contracts and the upload,
  gallery, detail, image-delivery and delete behaviours described above.
- **REQ-002**: Uploads MUST allow an optional pseudonymous learner ID and an optional unit
  code independently; omitting both MUST remain valid.
- **REQ-003**: The system MUST persist each supplied tag against each successfully uploaded
  photo in the submission and MUST NOT associate failed files with saved evidence.
- **REQ-004**: Tags MUST have surrounding whitespace removed; whitespace-only tags MUST
  be absent. Learner IDs MUST retain their supplied case; unit codes MUST compare using
  case-insensitive exact matching.
- **REQ-005**: Learner IDs MUST be limited to 64 characters and unit codes to 32 characters
  after trimming. A supplied unit code MUST be free text of 1-32 characters after
  trimming, without a format or catalogue check; blank remains absent under REQ-004.
  These unit-code rules MUST apply to both tagging and filtering. Overlong supplied tags
  MUST reject the upload submission before photos are saved, with an accessible error
  and no truncation or silent omission. An overlong unit filter MUST be rejected without
  applying it or presenting it as a valid filter with no matches.
- **REQ-006**: Permitted viewers MUST be able to see saved tags in the photo detail view
  and distinguish missing tags from supplied values.
- **REQ-007**: Staff MUST be able to filter the existing gallery by one unit code, see the
  active filter, and clear it. A filter MUST return only exact matching codes under
  REQ-004, omit untagged items and preserve the existing relative ordering.
- **REQ-008**: An omitted, empty or cleared filter MUST restore the full gallery; no
  matches MUST produce an explicit empty state with a clear-filter action.
- **REQ-009**: New and existing evidence without a completed review MUST be Unreviewed.
  Tags and reviews MUST remain optional for existing upload, browsing and delete flows.
- **REQ-010**: An authorised reviewer MUST be able to mark one existing item Reviewed
  using a comment of 1-500 characters after trimming surrounding whitespace. A comment
  empty after trimming or longer than the confirmed 500-character maximum MUST be
  rejected without truncation or a change to review state.
- **REQ-011**: A completed review MUST persist Reviewed status, comment, reviewer identity
  and the system-recorded review time together. The reviewer MUST NOT be able to supply
  an arbitrary review timestamp or impersonate a different recorded reviewer.
- **REQ-012**: Permitted viewers MUST see review state in the gallery and detail view,
  and the completed review's comment, reviewer identifier and time in the detail view.
  Displayed times MUST identify their timezone.
- **REQ-013**: An item MUST have at most one completed review in this feature. Repeat or
  concurrent submissions MUST NOT silently overwrite it; failed or missing-item
  submissions MUST provide feedback without a partial or orphaned review.
- **REQ-014**: The system MUST accept review submissions only from users authenticated
  as the existing administrator. The recorded reviewer identifier MUST be that account's trusted
  authenticated username, not a user-entered identity. This feature MUST NOT introduce
  individual reviewer accounts or new roles, and the audit MUST be described as
  account-level attribution.
- **REQ-015**: The system MUST restrict new learner/unit tags, review status, comments,
  reviewer identifiers, review times and unit filtering to users authenticated as the
  existing administrator. Unauthenticated visitors MUST retain existing
  unfiltered photo/gallery/detail access without receiving new metadata, filtered
  subsets or unit-result counts, including through direct requests or public responses.
- **REQ-016**: Learner identification MUST use pseudonymous IDs only, never learner names.
  This feature MUST NOT introduce learner-name fields, name-to-ID mappings or learner
  names in comments or logs. Reviewer identity MUST NOT be confused with learner identity.
- **REQ-017**: New and changed controls, errors and status information MUST meet WCAG 2.2
  AA, including complete keyboard operation, visible focus, accessible labels, sufficient
  contrast and information that does not rely on colour alone.
- **REQ-018**: Validation and save failures MUST give explicit, accessible feedback;
  displayed tags and comments MUST be treated as text, and failure MUST NOT appear as
  successful upload, an empty matching gallery or a completed review.
- **REQ-019**: Successful evidence deletion MUST remove its associated review, including
  comment, reviewer identity and review time, with no retained review audit. A failed
  deletion MUST leave any surviving evidence and its review intact. Replacement MUST
  use a new upload that starts Unreviewed with no inherited review attributes; no in-place
  replacement action is introduced.

### Key Entities *(include if feature involves data)*

- **Evidence item**: An existing photo and its unchanged identifier/content/metadata,
  optional learner ID, optional unit code and review state.
- **Pseudonymous learner ID**: An opaque coursework association supplied by staff; not a
  learner name and not a new learner profile or name lookup.
- **Unit code**: A staff-supplied unit reference used to group evidence by exact code.
  When present it is free text of 1-32 characters after trimming, with no prescribed
  format or approved-list check. No managed unit catalogue is introduced.
- **Moderation review**: At most one completed review belonging to an evidence item,
  with a comment of 1-500 characters after trimming, reviewer identifier and review
  timestamp. Its lifetime is bound
  to that item: deleting the item removes the review, and a new upload never inherits it.
- **Reviewer**: An actor using the existing authenticated administrator account to
  complete a review. The stored username identifies that account, not a separate
  individual reviewer profile.

### Repository Guardrails *(mandatory)*

- **Behaviour and URLs (Constitution I)**: REQ-001 and User Story 1 preserve all five
  existing contracts. Omitted tags and filters remain backward compatible; Reviewed
  status does not block existing deletion.
- **Architecture (Constitution II)**: Extend the established application patterns.
  No framework replacement is requested. Any proposed new framework requires a recorded,
  human-reviewed decision before adoption; implementation choices belong in the plan.
- **Schema (Constitution III)**: Persisted tags and review attributes are a schema change.
  The plan and pull request MUST include or link migration and rollback notes, covering
  existing untagged/Unreviewed records, preservation of photo content and identifiers,
  rollback compatibility and the treatment or loss of newly entered metadata.
- **Accessibility (Constitution IV)**: REQ-017 applies to upload tag inputs, filter and
  clear controls, review form, validation errors and review-state displays.
- **Learner data (Constitution V)**: REQ-016 permits pseudonymous learner IDs only; this
  feature does not introduce learner names or a learner directory.
- **Credentials (Constitution VI)**: Credentials MUST come from environment variables;
  no secrets may be committed in code, configuration, examples or documentation. Any
  use of the existing administrator credentials under REQ-014 must respect this rule.
- **Automated tests (Constitution VII)**: New behaviour MUST have automated coverage of
  tagged/untagged and mixed-success uploads, unit matching and reset, review validation,
  attribution and authorisation, metadata visibility, repeated/concurrent review,
  legacy records and all affected existing URL contracts. Existing tests MUST stay green.
  Changed UI also requires keyboard/focus and applicable accessibility verification.
- **Human review (Constitution VIII)**: Human approval of this spec, the plan and the
  pull request MUST be recorded before merge; automated checks are not approval.

## Success Criteria *(mandatory)*

### Measurable Outcomes

- **SC-001**: All existing upload, gallery, detail, image and delete acceptance scenarios
  pass unchanged for untagged photos and existing links; supplying evidence tags is
  never a prerequisite for those journeys.
- **SC-002**: In all accepted tagged-upload scenarios, every successfully uploaded photo
  retains exactly its submitted learner/unit associations after refresh and reopening,
  and failed files produce no evidence records.
- **SC-003**: For a set containing at least two unit codes and an untagged photo, every
  unit-filter scenario returns all and only matching items, and clearing the filter
  restores every item. Codes of 1 and 32 characters pass validation, 33-character codes
  are rejected without truncation, and valid-length unknown codes produce no matches
  rather than invalid-code errors.
- **SC-004**: While its evidence exists, every successful moderation scenario displays a
  single consistent Reviewed record with its comment, reviewer and timestamp after
  reopening; invalid, unauthorised, repeated and conflicting submissions never silently
  alter a completed review. Comment boundaries of 1 and 500 characters after trimming
  are accepted in valid review submissions; 0 and 501 are rejected without truncation.
- **SC-005**: Staff can tag a normal upload, apply/clear a unit filter and complete a review
  using the keyboard alone, without a keyboard trap or invisible focus, and all changed
  UI meets applicable WCAG 2.2 AA criteria.
- **SC-006**: In the representative acceptance dataset of 1,000 evidence items, at least
  95% of unit-filter and review-save actions show their result or confirmation within
  two seconds of submission, excluding initial photo transfer time.
- **SC-007**: All anonymous metadata-access, unit-filter and moderation attempts in the
  acceptance scenarios disclose no restricted metadata and make no moderation change;
  authorised staff can complete those journeys using the existing administrator account.
- **SC-008**: Every successful evidence-deletion scenario removes all associated review
  attributes, every failed deletion preserves the surviving item's review, and every
  replacement-upload scenario starts Unreviewed without inherited review attributes.

## Assumptions

- "Can be tagged" means that each tag is independently optional. Staff use one learner
  ID and one unit code per upload submission; all successful files in that submission
  share those values. Different associations require separate submissions.
- The default learner-ID maximum is 64 characters. The confirmed unit-code limit is
  1-32 characters after trimming when supplied, without a format or catalogue check;
  whitespace-only input remains absent for tagging or filtering.
  The confirmed review-comment maximum is 500 characters after trimming, with at least
  one non-whitespace character required. Unit codes compare case-insensitively and
  exactly after trimming; there is no learner or unit catalogue to validate against.
- A review is a one-time completed decision. Editing tags, editing a completed review,
  reopening it and review history are outside this feature. The confirmed lifecycle
  deletes reviews with their evidence and treats replacement as a new Unreviewed upload.
- Existing photos remain untagged and Unreviewed; there is no inferred or fabricated
  historical attribution.
- Staff submit pseudonymised learner IDs and coursework that does not introduce learner
  names through filenames, image content or comments. Automated identity detection,
  name lookup and image redaction are not introduced by this feature.
- The user confirmed existing-administrator account attribution and staff-only new
  metadata/filtering. Shared use of the administrator account cannot identify which
  individual performed a review; per-person audit is explicitly not claimed.
- Preserving current public photo access does not make learner data anonymous. Images
  and existing photo metadata remain public; new evidence metadata is restricted.
- The performance acceptance dataset and two-second threshold are proposed defaults
  for human review, not measured claims about the existing application.
- Technical choices, credential configuration, migration steps and rollback steps
  are planning work; no application implementation is included in this specification.
