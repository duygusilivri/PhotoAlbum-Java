# Data Model and Schema Runbook

**Feature**: Evidence Tagging and Moderation Review  
**Status**: Full-feature design proposed; unit-only P01 foundation implemented and tested
with H2. No Oracle schema changes or migration/rollback rehearsals executed.
**Decision**: Extend existing Photo; see [research.md](research.md) for the comparison.

## Existing Entity

Keep the `Photo` JPA entity, `PHOTOS` table, UUID primary key, BLOB photo content,
original/stored filename, compatibility path, file size, MIME type, upload timestamp,
dimensions and existing upload-time index unchanged. In particular do not recreate or
rename the table, change photo IDs, replace BLOB storage or reinterpret `uploadedAt`.

## Unit-Only P01 Stage

This implemented foundation adds only nullable `Photo.unitCode` / `UNIT_CODE`, not the
other four proposed fields below. It includes immutable `EvidenceTags`, shared Java 8
normalization and the five existing native entity projections. No upload tagging API,
gallery filter, staff unit display, learner field or review behavior is delivered yet.
Legacy upload constructors remain compatible and leave the unit null; the statistics
query retains its original twelve-column `Object[]` shape. Do not mark the full-feature
foundation or stories complete on the strength of this subset.

Units trim leading/trailing code points accepted by `Character.isWhitespace` or
`Character.isSpaceChar`; blank becomes null. Stored case, internal whitespace and
punctuation are retained. The limit is 32 Unicode code points, not UTF-16 code units;
overlong input is rejected without truncation. No unit value enters `Photo.toString`.

The mapping explicitly uses `VARCHAR2(32 CHAR)`, independent of session
`NLS_LENGTH_SEMANTICS`. Oracle's [VARCHAR2 documentation](https://docs.oracle.com/en/database/oracle/oracle-database/21/sqlrf/Data-Types.html#GUID-0DC7FFAA-F03F-4448-8487-F2592496A510)
defines `CHAR` in database-character-set code points, not bytes. Use an Oracle character
set supporting the full Unicode range, such as AL32UTF8; a legacy character set is not
made Unicode-capable by this column definition. Verify actual charset, JDBC round trips
and supplementary-character boundaries on isolated Oracle before release. H2 Oracle-mode
tests cover multibyte BMP storage and native hydration, while Java tests cover
supplementary-code-point normalization; neither certifies Oracle storage.

### Staged Forward Migration

1. Pause writes for an approved deployment window. Record the deployed artifact, effective
   configuration, Oracle version/charset/schema, photo count, IDs, BLOB hashes and
   timestamps. Verify an access-controlled backup restores on an isolated copy.
2. Both new runtime profiles now default to `update` plus
   `hibernate.hbm2ddl.halt_on_error=true`. Explicitly set
   `SPRING_JPA_HIBERNATE_DDL_AUTO=update` for deployment, check all profile/environment/
   command-line overrides, and reject `create` or `create-drop` against retained data.
   Keep test `create-drop` isolated.
3. Rehearse a single new instance on the isolated copy. Hibernate should add only nullable
   `UNIT_CODE VARCHAR2(32 CHAR)` with no backfill or default. Check `USER_TAB_COLUMNS`
   (`CHAR_USED`, `CHAR_LENGTH`, `DATA_LENGTH`), boundary inserts and all five native
   entity projections. Stop on errors or unexpected changes; Oracle DDL may commit
   independently, so failed startup does not mean schema rollback.
4. Verify old counts/IDs/BLOBs/metadata/timestamps and null units, retain a synthetic unit
   across restart with `update`, and exercise legacy gallery/upload/detail/image/delete
   flows. No UI tagging/filter test is claimed at this foundation stage.
5. Only after successful rehearsal repeat the approved steps on the target, verify again
   and resume traffic. Record the outcome without copying sensitive values into logs.
   If expansion is partial, keep writes paused, inspect/fix the cause and rehearse
   idempotent restart on another copy; never repair with `create`.

### Staged Rollback

1. Pause writes, stop the new artifact and take a fresh controlled backup.
2. **Before starting the previous artifact**, set
   `SPRING_JPA_HIBERNATE_DDL_AUTO=none`; its bundled runtime defaults may still be
   destructive `create`.
3. Restore only the previous application, retaining nullable `UNIT_CODE`. Old mappings
   ignore the column and old uploads leave it null. Verify all legacy flows; deleting a
   photo also deletes its unit. The old application cannot use unit metadata.
4. Redeploy only the corrected/rehearsed unit artifact with `update`. There is no automatic
   contraction: dropping `UNIT_CODE` loses all units and requires separate explicit
   approval, DBA review and a restorable backup. If expansion damaged old data, restore a
   verified backup and account for writes lost since that point.

The following sections retain the proposed **full-feature** design and five-column
runbook. They are not instructions to expand beyond this one-column stage.

## Additive Fields

| Java property | Java 8 type | Column | Mapping and domain constraint |
|---------------|-------------|--------|-------------------------------|
| `learnerId` | String | `LEARNER_ID` | Nullable, length 64; trimmed, case preserved, pseudonymous only |
| `unitCode` | String | `UNIT_CODE` | Nullable, length 32; trimmed free text; case-insensitive exact filter |
| `reviewComment` | String | `REVIEW_COMMENT` | Nullable, length 500, `updatable=false`; nonblank only on completed review |
| `reviewedBy` | String | `REVIEWED_BY` | Nullable, length 255, `updatable=false`; trusted configured account username |
| `reviewedAt` | LocalDateTime | `REVIEWED_AT` | Nullable TIMESTAMP, `updatable=false`; UTC by explicit application convention |

Use `javax.persistence` mappings and service validation with the existing validation
dependency. Review fields are populated exclusively by the guarded native command.
Tag fields are set only during successful upload creation. They are never populated by
mass binding a Photo from a web request. Existing rows need no backfill or default values.

No new entity, table, foreign key, status column, audit archive, version column or
external data store is introduced. No speculative unit index is added: measure the
1,000-item criterion first; a later index proposal needs its own schema note.

### Invariants

- A new/legacy photo has all three review fields null: its derived status is Unreviewed.
- A Reviewed photo has a nonblank comment of 1-500 code points, a trusted nonblank account
  identifier and a UTC review timestamp. All three are set in one database statement.
- A partially populated triple is invalid. No API creates it; application reads/writes
  must report the integrity problem rather than label it Unreviewed or overwrite it.
- Optional tags are null when blank after Unicode-aware trimming. Learner IDs allow up
  to 64 code points; unit codes up to 32. Internal whitespace/punctuation is not rejected.
  The application and Oracle columns must support these limits without truncation.
- No learner names or name lookup fields are added. Free text cannot semantically
  distinguish a name from an ID: UI guidance and staff review enforce that content policy;
  no automatic redaction/detection is claimed.

## State and Lifecycle

| Current state | Operation | Result |
|---------------|-----------|--------|
| New upload | Save valid file and optional tags | New UUID; Unreviewed; no inherited review |
| Existing unreviewed | Valid admin review | Reviewed; triple written atomically |
| Reviewed | Repeat/concurrent review | Conflict; first completed review is unchanged |
| Any existing state | Successful existing delete | Photo row and its embedded review attributes are gone |
| Any existing state | Failed delete | Transaction rolls back; surviving photo and review unchanged |
| Deleted/missing | Review | Not found; no insert/recreation |
| Any existing item | Upload same filename/content | Separate new item; Unreviewed; old row unchanged until deletion |

There is no in-place replacement or independent review retention. Backup retention is
an operational recovery concern, not a second application review-history feature.

## Write and Query Design

Use a bound-parameter native update via `PhotoRepository` in an explicit service
transaction:

```sql
UPDATE PHOTOS
SET REVIEW_COMMENT = :comment,
    REVIEWED_BY = :reviewer,
    REVIEWED_AT = :reviewedAt
WHERE ID = :id
  AND REVIEW_COMMENT IS NULL
  AND REVIEWED_BY IS NULL
  AND REVIEWED_AT IS NULL
```

Return the affected-row count; flush before and clear after the update. Never return
success until the transactional service proxy commits. Zero rows requires a fresh check
for missing/already-reviewed/invalid partial state, not an unconditional second update.
The ordinary entity update path excludes the review columns, preventing stale entity
saves from undoing a review. All new uploads initialise review fields null.

Filter with a parameterised equality expression such as
`UPPER(UNIT_CODE) = UPPER(:unitCode)`, preserving `ORDER BY UPLOADED_AT DESC`.
Do not use `LIKE`: `%` and `_` are literal characters. Exercise mixed-case Unicode with
the actual Oracle collation; normalisation is not locale-dependent substring matching.
For blank input use the existing unfiltered query.

Append the five mapped columns to every Photo-returning native projection in
`PhotoRepository`: `findAllOrderByUploadedAtDesc`, `findPhotosUploadedBefore`,
`findPhotosUploadedAfter`, `findPhotosByUploadMonth`, `findPhotosWithPagination`.
Do not alter `findPhotosWithStatistics`'s `Object[]` contract.

## Forward Migration Note

### Prerequisites and preservation

1. Record the deployed artifact/configuration and actual Oracle version, database
   character set and schema. The README describes Oracle XE, while the current Compose
   file uses Oracle Free; rehearse against the version actually being deployed.
2. Stop writes for the deployment window and take an access-controlled, recoverable
   database backup including BLOBs. Verify the restore procedure on an isolated copy.
   Record photo count, existing IDs and representative BLOB hashes and timestamps.
   Never perform the rehearsal on a shared/live schema.
3. Before any new artifact starts, ensure **both runtime properties files** use
   `spring.jpa.hibernate.ddl-auto=update`, and enable
   `spring.jpa.properties.hibernate.hbm2ddl.halt_on_error=true`.
   The P01 foundation supplies these defaults; older artifacts may not.
   Set `SPRING_JPA_HIBERNATE_DDL_AUTO=update` explicitly for the deployment to override
   stale settings; inspect profile/command-line overrides for `create`/`create-drop`.
   Do not change the isolated H2 test profile's `create-drop`.
4. Build/run the new artifact only after those safeguards are present. No Flyway,
   Liquibase, manual forward DDL or new service is required. Start one application
   instance first; do not run simultaneous schema-updating instances.

### JPA-managed expansion and verification

5. On the isolated copy, let Hibernate add the five nullable columns above. Review DDL
   and stop on any error or unexpected drop/alter of existing columns. Oracle DDL may
   commit independently: Hibernate startup failure does not guarantee schema rollback.
6. Confirm generated VARCHAR2 semantics can hold the stated **character** limits
   (64/32/500/255, not a byte-only limit that rejects legitimate multilingual input).
   Inspect `USER_TAB_COLUMNS` including `CHAR_USED`, `CHAR_LENGTH` and `DATA_LENGTH`.
   Rehearse boundary Unicode/supplementary-character inserts. Adjust the JPA Oracle
   mapping before release if necessary; do not silently lower product limits.
7. Verify old photo count, IDs, BLOB hashes, original metadata and ordering are unchanged;
   all five new values on legacy rows are null. No reviewer identity/time is invented.
8. Test new tagged upload, case-insensitive exact filtering, first review, duplicate
   conflict, delete including review, and all old URLs. Restart with `update` and confirm
   persistence. Recheck old `uploadedAt` values and previous/next navigation.
9. Repeat the rehearsed expansion on the target during the write pause, verify again,
   then resume traffic. Record the artifact, settings, DDL outcome and checks in the PR
   and deployment record without copying sensitive metadata into logs.

If only some columns were added, keep traffic stopped. Inspect the actual schema; after
the mapping problem is fixed, rehearse idempotent restart with `update` on another copy.
Never use `create` as a repair step or report a failed startup as a completed migration.

## Rollback Note

### Preferred application rollback: preserve the expanded schema

1. Pause writes, stop the new application and record any post-deployment data to preserve.
   Take a fresh controlled backup before recovery. Do not start the old artifact yet.
2. **Before starting the old artifact, set**
   `SPRING_JPA_HIBERNATE_DDL_AUTO=none`. An artifact predating P01 bundles `create` in
   its default and Docker profiles; an unguarded rollback would destroy retained evidence.
3. Restore the previous application artifact only, retaining the five nullable columns.
   Its old mappings ignore them; untagged old-code inserts leave them null. Existing
   photo IDs/BLOBs and already saved evidence metadata remain in the database, but the
   old application cannot display or manage the new metadata.
4. Run legacy upload/gallery/detail/delete checks. A row deleted by the old application
   also loses its new columns by definition. Document that review/tag functions are
   unavailable until the feature artifact is redeployed. Do not promise new-metadata
   preservation across deletions performed during rollback.
5. On redeployment use the corrected feature artifact with `update`, rehearse again,
   and check retained review triples. Do not reset valid completed reviews.

### Optional destructive schema contraction

Only if reverting the schema itself is explicitly approved: stop all writers, verify a
restorable backup, record that dropping the five new columns permanently discards
learner/unit tags, review comments, reviewer identities and times, and remove only those
five columns using a database-administrator-reviewed Oracle script. Never drop PHOTOS,
the BLOB column or the existing index. Old code remains configured with `none`.

JPA `update` does **not** reliably drop unmapped columns: rolling back entity code is not
a schema-contraction script. No contraction SQL is executed by this planning task.
A full backup restore is the recovery route if expansion damaged existing data; assess
loss of writes since the restore point before approving that action.

## Evidence Still Required

Oracle expansion/restart/rollback rehearsals, actual generated column semantics, native
query hydration, timestamp round trips and parallel review/delete behaviour remain
unexecuted against Oracle. P01's isolated H2 tests exercise the five current entity
projections, original bytes/metadata and legacy-column inserts. They and this runbook
are not evidence that the Oracle checks or deferred full-feature behavior passed.
