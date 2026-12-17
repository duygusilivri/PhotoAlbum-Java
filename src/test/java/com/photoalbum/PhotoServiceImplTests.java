package com.photoalbum;

import com.photoalbum.model.Photo;
import com.photoalbum.model.UploadResult;
import com.photoalbum.repository.PhotoRepository;
import com.photoalbum.service.impl.PhotoServiceImpl;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;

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
    }
}
