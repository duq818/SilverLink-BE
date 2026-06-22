package com.aicc.silverlink.domain.counseling.service;

import com.aicc.silverlink.domain.counseling.dto.CounselingRecordRequest;
import com.aicc.silverlink.domain.counseling.dto.CounselingRecordResponse;
import com.aicc.silverlink.domain.counseling.entity.CounselingRecord;
import com.aicc.silverlink.domain.counseling.entity.CounselingRecord.CounselingStatus;
import com.aicc.silverlink.domain.counseling.entity.CounselingRecord.CounselingType;
import com.aicc.silverlink.domain.counseling.repository.CounselingRecordRepository;
import com.aicc.silverlink.domain.counselor.entity.Counselor;
import com.aicc.silverlink.domain.counselor.repository.CounselorRepository;
import com.aicc.silverlink.domain.elderly.entity.Elderly;
import com.aicc.silverlink.domain.elderly.repository.ElderlyRepository;
import com.aicc.silverlink.domain.user.entity.User;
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
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("CounselingRecordService 단위 테스트")
class CounselingRecordServiceTest {

    @InjectMocks
    private CounselingRecordService counselingRecordService;

    @Mock
    private CounselingRecordRepository counselingRecordRepository;
    @Mock
    private CounselorRepository counselorRepository;
    @Mock
    private ElderlyRepository elderlyRepository;

    // ===== Helper Methods =====

    private Counselor createMockCounselor(Long id) {
        Counselor counselor = mock(Counselor.class);
        lenient().doReturn(id).when(counselor).getId();
        return counselor;
    }

    private Elderly createMockElderly(Long id) {
        Elderly elderly = mock(Elderly.class);
        lenient().doReturn(id).when(elderly).getId();
        User user = mock(User.class);
        lenient().doReturn("박어르신").when(user).getName();
        lenient().doReturn(user).when(elderly).getUser();
        return elderly;
    }

    private CounselingRecord createMockRecord(Long id, Counselor counselor, Elderly elderly) {
        CounselingRecord record = mock(CounselingRecord.class);
        lenient().doReturn(id).when(record).getId();
        lenient().doReturn(counselor).when(record).getCounselor();
        lenient().doReturn(elderly).when(record).getElderly();
        lenient().doReturn(LocalDate.of(2025, 3, 15)).when(record).getCounselingDate();
        lenient().doReturn(LocalTime.of(14, 0)).when(record).getCounselingTime();
        lenient().doReturn(CounselingType.PHONE).when(record).getType();
        lenient().doReturn("건강상담").when(record).getCategory();
        lenient().doReturn("건강 상태 확인").when(record).getSummary();
        lenient().doReturn("오늘 어르신 컨디션 양호").when(record).getContent();
        lenient().doReturn("양호").when(record).getResult();
        lenient().doReturn("다음 주 재통화").when(record).getFollowUp();
        lenient().doReturn(CounselingStatus.COMPLETED).when(record).getStatus();
        return record;
    }

    private CounselingRecordRequest createMockRequest() {
        CounselingRecordRequest request = mock(CounselingRecordRequest.class);
        lenient().doReturn(100L).when(request).getSeniorId();
        lenient().doReturn(LocalDate.of(2025, 3, 15)).when(request).getDate();
        lenient().doReturn(LocalTime.of(14, 0)).when(request).getTime();
        lenient().doReturn(CounselingType.PHONE).when(request).getType();
        lenient().doReturn("건강상담").when(request).getCategory();
        lenient().doReturn("건강 상태 확인").when(request).getSummary();
        lenient().doReturn("오늘 어르신 컨디션 양호").when(request).getContent();
        lenient().doReturn("양호").when(request).getResult();
        lenient().doReturn("다음 주 재통화").when(request).getFollowUp();
        lenient().doReturn(CounselingStatus.COMPLETED).when(request).getStatus();
        return request;
    }

    @Nested
    @DisplayName("상담 기록 생성")
    class CreateRecord {

        @Test
        @DisplayName("상담사가 상담 기록을 정상적으로 생성한다")
        void success() {
            // given
            Long counselorId = 1L;
            Counselor counselor = createMockCounselor(counselorId);
            Elderly elderly = createMockElderly(100L);
            CounselingRecordRequest request = createMockRequest();
            CounselingRecord savedRecord = createMockRecord(10L, counselor, elderly);

            given(counselorRepository.findById(counselorId)).willReturn(Optional.of(counselor));
            given(elderlyRepository.findById(100L)).willReturn(Optional.of(elderly));
            given(counselingRecordRepository.save(any(CounselingRecord.class))).willReturn(savedRecord);

            // when
            CounselingRecordResponse result = counselingRecordService.createRecord(counselorId, request);

            // then
            assertThat(result).isNotNull();
            assertThat(result.getId()).isEqualTo(10L);
            assertThat(result.getSeniorId()).isEqualTo(100L);
            assertThat(result.getSeniorName()).isEqualTo("박어르신");
            assertThat(result.getType()).isEqualTo(CounselingType.PHONE);
            assertThat(result.getStatus()).isEqualTo(CounselingStatus.COMPLETED);
            verify(counselingRecordRepository).save(any(CounselingRecord.class));
        }

        @Test
        @DisplayName("상담사 ID가 유효하지 않으면 예외 발생")
        void failWithInvalidCounselor() {
            // given
            Long counselorId = 999L;
            CounselingRecordRequest request = createMockRequest();

            given(counselorRepository.findById(counselorId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> counselingRecordService.createRecord(counselorId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid counselor ID");
        }

        @Test
        @DisplayName("어르신 ID가 유효하지 않으면 예외 발생")
        void failWithInvalidElderly() {
            // given
            Long counselorId = 1L;
            Counselor counselor = createMockCounselor(counselorId);
            CounselingRecordRequest request = createMockRequest();

            given(counselorRepository.findById(counselorId)).willReturn(Optional.of(counselor));
            given(elderlyRepository.findById(100L)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> counselingRecordService.createRecord(counselorId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid elderly ID");
        }
    }

    @Nested
    @DisplayName("내 상담 기록 조회")
    class GetMyRecords {

        @Test
        @DisplayName("상담사의 상담 기록 목록을 조회한다")
        void success() {
            // given
            Long counselorId = 1L;
            Counselor counselor = createMockCounselor(counselorId);
            Elderly elderly = createMockElderly(100L);
            CounselingRecord record1 = createMockRecord(1L, counselor, elderly);
            CounselingRecord record2 = createMockRecord(2L, counselor, elderly);

            given(counselingRecordRepository.findByCounselorIdOrderByCounselingDateDescCounselingTimeDesc(counselorId))
                    .willReturn(List.of(record1, record2));

            // when
            List<CounselingRecordResponse> results = counselingRecordService.getMyRecords(counselorId);

            // then
            assertThat(results).hasSize(2);
            assertThat(results.get(0).getId()).isEqualTo(1L);
            assertThat(results.get(1).getId()).isEqualTo(2L);
        }

        @Test
        @DisplayName("상담 기록이 없으면 빈 리스트를 반환한다")
        void emptyList() {
            // given
            Long counselorId = 1L;
            given(counselingRecordRepository.findByCounselorIdOrderByCounselingDateDescCounselingTimeDesc(counselorId))
                    .willReturn(List.of());

            // when
            List<CounselingRecordResponse> results = counselingRecordService.getMyRecords(counselorId);

            // then
            assertThat(results).isEmpty();
        }
    }

    @Nested
    @DisplayName("어르신별 상담 기록 조회")
    class GetRecordsByElderly {

        @Test
        @DisplayName("어르신의 상담 기록을 조회한다")
        void success() {
            // given
            Long elderlyId = 100L;
            Counselor counselor = createMockCounselor(1L);
            Elderly elderly = createMockElderly(elderlyId);
            CounselingRecord record = createMockRecord(1L, counselor, elderly);

            given(counselingRecordRepository.findByElderlyIdOrderByCounselingDateDescCounselingTimeDesc(elderlyId))
                    .willReturn(List.of(record));

            // when
            List<CounselingRecordResponse> results = counselingRecordService.getRecordsByElderly(elderlyId);

            // then
            assertThat(results).hasSize(1);
            assertThat(results.get(0).getSeniorId()).isEqualTo(elderlyId);
            assertThat(results.get(0).getSeniorName()).isEqualTo("박어르신");
        }
    }

    @Nested
    @DisplayName("상담 기록 수정")
    class UpdateRecord {

        @Test
        @DisplayName("상담사가 본인의 상담 기록을 수정한다")
        void success() {
            // given
            Long counselorId = 1L;
            Long recordId = 10L;
            Counselor counselor = createMockCounselor(counselorId);
            Elderly elderly = createMockElderly(100L);
            CounselingRecord record = createMockRecord(recordId, counselor, elderly);
            CounselingRecordRequest updateRequest = createMockRequest();

            given(counselingRecordRepository.findById(recordId)).willReturn(Optional.of(record));

            // when
            CounselingRecordResponse result = counselingRecordService.updateRecord(counselorId, recordId, updateRequest);

            // then
            assertThat(result).isNotNull();
            verify(record).update(
                    any(LocalDate.class), any(LocalTime.class), any(CounselingType.class),
                    anyString(), anyString(), anyString(), anyString(), anyString(), any(CounselingStatus.class));
        }

        @Test
        @DisplayName("존재하지 않는 기록 수정 시 예외 발생")
        void failWithInvalidRecordId() {
            // given
            Long counselorId = 1L;
            Long recordId = 999L;
            CounselingRecordRequest request = createMockRequest();

            given(counselingRecordRepository.findById(recordId)).willReturn(Optional.empty());

            // when & then
            assertThatThrownBy(() -> counselingRecordService.updateRecord(counselorId, recordId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Invalid record ID");
        }

        @Test
        @DisplayName("다른 상담사의 기록 수정 시 권한 없음 예외 발생")
        void failWithUnauthorizedAccess() {
            // given
            Long counselorId = 1L;
            Long otherCounselorId = 2L;
            Long recordId = 10L;
            Counselor otherCounselor = createMockCounselor(otherCounselorId);
            Elderly elderly = createMockElderly(100L);
            CounselingRecord record = createMockRecord(recordId, otherCounselor, elderly);
            CounselingRecordRequest request = createMockRequest();

            given(counselingRecordRepository.findById(recordId)).willReturn(Optional.of(record));

            // when & then
            assertThatThrownBy(() -> counselingRecordService.updateRecord(counselorId, recordId, request))
                    .isInstanceOf(IllegalArgumentException.class)
                    .hasMessageContaining("Unauthorized to update this record");
        }
    }
}
