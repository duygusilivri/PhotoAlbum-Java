package com.photoalbum;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.photoalbum.model.Photo;
import com.photoalbum.repository.PhotoRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Base64;

import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:photoalbum-web;MODE=Oracle")
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PhotoWebTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private PhotoRepository repository;

    @Autowired
    private ObjectMapper objectMapper;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Test
    void publicGalleryKeepsNewestFirstOrderAndOriginalLinks() throws Exception {
        Photo older = savePhoto("older.png", 1);
        Photo newer = savePhoto("newer.png", 3);

        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(view().name("index"))
                .andExpect(model().attribute("photos", contains(
                        hasProperty("id", is(newer.getId())),
                        hasProperty("id", is(older.getId())))))
                .andExpect(content().string(containsString("href=\"/detail/" + newer.getId() + "\"")))
                .andExpect(content().string(containsString("src=\"/photo/" + older.getId() + "\"")));
    }

    @Test
    void publicDetailKeepsOriginalMetadataAndGlobalPreviousNextLinks() throws Exception {
        Photo older = savePhoto("older.png", 1);
        Photo current = savePhoto("current.png", 2);
        Photo newer = savePhoto("newer.png", 3);

        mvc.perform(get("/detail/{id}", current.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("detail"))
                .andExpect(model().attribute("previousPhotoId", older.getId()))
                .andExpect(model().attribute("nextPhotoId", newer.getId()))
                .andExpect(content().string(containsString("current.png")))
                .andExpect(content().string(containsString("image/png")))
                .andExpect(content().string(containsString("href=\"/detail/" + older.getId() + "\"")))
                .andExpect(content().string(containsString("href=\"/detail/" + newer.getId() + "\"")))
                .andExpect(content().string(containsString("src=\"/photo/" + current.getId() + "\"")));
    }

    @Test
    void publicImageReturnsOriginalBytesTypeAndCompatibilityHeaders() throws Exception {
        Photo photo = savePhoto("evidence.png", 1);

        mvc.perform(get("/photo/{id}", photo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("image/png"))
                .andExpect(content().bytes(photo.getPhotoData()))
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(header().string("X-Photo-ID", photo.getId()))
                .andExpect(header().string("X-Photo-Name", "evidence.png"))
                .andExpect(header().string("X-Photo-Size", photo.getFileSize().toString()));
    }

    @Test
    void missingDetailRedirectsButMissingImageRemainsNotFound() throws Exception {
        mvc.perform(get("/detail/missing"))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"));
        mvc.perform(get("/photo/missing"))
                .andExpect(status().isNotFound());
    }

    @Test
    void anonymousUploadAndDeleteAreChallengedWithoutChangingPhotos() throws Exception {
        Photo photo = savePhoto("retained.png", 1);

        mvc.perform(multipart("/upload").file(pngFile("new.png")))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Basic")));
        mvc.perform(post("/detail/{id}/delete", photo.getId()))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, startsWith("Basic")));

        assertEquals(1, repository.count());
        assertTrue(repository.existsById(photo.getId()));
    }

    @Test
    void invalidCredentialsCannotDeleteAPhoto() throws Exception {
        Photo photo = savePhoto("retained.png", 1);

        mvc.perform(post("/detail/{id}/delete", photo.getId())
                        .header(HttpHeaders.AUTHORIZATION, basic(adminUsername, "wrong-test-password")))
                .andExpect(status().isUnauthorized());

        assertTrue(repository.existsById(photo.getId()));
    }

    @Test
    void authenticatedFileOnlyUploadKeepsMixedResultsAndOriginalJsonShape() throws Exception {
        MockMultipartFile valid = pngFile("coursework.png");
        MockMultipartFile invalid = new MockMultipartFile(
                "files", "invalid.txt", "text/plain", new byte[]{1, 2, 3});

        MvcResult result = mvc.perform(multipart("/upload").file(valid).file(invalid)
                        .header(HttpHeaders.AUTHORIZATION, basic(adminUsername, adminPassword)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", aMapWithSize(3)))
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.uploadedPhotos", hasSize(1)))
                .andExpect(jsonPath("$.uploadedPhotos[0]", aMapWithSize(7)))
                .andExpect(jsonPath("$.uploadedPhotos[0].originalFileName").value("coursework.png"))
                .andExpect(jsonPath("$.uploadedPhotos[0].filePath", startsWith("/uploads/")))
                .andExpect(jsonPath("$.uploadedPhotos[0].uploadedAt").exists())
                .andExpect(jsonPath("$.uploadedPhotos[0].fileSize").value(valid.getSize()))
                .andExpect(jsonPath("$.uploadedPhotos[0].width").value(1))
                .andExpect(jsonPath("$.uploadedPhotos[0].height").value(1))
                .andExpect(jsonPath("$.failedUploads", hasSize(1)))
                .andExpect(jsonPath("$.failedUploads[0]", aMapWithSize(2)))
                .andExpect(jsonPath("$.failedUploads[0].fileName").value("invalid.txt"))
                .andExpect(jsonPath("$.failedUploads[0].error", containsString("File type not supported")))
                .andReturn();

        JsonNode response = objectMapper.readTree(result.getResponse().getContentAsByteArray());
        String id = response.path("uploadedPhotos").get(0).path("id").asText();
        Photo saved = repository.findById(id).orElseThrow(AssertionError::new);
        assertArrayEquals(valid.getBytes(), saved.getPhotoData());
        assertEquals("coursework.png", saved.getOriginalFileName());
        assertEquals(1, repository.count());
    }

    @Test
    void authenticatedDeleteKeepsRedirectFeedbackAndRemovesThePhoto() throws Exception {
        Photo photo = savePhoto("delete.png", 1);

        mvc.perform(post("/detail/{id}/delete", photo.getId())
                        .header(HttpHeaders.AUTHORIZATION, basic(adminUsername, adminPassword)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("successMessage", "Photo deleted successfully"));

        assertFalse(repository.existsById(photo.getId()));
    }

    @Test
    void deletingAMissingPhotoKeepsTheOriginalFailureFeedback() throws Exception {
        mvc.perform(post("/detail/missing/delete")
                        .header(HttpHeaders.AUTHORIZATION, basic(adminUsername, adminPassword)))
                .andExpect(status().isFound())
                .andExpect(redirectedUrl("/"))
                .andExpect(flash().attribute("errorMessage", "Photo not found"));
    }

    private Photo savePhoto(String filename, int day) throws Exception {
        byte[] bytes = pngFile(filename).getBytes();
        Photo photo = new Photo(filename, bytes, "stored-" + filename,
                "/uploads/stored-" + filename, (long) bytes.length, "image/png");
        photo.setUploadedAt(LocalDateTime.of(2026, 12, day, 12, 0));
        photo.setWidth(1);
        photo.setHeight(1);
        return repository.saveAndFlush(photo);
    }

    private MockMultipartFile pngFile(String filename) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB), "png", bytes);
        return new MockMultipartFile("files", filename, "image/png", bytes.toByteArray());
    }

    private String basic(String username, String password) {
        byte[] credentials = (username + ":" + password).getBytes(StandardCharsets.UTF_8);
        return "Basic " + Base64.getEncoder().encodeToString(credentials);
    }
}
