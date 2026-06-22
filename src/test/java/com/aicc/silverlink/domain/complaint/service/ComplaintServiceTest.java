package com.aicc.silverlink.domain.complaint.service;

import com.aicc.silverlink.domain.admin.entity.Admin;
import com.aicc.silverlink.domain.complaint.dto.ComplaintRequest;
import com.aicc.silverlink.domain.complaint.dto.ComplaintResponse;
import com.aicc.silverlink.domain.complaint.entity.Complaint;
import com.aicc.silverlink.domain.complaint.entity.Complaint.ComplaintStatus;
import com.aicc.silverlink.domain.complaint.repository.ComplaintRepository;
import com.aicc.silverlink.domain.notification.service.NotificationService;
import com.aicc.silverlink.domain.user.entity.Role;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.domain.user.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("ComplaintService 단위 테스트")
class ComplaintServiceTest {

    @InjectMocks
    private ComplaintService complaintService;

    @Mock
    private ComplaintRepository complaintRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationService notificationService;

    // ===== Helper Methods =====

    private User createMockUser(Long id, String name, Role role) {
        User user = mock(User.class);
        lenient().doReturn(id).when(user).getId();
        lenient().doReturn(name).when(user).getName();
        lenient().doReturn(role).when(user).getRole();
        return user;
    }

    private Complaint createMockComplaint(Long id, User writer, String title, String content, ComplaintStatus status) {
        Complaint complaint = mock(Complaint.class);
        lenient().doReturn(id).when(complaint).getId();
        lenient().doReturn(writer).when(complaint).getWriter();
        lenient().doReturn(title).when(complaint).getTitle();
        lenient().doReturn(content).when(complaint).getContent();
        lenient().doReturn(status).when(complaint).getStatus();
        lenient().doReturn(LocalDateTime.of(2025, 3, 15, 10, 0)).when(complaint).getCreatedAt();
        lenient().doReturn(null).when(complaint).getReplyContent();
        lenient().doReturn(null).when(complaint).getRepliedBy();
        lenient().doReturn(null).when(complaint).getRepliedAt();
        return complaint;
    }

    @Nested
    @DisplayName("민원 등록")
    class CreateComplaint {

        @Test
        @DisplayName("보호자가 민원을 정상적으로 등록한다")
        void success() {
            // given
            Long userId = 1L;
            User writer = createMockUser(userId, "김보호자", Role.GUARDIAN);
            User admin = createMockUser(100L, "관리자", Role.ADMIN);
            ComplaintRequest request = new ComplaintRequest("서비스 불만", "콜봇 응답이 느립니다", "서비스 품질");

            Complaint savedComplaint = createMockComplaint(10L, writer, "서비스 불만", "콜봇 응답이 느립니다", ComplaintStatus.WAITING);

            given(userRepository.findById(userId)).willReturn(Optional.of(writer));
            given(complaintRepository.save(any(Complaint.class))).willReturn(savedComplaint);
            given(userRepository.findByRoleIn(List.of(Role.ADMIN))).willReturn(List.of(admin));

            // when
            ComplaintResponse result = complaintService.createComplaint(userId, request);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getTitle()).isEqualTo("서비스 불만");
            assertThat(result.getStatus()).isEqualTo(ComplaintStatus.WAITING);
            verify(complaintRepository).save(any(Complaint.class));
            verify(notificationService).createComplaintNewNotification(
                    eq(100L), eq(10L), eq("김보호자"), eq("서비스 불만"));
        }

        @Test
        @DisplayName("사용자가 존재하지 않으면 예외 발생")
        void failWithInvalidUser() {
            // given
            Long userId = 999L;
            ComplaintRequest request = new ComplaintRequest("제목", "내용", null);

            given(userRepository.findById(userId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> complaintService.createComplaint(userId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("사용자를 찾을 수 없습니다");
        }
    }

    @Nested
    @DisplayName("내 민원 목록 조회")
    class GetMyComplaints {

        @Test
        @DisplayName("내 민원 목록을 정상적으로 조회한다")
        void success() {
            // given
            Long userId = 1L;
            User writer = createMockUser(userId, "김보호자", Role.GUARDIAN);

            Complaint complaint1 = createMockComplaint(1L, writer, "제목1", "내용1", ComplaintStatus.WAITING);
            Complaint complaint2 = createMockComplaint(2L, writer, "제목2", "내용2", ComplaintStatus.RESOLVED);

            given(complaintRepository.findByWriterIdOrderByCreatedAtDesc(userId))
                    .willReturn(List.of(complaint1, complaint2));

            // when
            List<ComplaintResponse> results = complaintService.getMyComplaints(userId);

            // then
            assertThat(results).hasSize(2);
            assertThat(results.get(0).getTitle()).isEqualTo("제목1");
            assertThat(results.get(1).getTitle()).isEqualTo("제목2");
        }

        @Test
        @DisplayName("민원이 없으면 빈 리스트 반환")
        void emptyList() {
            // given
            Long userId = 1L;
            given(complaintRepository.findByWriterIdOrderByCreatedAtDesc(userId)).willReturn(List.of());

            // when
            List<ComplaintResponse> results = complaintService.getMyComplaints(userId);

            // then
            assertThat(results).isEmpty();
        }
    }

    @Nested
    @DisplayName("민원 상세 조회")
    class GetComplaintDetail {

        @Test
        @DisplayName("본인 민원을 정상적으로 상세 조회한다")
        void success() {
            // given
            Long userId = 1L;
            Long complaintId = 10L;
            User writer = createMockUser(userId, "김보호자", Role.GUARDIAN);
            Complaint complaint = createMockComplaint(complaintId, writer, "제목", "내용", ComplaintStatus.WAITING);

            given(complaintRepository.findById(complaintId)).willReturn(Optional.of(complaint));

            // when
            ComplaintResponse result = complaintService.getComplaintDetail(complaintId, userId);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(complaintId);
            assertThat(result.getTitle()).isEqualTo("제목");
        }

        @Test
        @DisplayName("존재하지 않는 민원 조회 시 예외 발생")
        void failWithInvalidComplaintId() {
            // given
            Long complaintId = 999L;
            Long userId = 1L;

            given(complaintRepository.findById(complaintId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> complaintService.getComplaintDetail(complaintId, userId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("민원을 찾을 수 없습니다");
        }

        @Test
        @DisplayName("다른 사용자의 민원 조회 시 권한 없음 예외 발생")
        void failWithUnauthorizedAccess() {
            // given
            Long complaintId = 10L;
            Long userId = 1L;
            Long otherUserId = 2L;
            User writer = createMockUser(otherUserId, "다른 사용자", Role.GUARDIAN);
            Complaint complaint = createMockComplaint(complaintId, writer, "제목", "내용", ComplaintStatus.WAITING);

            given(complaintRepository.findById(complaintId)).willReturn(Optional.of(complaint));

            // when & then
            assertThatThrownBy(() -> complaintService.getComplaintDetail(complaintId, userId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("조회 권한이 없습니다");
        }
    }

    @Nested
    @DisplayName("민원 통계 조회")
    class GetMyComplaintStats {

        @Test
        @DisplayName("민원 통계를 정상적으로 조회한다")
        void success() {
            // given
            Long userId = 1L;

            given(complaintRepository.countByWriterIdAndStatus(userId, ComplaintStatus.WAITING)).willReturn(2L);
            given(complaintRepository.countByWriterIdAndStatus(userId, ComplaintStatus.PROCESSING)).willReturn(1L);
            given(complaintRepository.countByWriterIdAndStatus(userId, ComplaintStatus.RESOLVED)).willReturn(5L);
            given(complaintRepository.countByWriterId(userId)).willReturn(8L);

            // when
            Map<String, Long> stats = complaintService.getMyComplaintStats(userId);

            // then
            assertThat(stats.get("pending")).isEqualTo(2L);
            assertThat(stats.get("processing")).isEqualTo(1L);
            assertThat(stats.get("resolved")).isEqualTo(5L);
            assertThat(stats.get("total")).isEqualTo(8L);
        }
    }

    @Nested
    @DisplayName("전체 민원 조회 (관리자)")
    class GetAllComplaints {

        @Test
        @DisplayName("관리자가 페이지네이션으로 민원을 조회한다")
        void success() {
            // given
            Pageable pageable = PageRequest.of(0, 10);
            User writer = createMockUser(1L, "김보호자", Role.GUARDIAN);
            Complaint complaint = createMockComplaint(1L, writer, "제목", "내용", ComplaintStatus.WAITING);
            Page<Complaint> page = new PageImpl<>(List.of(complaint), pageable, 1);

            given(complaintRepository.findAll(pageable)).willReturn(page);

            // when
            Page<ComplaintResponse> results = complaintService.getAllComplaints(pageable);

            // then
            assertThat(results.getTotalElements()).isEqualTo(1);
            assertThat(results.getContent().get(0).getTitle()).isEqualTo("제목");
        }
    }

    @Nested
    @DisplayName("상태별 민원 조회 (관리자)")
    class GetComplaintsByStatus {

        @Test
        @DisplayName("상태별로 민원을 필터링하여 조회한다")
        void success() {
            // given
            Pageable pageable = PageRequest.of(0, 10);
            User writer = createMockUser(1L, "김보호자", Role.GUARDIAN);
            Complaint complaint = createMockComplaint(1L, writer, "제목", "내용", ComplaintStatus.PROCESSING);
            Page<Complaint> page = new PageImpl<>(List.of(complaint), pageable, 1);

            given(complaintRepository.findByStatus(ComplaintStatus.PROCESSING, pageable)).willReturn(page);

            // when
            Page<ComplaintResponse> results = complaintService.getComplaintsByStatus(ComplaintStatus.PROCESSING, pageable);

            // then
            assertThat(results.getTotalElements()).isEqualTo(1);
            assertThat(results.getContent().get(0).getStatus()).isEqualTo(ComplaintStatus.PROCESSING);
        }
    }

    @Nested
    @DisplayName("민원 답변 (관리자)")
    class ReplyToComplaint {

        @Test
        @DisplayName("관리자가 민원에 답변을 작성한다")
        void success() {
            // given
            Long complaintId = 10L;
            User writer = createMockUser(1L, "김보호자", Role.GUARDIAN);
            Admin admin = mock(Admin.class);
            Complaint complaint = createMockComplaint(complaintId, writer, "제목", "내용", ComplaintStatus.WAITING);

            given(complaintRepository.findById(complaintId)).willReturn(Optional.of(complaint));

            // when
            ComplaintResponse result = complaintService.replyToComplaint(complaintId, "답변 내용입니다", admin);

            // then
            assertThat(result).isNotNull();
            verify(complaint).reply("답변 내용입니다", admin);
            verify(notificationService).createComplaintReplyNotification(eq(1L), eq(complaintId), eq("제목"));
        }

        @Test
        @DisplayName("존재하지 않는 민원에 답변 시 예외 발생")
        void failWithInvalidComplaintId() {
            // given
            Long complaintId = 999L;
            Admin admin = mock(Admin.class);

            given(complaintRepository.findById(complaintId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> complaintService.replyToComplaint(complaintId, "답변", admin))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("민원을 찾을 수 없습니다");
        }
    }

    @Nested
    @DisplayName("민원 상태 변경 (관리자)")
    class UpdateComplaintStatus {

        @Test
        @DisplayName("관리자가 민원 상태를 변경한다")
        void success() {
            // given
            Long complaintId = 10L;
            User writer = createMockUser(1L, "김보호자", Role.GUARDIAN);
            Complaint complaint = createMockComplaint(complaintId, writer, "제목", "내용", ComplaintStatus.WAITING);

            given(complaintRepository.findById(complaintId)).willReturn(Optional.of(complaint));

            // when
            ComplaintResponse result = complaintService.updateComplaintStatus(complaintId, ComplaintStatus.PROCESSING);

            // then
            assertThat(result).isNotNull();
            verify(complaint).updateStatus(ComplaintStatus.PROCESSING);
        }

        @Test
        @DisplayName("존재하지 않는 민원의 상태 변경 시 예외 발생")
        void failWithInvalidComplaintId() {
            // given
            Long complaintId = 999L;

            given(complaintRepository.findById(complaintId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> complaintService.updateComplaintStatus(complaintId, ComplaintStatus.PROCESSING))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("민원을 찾을 수 없습니다");
        }
    }
}
