package com.photoalbum;

import com.photoalbum.model.Photo;
import com.photoalbum.repository.PhotoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.boot.test.autoconfigure.orm.jpa.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest(showSql = false, properties =
        "spring.datasource.url=jdbc:h2:mem:photoalbum-repository;MODE=Oracle")
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class PhotoRepositoryTests {

    @Autowired
    private PhotoRepository repository;

    @Autowired
    private TestEntityManager entityManager;

    @ParameterizedTest
    @ValueSource(strings = {"all", "before", "after", "month", "page"})
    void everyNativeEntityProjectionHydratesTaggedAndUntaggedOriginalData(String query) {
        Photo older = photo("older.png", 1, new byte[]{1, 2, 3});
        Photo newer = photo("newer.png", 3, new byte[]{4, 5, 6, 7});
        newer.setUnitCode("\u00a0Unit 03/%_ ");
        newer.setLearnerId("L-1042");
        entityManager.persist(older);
        entityManager.persist(newer);
        entityManager.flush();
        entityManager.getEntityManager().createNativeQuery(
                "UPDATE PHOTOS SET REVIEW_COMMENT = 'Synthetic review', REVIEWED_BY = 'test-admin', " +
                "REVIEWED_AT = :time WHERE ID = :id")
                .setParameter("time", Timestamp.valueOf(LocalDateTime.of(2026, 12, 4, 12, 0)))
                .setParameter("id", newer.getId()).executeUpdate();
        entityManager.clear();

        List<Photo> result;
        switch (query) {
            case "before":
                result = repository.findPhotosUploadedBefore(LocalDateTime.of(2026, 12, 4, 0, 0));
                break;
            case "after":
                result = repository.findPhotosUploadedAfter(LocalDateTime.of(2026, 12, 1, 0, 0));
                break;
            case "month":
                result = repository.findPhotosByUploadMonth("2026", "12");
                break;
            case "page":
                result = repository.findPhotosWithPagination(1, 2);
                break;
            default:
                result = repository.findAllOrderByUploadedAtDesc();
        }

        List<String> expectedOrder = "after".equals(query)
                ? Arrays.asList(older.getId(), newer.getId())
                : Arrays.asList(newer.getId(), older.getId());
        assertEquals(expectedOrder, result.stream().map(Photo::getId).collect(Collectors.toList()));
        for (Photo loaded : result) {
            Photo original = loaded.getId().equals(newer.getId()) ? newer : older;
            assertEquals(original.getOriginalFileName(), loaded.getOriginalFileName());
            assertEquals(original.getStoredFileName(), loaded.getStoredFileName());
            assertEquals(original.getFilePath(), loaded.getFilePath());
            assertEquals(original.getFileSize(), loaded.getFileSize());
            assertEquals(original.getMimeType(), loaded.getMimeType());
            assertEquals(original.getUploadedAt(), loaded.getUploadedAt());
            assertEquals(original.getWidth(), loaded.getWidth());
            assertEquals(original.getHeight(), loaded.getHeight());
            assertArrayEquals(original.getPhotoData(), loaded.getPhotoData());
            assertEquals(original == newer ? "Unit 03/%_" : null, loaded.getUnitCode());
            assertEquals(original == newer ? "L-1042" : null, loaded.getLearnerId());
            assertEquals(original == newer, loaded.isReviewed());
            assertEquals(original == newer ? "Synthetic review" : null, loaded.getReviewComment());
            assertEquals(original == newer ? "test-admin" : null, loaded.getReviewedBy());
            assertEquals(original == newer ? LocalDateTime.of(2026, 12, 4, 12, 0) : null,
                    loaded.getReviewedAt());
        }
    }

    @Test
    void anInsertUsingOnlyLegacyColumnsHydratesWithAnAbsentUnit() {
        LocalDateTime uploadedAt = LocalDateTime.of(2026, 12, 1, 12, 0);
        entityManager.getEntityManager().createNativeQuery(
                "INSERT INTO PHOTOS (ID, ORIGINAL_FILE_NAME, PHOTO_DATA, STORED_FILE_NAME, " +
                "FILE_PATH, FILE_SIZE, MIME_TYPE, UPLOADED_AT, WIDTH, HEIGHT) " +
                "VALUES (:id, :original, :bytes, :stored, :path, :size, :mime, :time, 1, 1)")
                .setParameter("id", "legacy-photo")
                .setParameter("original", "legacy.png")
                .setParameter("bytes", new byte[]{1, 2, 3})
                .setParameter("stored", "stored-legacy.png")
                .setParameter("path", "/uploads/stored-legacy.png")
                .setParameter("size", 3L)
                .setParameter("mime", "image/png")
                .setParameter("time", Timestamp.valueOf(uploadedAt))
                .executeUpdate();
        entityManager.clear();

        Photo loaded = repository.findAllOrderByUploadedAtDesc().get(0);

        assertEquals("legacy-photo", loaded.getId());
        assertEquals(uploadedAt, loaded.getUploadedAt());
        assertArrayEquals(new byte[]{1, 2, 3}, loaded.getPhotoData());
        assertNull(loaded.getUnitCode());
        assertNull(loaded.getLearnerId());
        assertNull(loaded.getReviewComment());
        assertNull(loaded.getReviewedBy());
        assertNull(loaded.getReviewedAt());
        assertFalse(loaded.isReviewed());
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "REVIEW_COMMENT = 'Synthetic review'",
            "REVIEWED_BY = 'test-admin'",
            "REVIEWED_AT = CURRENT_TIMESTAMP",
            "REVIEW_COMMENT = 'Synthetic review', REVIEWED_BY = 'test-admin'",
            "REVIEW_COMMENT = 'Synthetic review', REVIEWED_AT = CURRENT_TIMESTAMP",
            "REVIEWED_BY = 'test-admin', REVIEWED_AT = CURRENT_TIMESTAMP",
            "REVIEW_COMMENT = ' ', REVIEWED_BY = 'test-admin', REVIEWED_AT = CURRENT_TIMESTAMP",
            "REVIEW_COMMENT = 'Synthetic review', REVIEWED_BY = ' ', REVIEWED_AT = CURRENT_TIMESTAMP"
    })
    void incompleteOrBlankReviewTriplesAreIntegrityErrors(String assignments) {
        Photo photo = photo("integrity.png", 1, new byte[]{1, 2, 3});
        entityManager.persistAndFlush(photo);
        entityManager.getEntityManager().createNativeQuery("UPDATE PHOTOS SET " + assignments + " WHERE ID = :id")
                .setParameter("id", photo.getId()).executeUpdate();
        entityManager.clear();

        Photo loaded = repository.findById(photo.getId()).orElseThrow(AssertionError::new);
        IllegalStateException error = assertThrows(IllegalStateException.class, loaded::isReviewed);
        assertEquals("Photo has invalid review data.", error.getMessage());
    }

    @Test
    void ordinaryEntityUpdateCannotOverwriteAReviewSavedAfterLoading() {
        Photo photo = photo("stale.png", 1, new byte[]{1, 2, 3});
        entityManager.persistAndFlush(photo);
        entityManager.getEntityManager().createNativeQuery(
                "UPDATE PHOTOS SET REVIEW_COMMENT = 'Synthetic review', REVIEWED_BY = 'test-admin', " +
                "REVIEWED_AT = CURRENT_TIMESTAMP WHERE ID = :id")
                .setParameter("id", photo.getId()).executeUpdate();
        photo.setUnitCode("UNIT-03");
        entityManager.flush();
        entityManager.clear();

        Photo loaded = repository.findById(photo.getId()).orElseThrow(AssertionError::new);
        assertTrue(loaded.isReviewed());
        assertEquals("Synthetic review", loaded.getReviewComment());
        assertEquals("UNIT-03", loaded.getUnitCode());
        assertArrayEquals(new byte[]{1, 2, 3}, loaded.getPhotoData());
    }

    @Test
    void persistsThirtyTwoMultibyteCharactersWithoutTruncation() {
        StringBuilder unit = new StringBuilder();
        for (int i = 0; i < 32; i++) {
            unit.append('\u754c');
        }
        Photo photo = photo("multilingual.png", 1, new byte[]{1, 2, 3});
        photo.setUnitCode(unit.toString());
        entityManager.persistAndFlush(photo);
        entityManager.clear();

        assertEquals(unit.toString(), repository.findById(photo.getId())
                .orElseThrow(AssertionError::new).getUnitCode());
    }

    @Test
    void mappedUnitsDoNotEnterTheExistingPhotoLogRepresentation() {
        Photo photo = photo("private.png", 1, new byte[]{1, 2, 3});
        photo.setUnitCode("PRIVATE-UNIT");
        entityManager.persistAndFlush(photo);
        entityManager.clear();

        Photo loaded = repository.findById(photo.getId()).orElseThrow(AssertionError::new);

        assertFalse(loaded.toString().contains("PRIVATE-UNIT"));
    }

    @Test
    void nativeStatisticsKeepTheirOriginalTwelveColumnArrayContract() {
        Photo older = photo("older.png", 1, new byte[]{1, 2, 3});
        Photo newer = photo("newer.png", 3, new byte[]{4, 5, 6, 7});
        newer.setUnitCode("UNIT-03");
        entityManager.persist(older);
        entityManager.persist(newer);
        entityManager.flush();
        entityManager.clear();

        List<Object[]> rows = repository.findPhotosWithStatistics();

        assertEquals(2, rows.size());
        assertEquals(12, rows.get(0).length);
        assertEquals(12, rows.get(1).length);
        assertEquals(newer.getId(), rows.get(0)[0]);
        assertEquals("newer.png", rows.get(0)[1]);
        assertEquals(1, ((Number) rows.get(0)[10]).intValue());
        assertEquals(7, ((Number) rows.get(0)[11]).intValue());
        assertEquals(older.getId(), rows.get(1)[0]);
        assertEquals(2, ((Number) rows.get(1)[10]).intValue());
        assertEquals(3, ((Number) rows.get(1)[11]).intValue());
    }

    private Photo photo(String filename, int day, byte[] bytes) {
        Photo photo = new Photo(filename, bytes, "stored-" + filename,
                "/uploads/stored-" + filename, (long) bytes.length, "image/png");
        photo.setUploadedAt(LocalDateTime.of(2026, 12, day, 12, 0));
        photo.setWidth(1);
        photo.setHeight(1);
        return photo;
    }
}
