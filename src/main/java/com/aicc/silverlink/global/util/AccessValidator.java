package com.aicc.silverlink.global.util;

import com.aicc.silverlink.domain.assignment.entity.AssignmentStatus;
import com.aicc.silverlink.domain.assignment.repository.AssignmentRepository;
import com.aicc.silverlink.domain.guardian.repository.GuardianElderlyRepository;
import com.aicc.silverlink.domain.user.entity.Role;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.domain.user.repository.UserRepository;
import com.aicc.silverlink.global.exception.BusinessException;
import com.aicc.silverlink.global.exception.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class AccessValidator {

    private final AssignmentRepository assignmentRepository;
    private final GuardianElderlyRepository guardianElderlyRepository;
    private final UserRepository userRepository;

    public void validateCounselorAssignment(Long counselorId, Long elderlyId) {
        boolean isAssigned = assignmentRepository.existsByCounselorIdAndElderlyIdAndStatusActive(
                counselorId, elderlyId);
        if (!isAssigned) {
            log.warn("Access Denied: Counselor {} tried to access unassigned Elderly {}", counselorId, elderlyId);
            throw new BusinessException(ErrorCode.NOT_ASSIGNED_ELDERLY);
        }
    }

    public void validateCounselorAssignmentLegacy(Long counselorId, Long elderlyId) {
        boolean isAssigned = assignmentRepository.existsByCounselor_IdAndElderly_IdAndStatus(
                counselorId, elderlyId, AssignmentStatus.ACTIVE);
        if (!isAssigned) {
            log.warn("Access Denied: Counselor {} tried to access unassigned Elderly {}", counselorId, elderlyId);
            throw new IllegalArgumentException("본인이 담당하는 어르신의 보호자 정보만 조회할 수 있습니다.");
        }
    }

    public void validateGuardianElderlyRelation(Long guardianId, Long elderlyId) {
        boolean hasRelation = guardianElderlyRepository.existsByGuardianIdAndElderlyId(guardianId, elderlyId);
        if (!hasRelation) {
            throw new BusinessException(ErrorCode.NOT_RELATED_ELDERLY);
        }
    }

    public void validateAdminRole(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("USER_NOT_FOUND"));
        if (user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("ADMIN_ONLY");
        }
    }
}
