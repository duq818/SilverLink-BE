package com.aicc.silverlink.domain.audit.service;

import com.aicc.silverlink.domain.audit.entity.AuditLog;
import com.aicc.silverlink.domain.audit.repository.AuditLogRepository;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.domain.user.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("AuditLogService 단위 테스트")
class AuditLogServiceTest {

    @InjectMocks
    private AuditLogService auditLogService;

    @Mock
    private AuditLogRepository auditLogRepository;
    @Mock
    private UserRepository userRepository;
    @Spy
    private ObjectMapper objectMapper = new ObjectMapper();

    @Nested
    @DisplayName("감사 로그 기록")
    class RecordLog {

        @Test
        @DisplayName("정상적으로 감사 로그를 기록한다 (JSON 메타 데이터)")
        void successWithJsonMeta() {
            // given
            Long actorId = 1L;
            User actor = mock(User.class);
            given(userRepository.getReferenceById(actorId)).willReturn(actor);

            String jsonMeta = "{\"description\": \"약관 생성\"}";

            // when
            auditLogService.recordLog(actorId, "CREATE_TERMS", "Terms", 100L, "192.168.1.1", jsonMeta);

            // then
            ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(captor.capture());

            AuditLog savedLog = captor.getValue();
            assertThat(savedLog.getActor()).isEqualTo(actor);
            assertThat(savedLog.getAction()).isEqualTo("CREATE_TERMS");
            assertThat(savedLog.getTargetEntity()).isEqualTo("Terms");
            assertThat(savedLog.getTargetId()).isEqualTo(100L);
            assertThat(savedLog.getIpAddress()).isEqualTo("192.168.1.1");
            assertThat(savedLog.getMeta()).isEqualTo(jsonMeta);
        }

        @Test
        @DisplayName("비-JSON 메타 데이터는 JSON 객체로 감싸진다")
        void successWithNonJsonMeta() {
            // given
            Long actorId = 1L;
            User actor = mock(User.class);
            given(userRepository.getReferenceById(actorId)).willReturn(actor);

            String nonJsonMeta = "약관이 생성되었습니다";

            // when
            auditLogService.recordLog(actorId, "CREATE_TERMS", "Terms", 100L, "192.168.1.1", nonJsonMeta);

            // then
            ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(captor.capture());

            AuditLog savedLog = captor.getValue();
            assertThat(savedLog.getMeta()).contains("description");
            assertThat(savedLog.getMeta()).contains("약관이 생성되었습니다");
        }

        @Test
        @DisplayName("null 메타 데이터는 빈 JSON 객체로 변환된다")
        void successWithNullMeta() {
            // given
            Long actorId = 1L;
            User actor = mock(User.class);
            given(userRepository.getReferenceById(actorId)).willReturn(actor);

            // when
            auditLogService.recordLog(actorId, "LOGIN", "User", 1L, "10.0.0.1", null);

            // then
            ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(captor.capture());

            AuditLog savedLog = captor.getValue();
            assertThat(savedLog.getMeta()).isEqualTo("{}");
        }

        @Test
        @DisplayName("빈 문자열 메타 데이터는 빈 JSON 객체로 변환된다")
        void successWithEmptyMeta() {
            // given
            Long actorId = 1L;
            User actor = mock(User.class);
            given(userRepository.getReferenceById(actorId)).willReturn(actor);

            // when
            auditLogService.recordLog(actorId, "LOGOUT", "User", 1L, "10.0.0.1", "   ");

            // then
            ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(captor.capture());

            AuditLog savedLog = captor.getValue();
            assertThat(savedLog.getMeta()).isEqualTo("{}");
        }

        @Test
        @DisplayName("actorId가 null이면 actor를 null로 설정한다")
        void successWithNullActorId() {
            // when
            auditLogService.recordLog(null, "SYSTEM_EVENT", "System", null, null, null);

            // then
            ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
            verify(auditLogRepository).save(captor.capture());

            AuditLog savedLog = captor.getValue();
            assertThat(savedLog.getActor()).isNull();
            assertThat(savedLog.getAction()).isEqualTo("SYSTEM_EVENT");
        }

        @Test
        @DisplayName("저장 중 예외 발생 시 로그만 남기고 정상 종료한다")
        void doesNotThrowOnSaveFailure() {
            // given
            Long actorId = 1L;
            User actor = mock(User.class);
            given(userRepository.getReferenceById(actorId)).willReturn(actor);
            given(auditLogRepository.save(any(AuditLog.class))).willThrow(new RuntimeException("DB 오류"));

            // when & then - 예외가 전파되지 않아야 함
            auditLogService.recordLog(actorId, "ACTION", "Entity", 1L, "127.0.0.1", null);

            verify(auditLogRepository).save(any(AuditLog.class));
        }
    }

    @Nested
    @DisplayName("감사 로그 조회")
    class FindAllLogs {

        @Test
        @DisplayName("감사 로그 목록을 페이징하여 조회한다")
        void success() {
            // given
            Pageable pageable = PageRequest.of(0, 10);
            AuditLog log1 = mock(AuditLog.class);
            AuditLog log2 = mock(AuditLog.class);
            Page<AuditLog> page = new PageImpl<>(List.of(log1, log2), pageable, 2);

            given(auditLogRepository.findAll(pageable)).willReturn(page);

            // when
            Page<AuditLog> result = auditLogService.findAllLogs(pageable);

            // then
            assertThat(result.getTotalElements()).isEqualTo(2);
            assertThat(result.getContent()).containsExactly(log1, log2);
        }

        @Test
        @DisplayName("로그가 없으면 빈 페이지를 반환한다")
        void emptyPage() {
            // given
            Pageable pageable = PageRequest.of(0, 10);
            Page<AuditLog> emptyPage = new PageImpl<>(List.of(), pageable, 0);

            given(auditLogRepository.findAll(pageable)).willReturn(emptyPage);

            // when
            Page<AuditLog> result = auditLogService.findAllLogs(pageable);

            // then
            assertThat(result.getTotalElements()).isZero();
            assertThat(result.getContent()).isEmpty();
        }
    }
}
