package com.aicc.silverlink.global.util;

import com.aicc.silverlink.domain.admin.entity.Admin;
import com.aicc.silverlink.domain.admin.repository.AdminRepository;
import com.aicc.silverlink.domain.counselor.entity.Counselor;
import com.aicc.silverlink.domain.counselor.repository.CounselorRepository;
import com.aicc.silverlink.domain.elderly.entity.Elderly;
import com.aicc.silverlink.domain.elderly.repository.ElderlyRepository;
import com.aicc.silverlink.domain.guardian.entity.Guardian;
import com.aicc.silverlink.domain.guardian.repository.GuardianRepository;
import com.aicc.silverlink.domain.system.entity.AdministrativeDivision;
import com.aicc.silverlink.domain.system.repository.AdministrativeDivisionRepository;
import com.aicc.silverlink.domain.user.entity.User;
import com.aicc.silverlink.domain.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class EntityFinder {

    private final UserRepository userRepository;
    private final ElderlyRepository elderlyRepository;
    private final CounselorRepository counselorRepository;
    private final GuardianRepository guardianRepository;
    private final AdminRepository adminRepository;
    private final AdministrativeDivisionRepository divisionRepository;

    public User getUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new IllegalArgumentException("USER_NOT_FOUND"));
    }

    public Elderly getElderly(Long elderlyId) {
        return elderlyRepository.findById(elderlyId)
                .orElseThrow(() -> new IllegalArgumentException("ELDERLY_NOT_FOUND"));
    }

    public Elderly getElderlyWithUser(Long elderlyId) {
        return elderlyRepository.findWithUserById(elderlyId)
                .orElseThrow(() -> new IllegalArgumentException("ELDERLY_NOT_FOUND"));
    }

    public Counselor getCounselor(Long counselorId) {
        return counselorRepository.findById(counselorId)
                .orElseThrow(() -> new IllegalArgumentException("COUNSELOR_NOT_FOUND"));
    }

    public Counselor getCounselorWithUser(Long counselorId) {
        return counselorRepository.findByIdWithUser(counselorId)
                .orElseThrow(() -> new IllegalArgumentException("COUNSELOR_NOT_FOUND"));
    }

    public Guardian getGuardian(Long guardianId) {
        return guardianRepository.findById(guardianId)
                .orElseThrow(() -> new IllegalArgumentException("GUARDIAN_NOT_FOUND"));
    }

    public Guardian getGuardianWithUser(Long guardianId) {
        return guardianRepository.findByIdWithUser(guardianId)
                .orElseThrow(() -> new IllegalArgumentException("GUARDIAN_NOT_FOUND"));
    }

    public Admin getAdmin(Long adminUserId) {
        return adminRepository.findByIdWithUser(adminUserId)
                .orElseThrow(() -> new IllegalArgumentException("ADMIN_NOT_FOUND"));
    }

    public AdministrativeDivision getDivision(Long admCode) {
        return divisionRepository.findById(admCode)
                .orElseThrow(() -> new IllegalArgumentException(
                        "존재하지 않는 행정구역 코드입니다: " + admCode));
    }
}
