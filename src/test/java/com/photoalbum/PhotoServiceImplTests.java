package com.photoalbum;

import com.photoalbum.model.Photo;
import com.photoalbum.model.UploadResult;
import com.photoalbum.repository.PhotoRepository;
import com.photoalbum.service.impl.PhotoServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class PhotoServiceImplTests {

    @Test
    void originalUploadStillSavesPhotoBytesAndMetadataWithoutAUnit() throws Exception {
        PhotoRepository repository = mock(PhotoRepository.class);
        when(repository.save(any(Photo.class))).thenAnswer(call -> call.getArgument(0));
        PhotoServiceImpl service = new PhotoServiceImpl(
                repository, 10485760, new String[]{"image/png"});
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", bytes);
        MockMultipartFile file = new MockMultipartFile(
                "files", "legacy.png", "image/png", bytes.toByteArray());

        UploadResult result = service.uploadPhoto(file);

        assertTrue(result.isSuccess());
        ArgumentCaptor<Photo> saved = ArgumentCaptor.forClass(Photo.class);
        verify(repository).save(saved.capture());
        Photo photo = saved.getValue();
        assertEquals(photo.getId(), result.getPhotoId());
        assertArrayEquals(file.getBytes(), photo.getPhotoData());
        assertEquals("legacy.png", photo.getOriginalFileName());
        assertEquals("image/png", photo.getMimeType());
        assertEquals(file.getSize(), photo.getFileSize().longValue());
        assertEquals(1, photo.getWidth().intValue());
        assertEquals(1, photo.getHeight().intValue());
        assertNull(photo.getUnitCode());
        assertNull(photo.getLearnerId());
        assertFalse(photo.isReviewed());
        assertEquals(photo.getId(), UUID.fromString(photo.getId()).toString());
        assertTrue(photo.getStoredFileName().endsWith(".png"));
        assertEquals("/uploads/" + photo.getStoredFileName(), photo.getFilePath());
        assertNotNull(photo.getUploadedAt());
    }

    @ParameterizedTest
    @ValueSource(strings = {"unsupported", "oversized", "empty"})
    void originalFileValidationReturnsPerFileFailureWithoutSaving(String scenario) {
        PhotoRepository repository = mock(PhotoRepository.class);
        PhotoServiceImpl service = new PhotoServiceImpl(repository, 10, new String[]{"image/png"});
        MockMultipartFile file;
        String message;
        switch (scenario) {
            case "unsupported":
                file = new MockMultipartFile("files", "invalid.txt", "text/plain", new byte[]{1});
                message = "File type not supported";
                break;
            case "oversized":
                file = new MockMultipartFile("files", "large.png", "image/png", new byte[11]);
                message = "File size exceeds";
                break;
            default:
                file = new MockMultipartFile("files", "empty.png", "image/png", new byte[0]);
                message = "File is empty";
        }

        UploadResult result = service.uploadPhoto(file);

        assertFalse(result.isSuccess());
        assertEquals(file.getOriginalFilename(), result.getFileName());
        assertTrue(result.getErrorMessage().contains(message));
        verifyNoInteractions(repository);
    }

    @Test
    void unreadableFileReturnsFailureWithoutSaving() throws Exception {
        PhotoRepository repository = mock(PhotoRepository.class);
        PhotoServiceImpl service = new PhotoServiceImpl(repository, 10, new String[]{"image/png"});
        MultipartFile file = mock(MultipartFile.class);
        when(file.getOriginalFilename()).thenReturn("unreadable.png");
        when(file.getContentType()).thenReturn("image/png");
        when(file.getSize()).thenReturn(3L);
        when(file.getBytes()).thenThrow(new IOException("Synthetic read failure"));

        UploadResult result = service.uploadPhoto(file);

        assertFalse(result.isSuccess());
        assertEquals("Error reading file data. Please try again.", result.getErrorMessage());
        verifyNoInteractions(repository);
    }

    @Test
    void storageFailureKeepsTheOriginalPerFileErrorOutcome() {
        PhotoRepository repository = mock(PhotoRepository.class);
        when(repository.save(any(Photo.class)))
                .thenThrow(new DataAccessResourceFailureException("Synthetic storage failure"));
        PhotoServiceImpl service = new PhotoServiceImpl(repository, 10, new String[]{"image/png"});

        UploadResult result = service.uploadPhoto(
                new MockMultipartFile("files", "failed.png", "image/png", new byte[]{1, 2, 3}));

        assertFalse(result.isSuccess());
        assertNull(result.getPhotoId());
        assertEquals("Error saving photo to database. Please try again.", result.getErrorMessage());
    }

    @Test
    void missingDeleteReturnsFalseAndStorageFailurePropagates() {
        PhotoRepository repository = mock(PhotoRepository.class);
        PhotoServiceImpl service = new PhotoServiceImpl(repository, 10, new String[]{"image/png"});
        when(repository.findById("missing")).thenReturn(Optional.empty());
        assertFalse(service.deletePhoto("missing"));
        verify(repository, never()).delete(any(Photo.class));

        Photo photo = new Photo("retained.png", new byte[]{1}, "stored.png", "/uploads/stored.png",
                1L, "image/png");
        when(repository.findById(photo.getId())).thenReturn(Optional.of(photo));
        DataAccessResourceFailureException failure =
                new DataAccessResourceFailureException("Synthetic delete failure");
        doThrow(failure).when(repository).delete(photo);

        RuntimeException error = assertThrows(RuntimeException.class, () -> service.deletePhoto(photo.getId()));
        assertSame(failure, error.getCause());
    }
}
