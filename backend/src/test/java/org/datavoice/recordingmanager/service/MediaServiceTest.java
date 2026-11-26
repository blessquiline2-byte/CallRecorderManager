package org.datavoice.recordingmanager.service;

import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.domain.RecordingStatus;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.exception.AccessDeniedException;
import org.datavoice.recordingmanager.exception.MediaUploadException;
import org.datavoice.recordingmanager.exception.ResourceNotFoundException;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.datavoice.recordingmanager.security.JwtTokenProvider;
import org.datavoice.recordingmanager.security.SecurityContextHelper;
import org.datavoice.recordingmanager.security.WebSecurityDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies media upload, retrieval, and recording ownership behavior.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class MediaServiceTest {

    @Mock
    private RecordingRepository recordingRepository;

    private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(
            "test-secret-key-for-jwt-signing-123456", 3_600_000);
    private final SecurityContextHelper securityContextHelper = new SecurityContextHelper(jwtTokenProvider);
    private MediaService mediaService;

    @TempDir
    private Path storageDirectory;

    /**
     * Configures temporary media storage and authenticates an administrator for each test.
     */
    @BeforeEach
    void configureMediaStorage() {
        mediaService = new MediaService(recordingRepository, securityContextHelper);
        ReflectionTestUtils.setField(mediaService, "storagePath", storageDirectory.toString());
        ReflectionTestUtils.setField(mediaService, "maxFileSize", 1024L);
        ReflectionTestUtils.setField(mediaService, "allowedFormats", "mp3,wav,m4a,ogg");
        authenticate(UserRole.ADMIN, null);
    }

    /**
     * Clears the thread-local authentication after each test.
     */
    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    /**
     * Verifies that an upload stores the file under a generated name and persists its reference.
     *
     * @throws IOException if the test cannot read the stored media
     */
    @Test
    void adminUploadStoresFileOnDiskAndPersistsOnlyGeneratedReference() throws IOException {
        Recording recording = recording("agent-42");
        recording.setStatus(RecordingStatus.COMPLETED);
        byte[] audio = new byte[]{1, 2, 3, 4};
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));

        mediaService.uploadMedia(1L, new MockMultipartFile("file", "call.wav", "audio/wav", audio));

        assertNotEquals("call.wav", recording.getMediaPath());
        assertFalse(recording.getMediaPath().contains(storageDirectory.toString()));
        assertArrayEquals(audio, Files.readAllBytes(storageDirectory.resolve(recording.getMediaPath())));
        verify(recordingRepository).save(recording);
    }

    /**
     * Verifies that an agent cannot upload or retrieve another agent's recording media.
     *
     * @throws IOException if a media operation encounters an I/O failure
     */
    @Test
    void agentCannotUploadOrPlayAnotherAgentsRecording() throws IOException {
        Recording recording = recording("agent-other");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));
        authenticate(UserRole.AGENT, "agent-own");

        assertThrows(AccessDeniedException.class,
                () -> mediaService.uploadMedia(1L, new MockMultipartFile("file", "call.wav", "audio/wav", new byte[]{1})));
        assertThrows(AccessDeniedException.class, () -> mediaService.getMedia(1L));

        verify(recordingRepository, never()).save(any(Recording.class));
    }

    /**
     * Verifies that an agent can retrieve media for the agent's own recording.
     *
     * @throws IOException if the media stream cannot be read
     */
    @Test
    void agentCanPlayOwnRecordingBySimpleResourceGet() throws IOException {
        byte[] audio = new byte[]{8, 7, 6};
        Files.write(storageDirectory.resolve("recording.wav"), audio);
        Recording recording = recording("agent-own");
        recording.setMediaPath("recording.wav");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));
        authenticate(UserRole.AGENT, "agent-own");

        try (var inputStream = mediaService.getMedia(1L).getInputStream()) {
            assertArrayEquals(audio, inputStream.readAllBytes());
        }
    }

    /**
     * Verifies that unsupported formats and files exceeding the configured size are rejected.
     */
    @Test
    void uploadRejectsUnsupportedAndOversizedFiles() {
        Recording recording = recording("agent-42");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));

        assertThrows(MediaUploadException.class,
                () -> mediaService.uploadMedia(1L, new MockMultipartFile("file", "call.exe", "audio/wav", new byte[]{1})));
        assertThrows(MediaUploadException.class,
                () -> mediaService.uploadMedia(1L, new MockMultipartFile("file", "call.wav", "audio/wav", new byte[1025])));

        verify(recordingRepository, never()).save(any(Recording.class));
    }

    /**
     * Verifies that missing recordings and unavailable media files report not-found failures.
     *
     * @throws IOException if checking the temporary storage fails
     */
    @Test
    void missingRecordingMediaOrStoredFileIsReportedAsNotFound() throws IOException {
        Recording recording = recording("agent-42");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));

        assertThrows(ResourceNotFoundException.class, () -> mediaService.getMedia(1L));

        recording.setMediaPath("missing.wav");
        assertThrows(ResourceNotFoundException.class, () -> mediaService.getMedia(1L));
        when(recordingRepository.findById(2L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> mediaService.getMedia(2L));
        assertFalse(Files.exists(storageDirectory.resolve("missing.wav")));
    }

    /**
     * Creates a recording fixture assigned to the supplied agent.
     *
     * @param agentId agent identifier assigned to the recording
     * @return the configured recording fixture
     */
    private static Recording recording(String agentId) {
        return Recording.builder().id(1L).agentId(agentId).build();
    }

    /**
     * Installs test authentication with the supplied role and agent claim.
     *
     * @param role authenticated user's role
     * @param agentId agent identifier claim, or {@code null} if absent
     */
    private void authenticate(UserRole role, String agentId) {
        String token = jwtTokenProvider.generateToken("test-user", role.name(), agentId);
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                "test-user", null, List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
        authentication.setDetails(new WebSecurityDetails(null, token));
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}