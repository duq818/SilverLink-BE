package com.aicc.silverlink.domain.assignment.service;

import com.aicc.silverlink.domain.admin.entity.Admin;
import com.aicc.silverlink.domain.assignment.dto.AssignmentRequest;
import com.aicc.silverlink.domain.assignment.dto.AssignmentResponse;
import com.aicc.silverlink.domain.assignment.entity.Assignment;
import com.aicc.silverlink.domain.assignment.entity.AssignmentStatus;
import com.aicc.silverlink.domain.assignment.repository.AssignmentRepository;
import com.aicc.silverlink.domain.counselor.entity.Counselor;
import com.aicc.silverlink.domain.elderly.entity.Elderly;
import com.aicc.silverlink.domain.audit.service.AuditLogService;
import com.aicc.silverlink.domain.notification.service.NotificationService;
import com.aicc.silverlink.global.util.EntityFinder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@Slf4j
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AssignmentService {

        private final AssignmentRepository assignmentRepository;
        private final EntityFinder entityFinder;

        private final AuditLogService auditLogService;
        private final NotificationService notificationService;

        @Transactional
        public AssignmentResponse assignCounselor(AssignmentRequest request, Long adminUserId) {
                Counselor counselor = entityFinder.getCounselor(request.getCounselorId());
                Elderly elderly = entityFinder.getElderly(request.getElderlyId());
                Admin admin = entityFinder.getAdmin(adminUserId);

                if (assignmentRepository.existsByElderly_IdAndStatus(elderly.getId(), AssignmentStatus.ACTIVE)) {
                        throw new IllegalArgumentException("해당 어르신은 이미 담당 상담사가 배정되었습니다.");
                }

                // 1. 배정 실행 및 저장
                Assignment assignment = Assignment.create(counselor, elderly, admin);
                Assignment savedAssignment = assignmentRepository.save(assignment);

                log.info("배정 완료 : 상답사({}) -> 어르신({}) by 관리자({})",
                                counselor.getId(), elderly.getId(), admin.getUserId());

                // 2. 감사 로그 기록 (Upstream 기능)
                auditLogService.recordLog(
                                admin.getUser().getId(),
                                "ASSIGN_ELDERLY",
                                "Assignment",
                                savedAssignment.getId(),
                                "API",
                                "Counselor: " + counselor.getUser().getName() + ", Elderly: "
                                                + elderly.getUser().getName());

                // 3. 상담사에게 배정 알림 발송 (Stash 기능)
                notificationService.createAssignmentNotification(
                                counselor.getUser().getId(),
                                savedAssignment.getId(),
                                elderly.getUser().getName());

                return AssignmentResponse.from(savedAssignment);
        }

        @Transactional
        public void unassignCounselor(Long counselorId, Long elderlyId, Long adminUserId) {
                Assignment assignment = assignmentRepository.findByCounselorAndElderlyAndStatus(
                                counselorId, elderlyId, AssignmentStatus.ACTIVE)
                                .orElseThrow(() -> new IllegalArgumentException("현재 활성화된 배정 정보가 없습니다."));

                assignment.endAssignment();
                log.info("배정 해제: 상담사({}) - 어르신({})", counselorId, elderlyId);

                // 감사 로그 기록
                auditLogService.recordLog(
                                adminUserId,
                                "UNASSIGN_ELDERLY",
                                "Assignment",
                                assignment.getId(),
                                "API",
                                "Unassigned Counselor: " + counselorId + ", from Elderly: " + elderlyId);
        }

        public List<AssignmentResponse> getAssignmentsByCounselor(Long counselorId) {
                return assignmentRepository.findAllActiveByCounselorId(counselorId).stream()
                                .map(AssignmentResponse::from)
                                .collect(Collectors.toList());
        }

        public AssignmentResponse getAssignmentByElderly(Long elderlyId) {
                Assignment assignment = assignmentRepository.findActiveByElderlyId(elderlyId)
                                .orElseThrow(() -> new IllegalArgumentException("현재 담당 상담사가 없습니다."));
                return AssignmentResponse.from(assignment);
        }

        public AssignmentResponse getAssignmentByElderlyOrNull(Long elderlyId) {
                return assignmentRepository.findActiveByElderlyId(elderlyId)
                                .map(AssignmentResponse::from)
                                .orElse(null);
        }
}