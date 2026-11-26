package org.datavoice.recordingmanager.service;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Path;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.datavoice.recordingmanager.domain.RecordingStatus;
import org.datavoice.recordingmanager.domain.UserRole;
import org.datavoice.recordingmanager.dto.RecordingDetailDTO;
import org.datavoice.recordingmanager.dto.TagRequest;
import org.datavoice.recordingmanager.entity.Recording;
import org.datavoice.recordingmanager.entity.Tag;
import org.datavoice.recordingmanager.exception.AccessDeniedException;
import org.datavoice.recordingmanager.exception.DuplicateResourceException;
import org.datavoice.recordingmanager.exception.InvalidSearchException;
import org.datavoice.recordingmanager.mapper.RecordingMapper;
import org.datavoice.recordingmanager.repository.RecordingLocationRepository;
import org.datavoice.recordingmanager.repository.RecordingRepository;
import org.datavoice.recordingmanager.repository.TagRepository;
import org.datavoice.recordingmanager.security.JwtTokenProvider;
import org.datavoice.recordingmanager.security.SecurityContextHelper;
import org.datavoice.recordingmanager.security.WebSecurityDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Verifies recording search, ownership, and tag-management behavior.
 *
 * @author Brandon N
 */
@ExtendWith(MockitoExtension.class)
class RecordingServiceTest {

    @Mock
    private RecordingRepository recordingRepository;

    @Mock
    private RecordingLocationRepository recordingLocationRepository;

    @Mock
    private TagRepository tagRepository;

    private final JwtTokenProvider jwtTokenProvider = new JwtTokenProvider(
            "test-secret-key-for-jwt-signing-123456", 3_600_000);
    private final RecordingMapper recordingMapper = new RecordingMapper();
    private final SecurityContextHelper securityContextHelper = new SecurityContextHelper(jwtTokenProvider);
    private RecordingService recordingService;

    /**
     * Creates the recording service and authenticates an administrator for each test.
     */
    @BeforeEach
    void setUp() {
        recordingService = new RecordingService(recordingRepository, recordingLocationRepository, tagRepository,
                recordingMapper, securityContextHelper);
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
     * Verifies that agent searches enforce ownership and accept a field-direction sort.
     */
    @Test
    void agentSearchAlwaysUsesOwnAgentIdAndAcceptsFieldDirectionSort() {
        authenticate(UserRole.AGENT, "agent-own");
        when(recordingRepository.findAll(anySpecification(), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(), PageRequest.of(0, 20), 0));

        recordingService.searchRecordings(null, null, "agent-other", null, null, 0, 20, "startTime,desc");

        ArgumentCaptor<Specification<Recording>> specification = ArgumentCaptor.forClass(Specification.class);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(recordingRepository).findAll(specification.capture(), pageable.capture());
        assertEquals(Sort.Direction.DESC, pageable.getValue().getSort().getOrderFor("startTime").getDirection());

        Root<Recording> root = org.mockito.Mockito.mock(Root.class);
        Path<Object> agentIdPath = org.mockito.Mockito.mock(Path.class);
        CriteriaBuilder criteriaBuilder = org.mockito.Mockito.mock(CriteriaBuilder.class);
        Predicate predicate = org.mockito.Mockito.mock(Predicate.class);
        when(root.get("agentId")).thenReturn(agentIdPath);
        when(criteriaBuilder.equal(agentIdPath, "agent-own")).thenReturn(predicate);

        specification.getValue().toPredicate(root, null, criteriaBuilder);

        verify(criteriaBuilder).equal(agentIdPath, "agent-own");
    }

    /**
     * Verifies that an agent without an identity claim cannot search recordings.
     */
    @Test
    void agentWithoutAgentIdClaimIsDeniedInsteadOfSearchingAllRecordings() {
        authenticate(UserRole.AGENT, null);

        assertThrows(AccessDeniedException.class,
                () -> recordingService.searchRecordings(null, null, null, null, null, 0, 20, null));

        verify(recordingRepository, never()).findAll(anySpecification(), any(Pageable.class));
    }

    /**
     * Verifies that invalid dates, pagination values, and sort fields are rejected.
     */
    @Test
    void invalidDatesPaginationAndSortAreRejected() {
        assertThrows(InvalidSearchException.class,
                () -> recordingService.searchRecordings("not-a-date", null, null, null, null, 0, 20, null));
        assertThrows(InvalidSearchException.class,
                () -> recordingService.searchRecordings("2026-11-14T00:00:00Z", "2026-11-13T00:00:00Z",
                        null, null, null, 0, 20, null));
        assertThrows(InvalidSearchException.class,
                () -> recordingService.searchRecordings(null, null, null, null, null, -1, 20, null));
        assertThrows(InvalidSearchException.class,
                () -> recordingService.searchRecordings(null, null, null, null, null, 0, 101, null));
        assertThrows(InvalidSearchException.class,
                () -> recordingService.searchRecordings(null, null, null, null, null, 0, 20, "password,asc"));

        verify(recordingRepository, never()).findAll(anySpecification(), any(Pageable.class));
    }

    /**
     * Verifies that agents cannot view another agent's recording or modify its tags.
     */
    @Test
    void agentCannotReadAnotherAgentsDetailOrMutateTags() {
        Recording recording = recording("agent-other");
        authenticate(UserRole.AGENT, "agent-own");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));

        assertThrows(AccessDeniedException.class, () -> recordingService.getRecordingDetail(1L));
        assertThrows(AccessDeniedException.class,
                () -> recordingService.addTag(1L, TagRequest.builder().name("urgent").build()));
        assertThrows(AccessDeniedException.class, () -> recordingService.removeTag(1L, 3L));

        verify(tagRepository, never()).save(any(Tag.class));
    }

    /**
     * Verifies that an administrator can view another agent's recording details.
     */
    @Test
    void adminCanReadAnotherAgentsDetail() {
        Recording recording = recording("agent-other");
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));
        when(recordingLocationRepository.findByRecordingIdOrderByEventTimestampAsc(1L)).thenReturn(List.of());

        RecordingDetailDTO detail = recordingService.getRecordingDetail(1L);

        assertEquals(1L, detail.getId());
        assertEquals("agent-other", detail.getAgentId());
    }

    /**
     * Verifies that tag names are checked case-insensitively when adding a tag.
     */
    @Test
    void adminTagAdditionRejectsExistingNameWithoutCaseSensitivity() {
        Tag tag = Tag.builder().id(3L).name("Urgent").nameLower("urgent").build();
        Recording recording = recording("agent-other");
        recording.setTags(new ArrayList<>(List.of(tag)));
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));

        assertThrows(DuplicateResourceException.class,
                () -> recordingService.addTag(1L, TagRequest.builder().name(" URGENT ").build()));

        verify(tagRepository, never()).save(any(Tag.class));
    }

    /**
     * Verifies that an administrator can add a new tag and remove its association.
     */
    @Test
    void adminCanAddAndRemoveTags() {
        Recording recording = recording("agent-other");
        Tag tag = Tag.builder().id(3L).name("urgent").nameLower("urgent").recordings(new ArrayList<>()).build();
        when(recordingRepository.findById(1L)).thenReturn(Optional.of(recording));
        when(tagRepository.findByNameLower("urgent")).thenReturn(Optional.empty());
        when(tagRepository.save(any(Tag.class))).thenReturn(tag);
        when(tagRepository.findById(3L)).thenReturn(Optional.of(tag));

        assertEquals("urgent", recordingService.addTag(1L, TagRequest.builder().name(" Urgent ").build())
                .get(0).getName());
        assertEquals(List.of(), recordingService.removeTag(1L, 3L));

        verify(recordingRepository, org.mockito.Mockito.times(2)).save(recording);
    }

    /**
     * Creates a Mockito matcher for any recording search specification.
     *
     * @return the specification matcher
     */
    @SuppressWarnings("unchecked")
    private static Specification<Recording> anySpecification() {
        return any(Specification.class);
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

    /**
     * Creates a standard recording fixture assigned to the supplied agent.
     *
     * @param agentId agent identifier assigned to the recording
     * @return the configured recording fixture
     */
    private static Recording recording(String agentId) {
        return Recording.builder()
                .id(1L)
                .sessionId("sess-123")
                .agentId(agentId)
                .caller("caller")
                .callee("callee")
                .startTime(Instant.parse("2026-11-13T08:21:32Z"))
                .status(RecordingStatus.IN_PROGRESS)
                .tags(new ArrayList<>())
                .build();
    }
}