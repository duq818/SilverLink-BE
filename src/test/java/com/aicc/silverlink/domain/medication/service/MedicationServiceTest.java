package com.aicc.silverlink.domain.medication.service;

import com.aicc.silverlink.domain.elderly.entity.Elderly;
import com.aicc.silverlink.domain.elderly.repository.ElderlyRepository;
import com.aicc.silverlink.domain.medication.dto.MedicationRequest;
import com.aicc.silverlink.domain.medication.dto.MedicationResponse;
import com.aicc.silverlink.domain.medication.entity.MedicationSchedule;
import com.aicc.silverlink.domain.medication.entity.MedicationScheduleTime;
import com.aicc.silverlink.domain.medication.repository.MedicationScheduleRepository;
import com.aicc.silverlink.domain.medication.repository.MedicationScheduleTimeRepository;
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

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("MedicationService 단위 테스트")
class MedicationServiceTest {

    @InjectMocks
    private MedicationService medicationService;

    @Mock
    private MedicationScheduleRepository scheduleRepository;
    @Mock
    private MedicationScheduleTimeRepository scheduleTimeRepository;
    @Mock
    private ElderlyRepository elderlyRepository;
    @Mock
    private UserRepository userRepository;

    // ===== Helper Methods =====

    private Elderly createMockElderly(Long id) {
        Elderly elderly = mock(Elderly.class);
        lenient().doReturn(id).when(elderly).getId();
        return elderly;
    }

    private User createMockUser(Long id) {
        User user = mock(User.class);
        lenient().doReturn(id).when(user).getId();
        lenient().doReturn("홍길동").when(user).getName();
        return user;
    }

    private MedicationSchedule createMockSchedule(Long id, Elderly elderly, String name, boolean active) {
        MedicationSchedule schedule = mock(MedicationSchedule.class);
        lenient().doReturn(id).when(schedule).getId();
        lenient().doReturn(elderly).when(schedule).getElderly();
        lenient().doReturn(name).when(schedule).getMedicationName();
        lenient().doReturn("1정").when(schedule).getDosageText();
        lenient().doReturn(LocalDate.of(2025, 1, 1)).when(schedule).getStartDate();
        lenient().doReturn(null).when(schedule).getEndDate();
        lenient().doReturn(active).when(schedule).isActive();
        lenient().doReturn(MedicationSchedule.IntakeTiming.AFTER_MEAL).when(schedule).getIntakeTiming();
        return schedule;
    }

    private MedicationScheduleTime createMockScheduleTime(Long id, MedicationSchedule schedule,
                                                           short seq, LocalTime time) {
        MedicationScheduleTime scheduleTime = mock(MedicationScheduleTime.class);
        lenient().doReturn(id).when(scheduleTime).getId();
        lenient().doReturn(schedule).when(scheduleTime).getSchedule();
        lenient().doReturn(seq).when(scheduleTime).getDoseSeq();
        lenient().doReturn(time).when(scheduleTime).getIntakeTime();
        return scheduleTime;
    }

    @Nested
    @DisplayName("복약 일정 등록")
    class CreateMedication {

        @Test
        @DisplayName("정상적으로 복약 일정을 등록한다")
        void success() {
            // given
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            User user = createMockUser(elderlyUserId);

            MedicationRequest request = new MedicationRequest(
                    "아스피린", "1정", List.of("morning", "evening"),
                    "식후 30분", LocalDate.of(2025, 1, 1), LocalDate.of(2025, 6, 30), true);

            MedicationSchedule savedSchedule = createMockSchedule(10L, elderly, "아스피린", true);

            given(elderlyRepository.findById(elderlyUserId)).willReturn(Optional.of(elderly));
            given(userRepository.findById(elderlyUserId)).willReturn(Optional.of(user));
            given(scheduleRepository.save(any(MedicationSchedule.class))).willReturn(savedSchedule);
            given(scheduleTimeRepository.saveAll(anyList())).willAnswer(invocation -> invocation.getArgument(0));

            // when
            MedicationResponse result = medicationService.createMedication(elderlyUserId, request);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getName()).isEqualTo("아스피린");
            verify(scheduleRepository).save(any(MedicationSchedule.class));
            verify(scheduleTimeRepository).saveAll(anyList());
        }

        @Test
        @DisplayName("어르신 정보가 없으면 예외 발생")
        void failWithInvalidElderly() {
            // given
            Long elderlyUserId = 999L;
            MedicationRequest request = new MedicationRequest(
                    "아스피린", "1정", List.of("morning"), null, null, null, true);

            given(elderlyRepository.findById(elderlyUserId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> medicationService.createMedication(elderlyUserId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("어르신 정보를 찾을 수 없습니다");
        }

        @Test
        @DisplayName("사용자 정보가 없으면 예외 발생")
        void failWithInvalidUser() {
            // given
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            MedicationRequest request = new MedicationRequest(
                    "아스피린", "1정", List.of("morning"), null, null, null, true);

            given(elderlyRepository.findById(elderlyUserId)).willReturn(Optional.of(elderly));
            given(userRepository.findById(elderlyUserId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> medicationService.createMedication(elderlyUserId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("사용자 정보를 찾을 수 없습니다");
        }
    }

    @Nested
    @DisplayName("복약 일정 목록 조회")
    class GetMyMedications {

        @Test
        @DisplayName("복약 일정 목록을 정상적으로 조회한다")
        void success() {
            // given
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);

            MedicationSchedule schedule1 = createMockSchedule(1L, elderly, "아스피린", true);
            MedicationSchedule schedule2 = createMockSchedule(2L, elderly, "비타민D", true);

            MedicationScheduleTime time1 = createMockScheduleTime(1L, schedule1, (short) 1, LocalTime.of(8, 0));
            MedicationScheduleTime time2 = createMockScheduleTime(2L, schedule2, (short) 1, LocalTime.of(12, 0));

            given(scheduleRepository.findByElderlyUserIdAndIsActiveTrueOrderByCreatedAtDesc(elderlyUserId))
                    .willReturn(List.of(schedule1, schedule2));
            given(scheduleTimeRepository.findByScheduleIdIn(List.of(1L, 2L)))
                    .willReturn(List.of(time1, time2));

            // when
            List<MedicationResponse> results = medicationService.getMyMedications(elderlyUserId);

            // then
            assertThat(results).hasSize(2);
            assertThat(results.get(0).getName()).isEqualTo("아스피린");
            assertThat(results.get(1).getName()).isEqualTo("비타민D");
        }

        @Test
        @DisplayName("복약 일정이 없으면 빈 리스트 반환")
        void emptyList() {
            // given
            Long elderlyUserId = 1L;
            given(scheduleRepository.findByElderlyUserIdAndIsActiveTrueOrderByCreatedAtDesc(elderlyUserId))
                    .willReturn(List.of());

            // when
            List<MedicationResponse> results = medicationService.getMyMedications(elderlyUserId);

            // then
            assertThat(results).isEmpty();
        }
    }

    @Nested
    @DisplayName("복약 일정 상세 조회")
    class GetMedicationDetail {

        @Test
        @DisplayName("정상적으로 복약 일정 상세를 조회한다")
        void success() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);
            MedicationScheduleTime time = createMockScheduleTime(1L, schedule, (short) 1, LocalTime.of(8, 0));

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));
            given(scheduleTimeRepository.findByScheduleIdOrderByDoseSeq(scheduleId)).willReturn(List.of(time));

            // when
            MedicationResponse result = medicationService.getMedicationDetail(scheduleId, elderlyUserId);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(scheduleId);
            assertThat(result.getName()).isEqualTo("아스피린");
        }

        @Test
        @DisplayName("존재하지 않는 일정 조회 시 예외 발생")
        void failWithInvalidScheduleId() {
            // given
            Long scheduleId = 999L;
            Long elderlyUserId = 1L;

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> medicationService.getMedicationDetail(scheduleId, elderlyUserId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("복약 일정을 찾을 수 없습니다");
        }

        @Test
        @DisplayName("다른 어르신의 일정 조회 시 권한 없음 예외 발생")
        void failWithUnauthorizedAccess() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Long otherElderlyUserId = 2L;
            Elderly elderly = createMockElderly(otherElderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));

            // when & then
            assertThatThrownBy(() -> medicationService.getMedicationDetail(scheduleId, elderlyUserId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("조회 권한이 없습니다");
        }
    }

    @Nested
    @DisplayName("복약 일정 삭제")
    class DeleteMedication {

        @Test
        @DisplayName("정상적으로 복약 일정을 비활성화한다")
        void success() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));

            // when
            medicationService.deleteMedication(scheduleId, elderlyUserId);

            // then
            verify(schedule).deactivate();
        }

        @Test
        @DisplayName("존재하지 않는 일정 삭제 시 예외 발생")
        void failWithInvalidScheduleId() {
            // given
            Long scheduleId = 999L;
            Long elderlyUserId = 1L;

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> medicationService.deleteMedication(scheduleId, elderlyUserId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("복약 일정을 찾을 수 없습니다");
        }

        @Test
        @DisplayName("다른 어르신의 일정 삭제 시 권한 없음 예외 발생")
        void failWithUnauthorizedAccess() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Long otherElderlyUserId = 2L;
            Elderly elderly = createMockElderly(otherElderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));

            // when & then
            assertThatThrownBy(() -> medicationService.deleteMedication(scheduleId, elderlyUserId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("삭제 권한이 없습니다");
        }
    }

    @Nested
    @DisplayName("알림 토글")
    class ToggleReminder {

        @Test
        @DisplayName("정상적으로 알림을 토글한다")
        void success() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);
            MedicationScheduleTime time = createMockScheduleTime(1L, schedule, (short) 1, LocalTime.of(8, 0));

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));
            given(scheduleTimeRepository.findByScheduleIdOrderByDoseSeq(scheduleId)).willReturn(List.of(time));

            // when
            MedicationResponse result = medicationService.toggleReminder(scheduleId, elderlyUserId);

            // then
            assertThat(result).isNotNull();
            verify(schedule).toggleActive();
        }

        @Test
        @DisplayName("다른 어르신의 일정 토글 시 권한 없음 예외 발생")
        void failWithUnauthorizedAccess() {
            // given
            Long scheduleId = 10L;
            Long elderlyUserId = 1L;
            Long otherElderlyUserId = 2L;
            Elderly elderly = createMockElderly(otherElderlyUserId);
            MedicationSchedule schedule = createMockSchedule(scheduleId, elderly, "아스피린", true);

            given(scheduleRepository.findById(scheduleId)).willReturn(Optional.of(schedule));

            // when & then
            assertThatThrownBy(() -> medicationService.toggleReminder(scheduleId, elderlyUserId))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("수정 권한이 없습니다");
        }
    }

    @Nested
    @DisplayName("상담사용 복약 일정 조회")
    class GetMedicationsByElderly {

        @Test
        @DisplayName("상담사가 어르신의 복약 일정을 조회한다")
        void success() {
            // given
            Long elderlyUserId = 1L;
            Elderly elderly = createMockElderly(elderlyUserId);
            MedicationSchedule schedule = createMockSchedule(1L, elderly, "아스피린", true);
            MedicationScheduleTime time = createMockScheduleTime(1L, schedule, (short) 1, LocalTime.of(8, 0));

            given(scheduleRepository.findByElderlyUserIdAndIsActiveTrueOrderByCreatedAtDesc(elderlyUserId))
                    .willReturn(List.of(schedule));
            given(scheduleTimeRepository.findByScheduleIdIn(List.of(1L)))
                    .willReturn(List.of(time));

            // when
            List<MedicationResponse> results = medicationService.getMedicationsByElderly(elderlyUserId);

            // then
            assertThat(results).hasSize(1);
            assertThat(results.get(0).getName()).isEqualTo("아스피린");
        }
    }
}
