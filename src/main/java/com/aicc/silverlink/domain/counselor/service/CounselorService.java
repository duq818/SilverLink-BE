package com.aicc.silverlink.domain.counselor.service;

import com.aicc.silverlink.domain.assignment.repository.AssignmentRepository;
import com.aicc.silverlink.domain.counselor.dto.CounselorRequest;
import com.aicc.silverlink.domain.counselor.dto.CounselorResponse;
import com.aicc.silverlink.domain.counselor.dto.CounselorUpdateRequest;
import com.aicc.silverlink.domain.counselor.entity.Counselor;
import com.aicc.silverlink.domain.counselor.repository.CounselorRepository;
import com.aicc.silverlink.domain.system.entity.AdministrativeDivision;
import com.aicc.silverlink.domain.user.entity.Role;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.global.util.EntityFinder;
import com.aicc.silverlink.global.util.UserRegistrationHelper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RequiredArgsConstructor
@Service
@Transactional(readOnly = true)
public class CounselorService {

    private final CounselorRepository counselorRepository;
    private final AssignmentRepository assignmentRepository;
    private final EntityFinder entityFinder;
    private final UserRegistrationHelper registrationHelper;

    @Transactional
    public CounselorResponse register(CounselorRequest request) {
        AdministrativeDivision division = entityFinder.getDivision(request.getAdmCode());

        User user = registrationHelper.createAndSaveUser(
                request.getLoginId(),
                request.getPassword(),
                request.getName(),
                request.getPhone(),
                request.getEmail(),
                Role.COUNSELOR
        );

        Counselor counselor = Counselor.create(
                user,
                request.getEmployeeNo(),
                request.getDepartment(),
                request.getOfficePhone(),
                request.getJoinedAt(),
                division);
        counselorRepository.save(counselor);

        log.info("상담사 등록 완료 - userId: {}, admCode: {}", user.getId(), request.getAdmCode());

        return CounselorResponse.from(counselor);
    }

    public CounselorResponse getCounselor(Long id) {
        Counselor counselor = entityFinder.getCounselorWithUser(id);
        int assignedCount = assignmentRepository.countActiveByCounselorId(counselor.getId());
        return CounselorResponse.from(counselor, assignedCount);
    }

    public List<CounselorResponse> getAllCounselors() {
        return counselorRepository.findAllWithUser().stream()
                .map(counselor -> {
                    int assignedCount = assignmentRepository.countActiveByCounselorId(counselor.getId());
                    return CounselorResponse.from(counselor, assignedCount);
                })
                .collect(Collectors.toList());
    }

    /**
     * 상담사 본인 정보 수정 로직
     */
    @Transactional
    public CounselorResponse updateCounselor(Long id, CounselorUpdateRequest request) {
        // 1. 기존 상담사 정보 조회 (Fetch Join 등을 통해 User를 함께 가져오는 것을 권장)
        Counselor counselor = entityFinder.getCounselorWithUser(id);

        // 2. 연관된 User 정보 업데이트 (User 엔티티에 updateProfile 메서드가 있어야 함)
        User user = counselor.getUser();
        user.updateProfile(request.getName(), request.getPhone(), request.getEmail());

        // 3. Counselor 전용 정보 업데이트
        counselor.updateInfo(request.getDepartment(), request.getOfficePhone());

        log.info("상담사 정보 수정 완료 - userId: {}", id);

        // 4. Dirty Checking에 의해 트랜잭션 종료 시 자동 반영됨
        return CounselorResponse.from(counselor);
    }

    public List<CounselorResponse> getCounselorsByAdmCode(Long admCode) {
        return counselorRepository.findByAdmCode(admCode).stream()
                .map(CounselorResponse::from)
                .collect(Collectors.toList());
    }

    public List<CounselorResponse> getCounselorsBySido(String sidoCode) {
        return counselorRepository.findBySidoCode(sidoCode).stream()
                .map(CounselorResponse::from)
                .collect(Collectors.toList());
    }
}