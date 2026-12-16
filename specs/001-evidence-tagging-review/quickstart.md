# Implementation and Validation Quickstart

**Status**: Future implementation/release procedure, not completed feature validation.  
**Branch**: `001-evidence-tagging-review`  
**Plan**: [plan.md](plan.md)  
**Migration/rollback**: [data-model.md](data-model.md)

## 1. Before Implementation

Obtain human review of the spec and plan before merge. Reuse Boot 2.7.18/Java 8 and
existing Maven/JPA/Thymeleaf; do not provision external services. The plan contains the
unchecked work and JUnit cases; this planning step does not implement them.

Use the existing environment credential names:
`SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`,
`APP_ADMIN_USERNAME`, `APP_ADMIN_PASSWORD`. For the existing Compose setup,
`APP_USER`, `APP_USER_PASSWORD` and `ORACLE_PASSWORD` remain as documented.
Enter secrets privately into the environment/local ignored `.env`; do not put real
values in source, shell transcripts, URLs, tests or PR notes.

Do not launch a current artifact against retained evidence until the schema runbook's
DDL safeguards are applied: both current runtime profiles specify destructive `create`.

## 2. Canonical and Focused JUnit Commands

From the repository root in PowerShell, use an installed Java 8 JDK/Maven environment:

```powershell
mvn --version
mvn "-Dtest=PhotoServiceImplTests,PhotoRepositoryTests,PhotoReviewConcurrencyTests,PhotoWebTests" test
mvn test
```

The focused command is for **after** those test classes are implemented. Keep all new
tests discoverable by the normal `mvn test`; do not add another test runner or framework.
`PhotoAlbumApplicationTests` remains part of the full suite.

Use H2 and synthetic credentials through the existing `test` profile for ordinary tests.
Keep database-specific classes runnable against isolated Oracle through environment
datasource overrides, `SPRING_TEST_DATABASE_REPLACE=NONE` and an explicitly safe
`SPRING_JPA_HIBERNATE_DDL_AUTO` value. Never run default `create-drop` tests against
retained/shared Oracle data. Run concurrency tests with distinct worker transactions,
not the enclosing rollback transaction.

The planning baseline was one passing context test under host Java 17/Maven 3.6.3,
not Java 8/Oracle/browser validation. Docker was absent; Node 22.24.0 was available;
the workspace has no installed Playwright test package. Recheck capabilities when
executing; do not install dependencies merely to produce a planning result.

## 3. Forward Schema Rehearsal

Follow the complete [migration note](data-model.md#forward-migration-note):
write pause, verified backup/restore, one-instance JPA `update`, five nullable additions,
halt on DDL error, then check counts/IDs/BLOB hashes and null legacy values.

Use the existing Oracle setup on an isolated schema/copy; no new cloud service is needed.
Verify VARCHAR2 character semantics with multilingual/supplementary values, review
timestamp UTC round trips and hydration of every mapped native-query method. Confirm
that a second restart with `update` retains data.

Do not treat H2 success as proof of Oracle DDL or concurrency. A missing Oracle capability
leaves this evidence pending; it does not permit a silent fallback sign-off.

## 4. Start Only After Implementation and Schema Safeguards

Use the existing Java launch/debug workflow for `com.photoalbum.PhotoAlbumApplication`,
or the repository's existing container workflow on a host with Docker. Provide the
environment values privately and confirm HTTP readiness at `http://localhost:8080/`.
Do not start a second app instance against the same schema during migration.

No new health service, external identity provider or storage service is part of this plan.
Do not stop or reset another user's application/database to obtain a test environment.

## 5. Acceptance Journeys

1. **Legacy/public**: Visit `/`, an old `/detail/{id}` and its `/photo/{id}` without
   credentials. Photos and existing metadata/navigation work; no learner/unit/review
   metadata occurs in page source, JSON or headers. Existing old upload/delete requests
   without new parameters/tokens retain their prior authentication/response behaviour.
2. **Staff access**: Follow "Staff evidence access" (`/?unitCode=`) and authenticate with
   the configured administrator. New metadata/controls appear only after authentication.
   Record that the reviewer is an account username, not an individually identified person.
3. **Tags**: Before selecting/dropping files, enter `L-1042` and `UNIT-03`. Upload a valid
   image alongside an invalid file; only successful evidence receives tags. Reopen to
   verify persistence. Repeat with either/no tags and Unicode/length boundaries.
   An overlong supplied tag rejects the entire submission before any file save.
4. **Filter**: Mix `UNIT-03`, `UNIT-04` and untagged items. Check exact match, trimmed
   mixed case, literal `%`/`_`, unknown code, 32/33-character boundaries and clear/reset.
   Anonymous direct filtering must challenge without disclosing a matching subset/count.
   Upload a nonmatching item under an active filter: report success without adding an
   incorrect gallery card. Detail/global navigation URLs remain unchanged.
5. **Review**: Enter a valid comment and submit. Confirm saved Reviewed status, comment,
   administrator username and UTC time after refresh. Comments of 1/500 characters pass;
   blank/501 fail without truncation. Forged reviewer/time values are not accepted as
   attribution. Missing CSRF, missing credentials and duplicate submissions cannot write.
6. **Lifecycle**: Review then delete through the old URL; the review disappears with its
   photo. Upload the same filename/content: the new UUID is Unreviewed with no inherited
   attributes. Exercise failed deletion and simultaneous review/delete using tests.
7. **Accessibility**: Complete picker/upload tags, filter/clear and review using keyboard
   alone. Check visible/unobscured focus, labels, announced errors/status, non-colour
   review status, reflow and rendered contrast against WCAG 2.2 AA.

Use the existing integrated browser tools for rendering/JS checks; no project Playwright
package is required. If browser execution fails, record that failure independently of
Oracle availability, retain MockMvc evidence and require manual rendered/accessibility
verification. Do not label unexecuted JS or contrast checks passed.

For SC-006, use an isolated dataset of 1,000 synthetic items, record hardware/runtime/DB
and at least 100 filter and 100 review-save observations on distinct unreviewed items.
At least 95% of each operation's confirmations must be within two seconds. Exclude initial
photo transfer; do not time repeat-review conflicts instead of real saves.

## 6. Rollback Rehearsal and Record

Follow the complete [rollback note](data-model.md#rollback-note). Stop writers, preserve
a verified backup, then set `SPRING_JPA_HIBERNATE_DDL_AUTO=none` **before** starting the
old artifact. Prefer retaining nullable new columns; new metadata is then unavailable to
old code but remains stored until rows are deleted. Recheck all old URLs and BLOBs.

Removing the new columns is an explicitly approved destructive operation; JPA does not
automatically reverse the schema. A backup restore may discard later writes and requires
an explicit recovery decision. No destructive rollback command is executed here.

Record command exit codes/counts, Java 8 proof, Oracle migration/restart/rollback evidence,
anonymous/staff access results, browser/accessibility results and timing observations in
the implementation PR. Keep real learner data and secrets out of those records.
