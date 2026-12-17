package com.photoalbum;

import com.photoalbum.model.Photo;
import com.photoalbum.model.UploadResult;
import com.photoalbum.repository.PhotoRepository;
import com.photoalbum.service.PhotoService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:photoalbum-lifecycle;MODE=Oracle;DB_CLOSE_ON_EXIT=FALSE")
@ActiveProfiles("test")
class PhotoReviewConcurrencyTests {

    private static final LocalDateTime REVIEW_TIME = LocalDateTime.of(2026, 12, 17, 12, 0);

    @Autowired
    private PhotoRepository repository;

    @Autowired
    private PhotoService service;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private final List<String> fixtureIds = new ArrayList<>();

    @AfterEach
    void removeOnlyOwnedFixtures() {
        for (String id : fixtureIds) {
            repository.findById(id).ifPresent(repository::delete);
        }
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void committedDeletionRemovesTheWholePhotoIncludingAnyReview(boolean reviewed) throws Exception {
        Photo original = fixture(reviewed);

        assertTrue(service.deletePhoto(original.getId()));

        assertFalse(repository.existsById(original.getId()));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM PHOTOS WHERE ID = ?",
                Integer.class, original.getId()));
        assertFalse(service.deletePhoto(original.getId()));
    }

    @Test
    void failureAfterFlushedDeletionRollsBackPhotoBytesAndReview() throws Exception {
        Photo original = fixture(true);
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        IllegalStateException error = assertThrows(IllegalStateException.class, () ->
                transaction.execute(status -> {
                    assertTrue(service.deletePhoto(original.getId()));
                    repository.flush();
                    assertFalse(repository.existsById(original.getId()));
                    throw new IllegalStateException("Synthetic failure after delete");
                }));

        assertEquals("Synthetic failure after delete", error.getMessage());
        Photo surviving = repository.findById(original.getId()).orElseThrow(AssertionError::new);
        assertArrayEquals(original.getPhotoData(), surviving.getPhotoData());
        assertEquals(original.getUploadedAt(), surviving.getUploadedAt());
        assertTrue(surviving.isReviewed());
        assertEquals("Synthetic review", surviving.getReviewComment());
        assertEquals("test-admin", surviving.getReviewedBy());
        assertEquals(REVIEW_TIME, surviving.getReviewedAt());
    }

    @Test
    void sameFileUploadedAfterReviewedDeletionGetsFreshIdentityAndNoInheritedMetadata() throws Exception {
        Photo original = fixture(true);
        assertTrue(service.deletePhoto(original.getId()));

        UploadResult result = service.uploadPhoto(new MockMultipartFile(
                "files", original.getOriginalFileName(), original.getMimeType(), original.getPhotoData()));
        if (result.getPhotoId() != null) {
            fixtureIds.add(result.getPhotoId());
        }
        assertTrue(result.isSuccess());
        Photo replacement = repository.findById(result.getPhotoId()).orElseThrow(AssertionError::new);
        assertNotEquals(original.getId(), replacement.getId());
        assertNotEquals(original.getStoredFileName(), replacement.getStoredFileName());
        assertArrayEquals(original.getPhotoData(), replacement.getPhotoData());
        assertEquals(original.getOriginalFileName(), replacement.getOriginalFileName());
        assertNull(replacement.getLearnerId());
        assertNull(replacement.getUnitCode());
        assertNull(replacement.getReviewComment());
        assertNull(replacement.getReviewedBy());
        assertNull(replacement.getReviewedAt());
        assertFalse(replacement.isReviewed());
        assertFalse(repository.existsById(original.getId()));
    }

    private Photo fixture(boolean reviewed) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", bytes);
        Photo photo = new Photo("lifecycle.png", bytes.toByteArray(), "stored-lifecycle.png",
                "/uploads/stored-lifecycle.png", (long) bytes.size(), "image/png");
        photo.setUploadedAt(LocalDateTime.of(2026, 12, 16, 12, 0));
        photo.setWidth(1);
        photo.setHeight(1);
        photo.setUnitCode("UNIT-03");
        photo.setLearnerId("L-1042");
        fixtureIds.add(photo.getId());
        repository.saveAndFlush(photo);
        if (reviewed) {
            jdbc.update("UPDATE PHOTOS SET REVIEW_COMMENT = ?, REVIEWED_BY = ?, REVIEWED_AT = ? WHERE ID = ?",
                    "Synthetic review", "test-admin", Timestamp.valueOf(REVIEW_TIME), photo.getId());
        }
        return photo;
    }
}
