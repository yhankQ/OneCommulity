package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.OwnerProfileResponse;
import com.onecommunity.property.controller.dto.OwnerProfileUpdateRequest;
import com.onecommunity.property.domain.entity.OwnerFeedbackEntity;
import com.onecommunity.property.domain.entity.ParkingSpaceEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.entity.VehicleEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.repository.AlertEventRepository;
import com.onecommunity.property.repository.EvidenceExportRepository;
import com.onecommunity.property.repository.ImMessageReadRepository;
import com.onecommunity.property.repository.ImMessageRepository;
import com.onecommunity.property.repository.ImSessionRepository;
import com.onecommunity.property.repository.MessageReminderRepository;
import com.onecommunity.property.repository.OwnerFeedbackProgressRepository;
import com.onecommunity.property.repository.OwnerFeedbackRepository;
import com.onecommunity.property.repository.ParkingFeeOrderRepository;
import com.onecommunity.property.repository.ParkingRecordRepository;
import com.onecommunity.property.repository.ParkingReservationRepository;
import com.onecommunity.property.repository.ParkingSpaceRepository;
import com.onecommunity.property.repository.SupervisionTaskRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.VehicleAlertRepository;
import com.onecommunity.property.repository.VehicleRepository;
import com.onecommunity.property.repository.WorkOrderAppealRepository;
import com.onecommunity.property.repository.WorkOrderAssignmentRepository;
import com.onecommunity.property.repository.WorkOrderAttachmentRepository;
import com.onecommunity.property.repository.WorkOrderEvalTagRelRepository;
import com.onecommunity.property.repository.WorkOrderEvaluationRepository;
import com.onecommunity.property.repository.WorkOrderProcessLogRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OwnerProfileService {

    private static final String OWNER_ROLE = "OWNER";

    private final UserRepository userRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderAssignmentRepository workOrderAssignmentRepository;
    private final WorkOrderProcessLogRepository workOrderProcessLogRepository;
    private final WorkOrderEvaluationRepository workOrderEvaluationRepository;
    private final WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository;
    private final WorkOrderAppealRepository workOrderAppealRepository;
    private final WorkOrderAttachmentRepository workOrderAttachmentRepository;
    private final SupervisionTaskRepository supervisionTaskRepository;
    private final AlertEventRepository alertEventRepository;
    private final EvidenceExportRepository evidenceExportRepository;
    private final ImSessionRepository imSessionRepository;
    private final ImMessageRepository imMessageRepository;
    private final ImMessageReadRepository imMessageReadRepository;
    private final OwnerFeedbackRepository ownerFeedbackRepository;
    private final OwnerFeedbackProgressRepository ownerFeedbackProgressRepository;
    private final VehicleAlertRepository vehicleAlertRepository;
    private final ParkingRecordRepository parkingRecordRepository;
    private final ParkingReservationRepository parkingReservationRepository;
    private final ParkingFeeOrderRepository parkingFeeOrderRepository;
    private final ParkingSpaceRepository parkingSpaceRepository;
    private final VehicleRepository vehicleRepository;
    private final MessageReminderRepository messageReminderRepository;

    public OwnerProfileService(
        UserRepository userRepository,
        WorkOrderRepository workOrderRepository,
        WorkOrderAssignmentRepository workOrderAssignmentRepository,
        WorkOrderProcessLogRepository workOrderProcessLogRepository,
        WorkOrderEvaluationRepository workOrderEvaluationRepository,
        WorkOrderEvalTagRelRepository workOrderEvalTagRelRepository,
        WorkOrderAppealRepository workOrderAppealRepository,
        WorkOrderAttachmentRepository workOrderAttachmentRepository,
        SupervisionTaskRepository supervisionTaskRepository,
        AlertEventRepository alertEventRepository,
        EvidenceExportRepository evidenceExportRepository,
        ImSessionRepository imSessionRepository,
        ImMessageRepository imMessageRepository,
        ImMessageReadRepository imMessageReadRepository,
        OwnerFeedbackRepository ownerFeedbackRepository,
        OwnerFeedbackProgressRepository ownerFeedbackProgressRepository,
        VehicleAlertRepository vehicleAlertRepository,
        ParkingRecordRepository parkingRecordRepository,
        ParkingReservationRepository parkingReservationRepository,
        ParkingFeeOrderRepository parkingFeeOrderRepository,
        ParkingSpaceRepository parkingSpaceRepository,
        VehicleRepository vehicleRepository,
        MessageReminderRepository messageReminderRepository
    ) {
        this.userRepository = userRepository;
        this.workOrderRepository = workOrderRepository;
        this.workOrderAssignmentRepository = workOrderAssignmentRepository;
        this.workOrderProcessLogRepository = workOrderProcessLogRepository;
        this.workOrderEvaluationRepository = workOrderEvaluationRepository;
        this.workOrderEvalTagRelRepository = workOrderEvalTagRelRepository;
        this.workOrderAppealRepository = workOrderAppealRepository;
        this.workOrderAttachmentRepository = workOrderAttachmentRepository;
        this.supervisionTaskRepository = supervisionTaskRepository;
        this.alertEventRepository = alertEventRepository;
        this.evidenceExportRepository = evidenceExportRepository;
        this.imSessionRepository = imSessionRepository;
        this.imMessageRepository = imMessageRepository;
        this.imMessageReadRepository = imMessageReadRepository;
        this.ownerFeedbackRepository = ownerFeedbackRepository;
        this.ownerFeedbackProgressRepository = ownerFeedbackProgressRepository;
        this.vehicleAlertRepository = vehicleAlertRepository;
        this.parkingRecordRepository = parkingRecordRepository;
        this.parkingReservationRepository = parkingReservationRepository;
        this.parkingFeeOrderRepository = parkingFeeOrderRepository;
        this.parkingSpaceRepository = parkingSpaceRepository;
        this.vehicleRepository = vehicleRepository;
        this.messageReminderRepository = messageReminderRepository;
    }

    public OwnerProfileResponse getProfile(Long ownerId) {
        return toResponse(requireOwner(ownerId));
    }

    @Transactional
    public OwnerProfileResponse updateProfile(OwnerProfileUpdateRequest request) {
        UserEntity owner = requireOwner(request.getOwnerId());
        if (!isBlank(request.getName())) {
            owner.setName(request.getName().trim());
        }
        if (request.getBuildings() != null) {
            owner.setBuildings(normalizeBuildings(request.getBuildings()));
        }
        owner = userRepository.save(owner);
        return toResponse(owner);
    }

    @Transactional
    public void cancelOwner(Long ownerId) {
        UserEntity owner = requireOwner(ownerId);
        Long userId = owner.getId();

        purgeOwnerWorkOrders(userId);
        purgeOwnerFeedback(userId);
        purgeOwnerParkingAndVehicleData(userId);
        messageReminderRepository.deleteByUserId(userId);

        owner.setDeleted(true);
        owner.setStatus("CANCELLED");
        owner.setWechatOpenId(null);
        owner.setPasswordHash(null);
        owner.setBuildings(null);
        owner.setDepartment(null);
        userRepository.save(owner);
    }

    private OwnerProfileResponse toResponse(UserEntity owner) {
        OwnerProfileResponse response = new OwnerProfileResponse();
        response.setUserId(owner.getId());
        response.setName(owner.getName());
        response.setMobile(owner.getMobile());
        response.setBuildings(owner.getBuildings());
        response.setBuilding(resolvePrimaryBuilding(owner.getBuildings()));
        return response;
    }

    private UserEntity requireOwner(Long ownerId) {
        UserEntity owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new BizException("OWNER_NOT_FOUND", "owner not found"));
        if (owner.isDeleted() || !OWNER_ROLE.equals(owner.getRole())) {
            throw new BizException("OWNER_NOT_FOUND", "owner not found");
        }
        return owner;
    }

    private String resolvePrimaryBuilding(String buildings) {
        if (isBlank(buildings)) {
            return "";
        }
        String[] parts = buildings.split("[,，、\\s]+");
        for (String part : parts) {
            if (!isBlank(part)) {
                return part.trim();
            }
        }
        return "";
    }

    private void purgeOwnerWorkOrders(Long ownerId) {
        List<WorkOrderEntity> workOrders = workOrderRepository.findByOwnerId(ownerId);
        if (workOrders.isEmpty()) {
            return;
        }

        for (WorkOrderEntity workOrder : workOrders) {
            Long workOrderId = workOrder.getId();
            workOrderEvaluationRepository.findByWorkOrderId(workOrderId).ifPresent(evaluation -> {
                workOrderEvalTagRelRepository.deleteByEvaluationId(evaluation.getId());
                workOrderEvaluationRepository.delete(evaluation);
            });
            workOrderAppealRepository.deleteByWorkOrderId(workOrderId);
            workOrderProcessLogRepository.deleteByWorkOrderId(workOrderId);
            workOrderAssignmentRepository.deleteByWorkOrderId(workOrderId);
            workOrderAttachmentRepository.deleteByWorkOrderId(workOrderId);
            supervisionTaskRepository.deleteBySourceWorkOrderId(workOrderId);
            alertEventRepository.deleteByWorkOrderId(workOrderId);
            evidenceExportRepository.deleteByWorkOrderId(workOrderId);

            imSessionRepository.findByWorkOrderId(workOrderId).ifPresent(session -> {
                imMessageReadRepository.deleteBySessionId(session.getId());
                imMessageRepository.deleteBySessionId(session.getId());
                imSessionRepository.delete(session);
            });
        }

        workOrderRepository.deleteAll(workOrders);
    }

    private void purgeOwnerFeedback(Long ownerId) {
        List<OwnerFeedbackEntity> feedbackRows = ownerFeedbackRepository.findByOwnerId(ownerId);
        if (!feedbackRows.isEmpty()) {
            List<Long> feedbackIds = feedbackRows.stream().map(OwnerFeedbackEntity::getId).toList();
            ownerFeedbackProgressRepository.deleteByFeedbackIdIn(feedbackIds);
            ownerFeedbackRepository.deleteAll(feedbackRows);
        }
    }

    private void purgeOwnerParkingAndVehicleData(Long ownerId) {
        List<VehicleEntity> vehicles = vehicleRepository.findByOwnerId(ownerId);
        Set<Long> vehicleIdSet = new HashSet<>();
        for (VehicleEntity vehicle : vehicles) {
            vehicleIdSet.add(vehicle.getId());
        }

        List<ParkingSpaceEntity> spaces = parkingSpaceRepository.findByOwnerId(ownerId);
        for (ParkingSpaceEntity space : spaces) {
            space.setOwnerId(null);
            if (space.getCurrentVehicleId() != null && vehicleIdSet.contains(space.getCurrentVehicleId())) {
                space.setCurrentVehicleId(null);
            }
            space.setStatus("VACANT");
            space.setExpireAt(null);
            space.setRemark(null);
        }
        if (!spaces.isEmpty()) {
            parkingSpaceRepository.saveAll(spaces);
        }

        vehicleAlertRepository.deleteByOwnerId(ownerId);
        parkingRecordRepository.deleteByOwnerId(ownerId);
        parkingReservationRepository.deleteByOwnerId(ownerId);
        parkingFeeOrderRepository.deleteByOwnerId(ownerId);
        vehicleRepository.deleteByOwnerId(ownerId);
    }

    private String normalizeBuildings(String buildings) {
        String value = buildings.trim();
        if (value.length() > 256) {
            throw new BizException("OWNER_BUILDINGS_TOO_LONG", "buildings length exceeds 256");
        }
        return value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
}
