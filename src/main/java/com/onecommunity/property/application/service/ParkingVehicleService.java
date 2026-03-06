package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.ParkingFeeOrderEntity;
import com.onecommunity.property.domain.entity.ParkingFeeRuleEntity;
import com.onecommunity.property.domain.entity.ParkingRecordEntity;
import com.onecommunity.property.domain.entity.ParkingReservationEntity;
import com.onecommunity.property.domain.entity.ParkingSpaceEntity;
import com.onecommunity.property.domain.entity.ParkingDiscountCampaignEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.entity.VehicleAlertEntity;
import com.onecommunity.property.domain.entity.VehicleEntity;
import com.onecommunity.property.repository.ParkingFeeOrderRepository;
import com.onecommunity.property.repository.ParkingFeeRuleRepository;
import com.onecommunity.property.repository.ParkingRecordRepository;
import com.onecommunity.property.repository.ParkingReservationRepository;
import com.onecommunity.property.repository.ParkingSpaceRepository;
import com.onecommunity.property.repository.ParkingDiscountCampaignRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.VehicleAlertRepository;
import com.onecommunity.property.repository.VehicleBlacklistRepository;
import com.onecommunity.property.repository.VehicleRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class ParkingVehicleService {

    private final VehicleRepository vehicleRepository;
    private final ParkingSpaceRepository parkingSpaceRepository;
    private final ParkingReservationRepository parkingReservationRepository;
    private final ParkingRecordRepository parkingRecordRepository;
    private final ParkingFeeOrderRepository parkingFeeOrderRepository;
    private final ParkingFeeRuleRepository parkingFeeRuleRepository;
    private final ParkingDiscountCampaignRepository parkingDiscountCampaignRepository;
    private final VehicleAlertRepository vehicleAlertRepository;
    private final VehicleBlacklistRepository vehicleBlacklistRepository;
    private final UserRepository userRepository;
    private final ReminderService reminderService;

    public ParkingVehicleService(
        VehicleRepository vehicleRepository,
        ParkingSpaceRepository parkingSpaceRepository,
        ParkingReservationRepository parkingReservationRepository,
        ParkingRecordRepository parkingRecordRepository,
        ParkingFeeOrderRepository parkingFeeOrderRepository,
        ParkingFeeRuleRepository parkingFeeRuleRepository,
        ParkingDiscountCampaignRepository parkingDiscountCampaignRepository,
        VehicleAlertRepository vehicleAlertRepository,
        VehicleBlacklistRepository vehicleBlacklistRepository,
        UserRepository userRepository,
        ReminderService reminderService
    ) {
        this.vehicleRepository = vehicleRepository;
        this.parkingSpaceRepository = parkingSpaceRepository;
        this.parkingReservationRepository = parkingReservationRepository;
        this.parkingRecordRepository = parkingRecordRepository;
        this.parkingFeeOrderRepository = parkingFeeOrderRepository;
        this.parkingFeeRuleRepository = parkingFeeRuleRepository;
        this.parkingDiscountCampaignRepository = parkingDiscountCampaignRepository;
        this.vehicleAlertRepository = vehicleAlertRepository;
        this.vehicleBlacklistRepository = vehicleBlacklistRepository;
        this.userRepository = userRepository;
        this.reminderService = reminderService;
    }

    public String uploadVehiclePhoto(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("VEHICLE_PHOTO_REQUIRED", "车辆照片不能为空");
        }
        String originalName = file.getOriginalFilename() == null ? "vehicle.jpg" : file.getOriginalFilename();
        String ext = "";
        int dot = originalName.lastIndexOf('.');
        if (dot >= 0 && dot < originalName.length() - 1) {
            ext = originalName.substring(dot);
        }
        String savedName = "veh_" + UUID.randomUUID().toString().replace("-", "") + ext;
        Path uploadDir = Paths.get(System.getProperty("user.dir"), "uploads", "vehicles");
        try {
            Files.createDirectories(uploadDir);
            Files.copy(file.getInputStream(), uploadDir.resolve(savedName), StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new BizException("VEHICLE_PHOTO_UPLOAD_FAILED", "车辆照片上传失败");
        }
        return "/uploads/vehicles/" + savedName;
    }

    @Transactional
    public VehicleEntity ownerRegisterVehicle(Long ownerId, String plateNo, String brand, String model, String color, String houseNo, String photoUrl) {
        if (ownerId == null || ownerId <= 0 || plateNo == null || plateNo.isBlank()) {
            throw new BizException("VEHICLE_REGISTER_INVALID", "\u4e1a\u4e3b\u548c\u8f66\u724c\u53f7\u4e0d\u80fd\u4e3a\u7a7a");
        }
        if (photoUrl == null || photoUrl.isBlank()) {
            throw new BizException("VEHICLE_PHOTO_REQUIRED", "\u8f66\u8f86\u7167\u7247\u4e0d\u80fd\u4e3a\u7a7a");
        }
        String normalizedPlate = plateNo.trim().toUpperCase();
        vehicleRepository.findByPlateNoAndDeletedFalse(normalizedPlate).ifPresent(existing -> {
            throw new BizException("VEHICLE_PLATE_EXISTS", "该车牌已存在");
        });
        VehicleEntity vehicle = new VehicleEntity();
        vehicle.setOwnerId(ownerId);
        vehicle.setPlateNo(normalizedPlate);
        vehicle.setPlateType(detectPlateType(normalizedPlate));
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setHouseNo(houseNo);
        vehicle.setPhotoUrl(photoUrl.trim());
        vehicle.setStatus("PENDING");
        return vehicleRepository.save(vehicle);
    }

    public List<VehicleEntity> ownerListVehicles(Long ownerId) {
        return vehicleRepository.findByOwnerIdAndDeletedFalseOrderByCreatedAtDesc(ownerId);
    }

    @Transactional
    public VehicleEntity ownerUpdateVehicle(Long ownerId, Long vehicleId, String brand, String model, String color, String houseNo, String photoUrl) {
        VehicleEntity vehicle = requireOwnerVehicle(ownerId, vehicleId);
        if ("APPROVED".equals(vehicle.getStatus())) {
            vehicle.setStatus("PENDING");
            vehicle.setAuditRemark("车辆信息已修改，请重新审核");
        }
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setHouseNo(houseNo);
        if (photoUrl != null && !photoUrl.isBlank()) {
            vehicle.setPhotoUrl(photoUrl.trim());
        }
        vehicle.setUpdatedAt(Instant.now());
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public void ownerDeleteVehicle(Long ownerId, Long vehicleId) {
        VehicleEntity vehicle = requireOwnerVehicle(ownerId, vehicleId);
        if (vehicle.getBoundSpaceId() != null) {
            throw new BizException("VEHICLE_DELETE_FORBIDDEN", "\u5df2\u7ed1\u5b9a\u8f66\u4f4d\u7684\u8f66\u8f86\u4e0d\u80fd\u5220\u9664\uff0c\u8bf7\u5148\u89e3\u7ed1");
        }
        vehicle.setDeleted(true);
        vehicle.setUpdatedAt(Instant.now());
        vehicleRepository.save(vehicle);
    }

    @Transactional
    public VehicleEntity ownerUnbindVehicle(Long ownerId, Long vehicleId) {
        VehicleEntity vehicle = requireOwnerVehicle(ownerId, vehicleId);
        if (vehicle.getBoundSpaceId() != null) {
            ParkingSpaceEntity space = parkingSpaceRepository.findById(vehicle.getBoundSpaceId()).orElse(null);
            if (space != null) {
                space.setOwnerId(null);
                space.setCurrentVehicleId(null);
                space.setStatus("VACANT");
                space.setExpireAt(null);
                parkingSpaceRepository.save(space);
            }
        }
        vehicle.setBoundSpaceId(null);
        vehicle.setUpdatedAt(Instant.now());
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public ParkingReservationEntity ownerReserveSpace(Long ownerId, Long vehicleId, String plateNo, Long spaceId, Instant startAt, Instant endAt, String note) {
        if (ownerId == null || startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BizException("PARKING_RESERVE_INVALID", "\u9884\u7ea6\u53c2\u6570\u4e0d\u5408\u6cd5");
        }
        if (spaceId != null) {
            boolean conflict = parkingReservationRepository.existsBySpaceIdAndStatusInAndReserveStartAtLessThanEqualAndReserveEndAtGreaterThanEqual(
                spaceId, List.of("PENDING", "APPROVED"), endAt, startAt);
            if (conflict) {
                throw new BizException("PARKING_RESERVE_CONFLICT", "\u8be5\u65f6\u6bb5\u8f66\u4f4d\u5df2\u88ab\u9884\u7ea6");
            }
        }
        ParkingReservationEntity reservation = new ParkingReservationEntity();
        reservation.setOwnerId(ownerId);
        reservation.setVehicleId(vehicleId);
        reservation.setPlateNo(plateNo == null ? null : plateNo.trim().toUpperCase());
        reservation.setSpaceId(spaceId);
        reservation.setReserveStartAt(startAt);
        reservation.setReserveEndAt(endAt);
        reservation.setStatus("PENDING");
        reservation.setNoteText(note);
        return parkingReservationRepository.save(reservation);
    }

    @Transactional
    public ParkingReservationEntity ownerRegisterVisitorVehicle(Long ownerId, String plateNo, Long spaceId,
        Instant startAt, Instant endAt, String note) {
        if (plateNo == null || plateNo.isBlank()) {
            throw new BizException("VISITOR_PLATE_REQUIRED", "\u8bbf\u5ba2\u8f66\u724c\u53f7\u4e0d\u80fd\u4e3a\u7a7a");
        }
        return ownerReserveSpace(ownerId, null, plateNo.trim().toUpperCase(), spaceId, startAt, endAt, note);
    }

    public List<ParkingRecordEntity> ownerParkingRecords(Long ownerId) {
        return parkingRecordRepository.findByOwnerIdOrderByEntryAtDesc(ownerId);
    }

    public List<ParkingReservationEntity> ownerVisitorRecords(Long ownerId) {
        return parkingReservationRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    public List<ParkingFeeOrderEntity> ownerFeeOrders(Long ownerId) {
        return parkingFeeOrderRepository.findByOwnerIdOrderByCreatedAtDesc(ownerId);
    }

    public List<Map<String, Object>> ownerListSpaces(Long ownerId) {
        if (ownerId == null || ownerId <= 0) {
            throw new BizException("OWNER_REQUIRED", "业主ID不能为空");
        }
        return parkingSpaceRepository.findByOwnerId(ownerId).stream()
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .map(this::toSpaceView)
            .toList();
    }

    public PagedResponse<Map<String, Object>> adminListReservations(String plateNo, String status, int page, int size) {
        Specification<ParkingReservationEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (plateNo != null && !plateNo.isBlank()) {
                predicates.add(cb.like(cb.upper(root.get("plateNo")), "%" + plateNo.trim().toUpperCase() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = parkingReservationRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        List<Map<String, Object>> content = result.getContent().stream().map(this::toReservationRow).toList();
        return PagedResponse.of(content, safePage, safeSize, result.getTotalElements());
    }

    @Transactional
    public ParkingReservationEntity adminReviewReservation(Long reservationId, String status, String remark) {
        ParkingReservationEntity reservation = parkingReservationRepository.findById(reservationId)
            .orElseThrow(() -> new BizException("PARKING_RESERVATION_NOT_FOUND", "访客登记记录不存在"));
        if (!"PENDING".equalsIgnoreCase(reservation.getStatus())) {
            throw new BizException("PARKING_RESERVATION_STATUS_INVALID", "仅待处理记录可审核");
        }
        String next = status == null ? "REJECTED" : status.trim().toUpperCase();
        if (!List.of("APPROVED", "REJECTED").contains(next)) {
            throw new BizException("PARKING_RESERVATION_REVIEW_INVALID", "审核状态仅支持 APPROVED 或 REJECTED");
        }
        reservation.setStatus(next);
        if (remark != null && !remark.isBlank()) {
            reservation.setNoteText(remark.trim());
        }
        reservation.setUpdatedAt(Instant.now());
        return parkingReservationRepository.save(reservation);
    }

    @Transactional
    public ParkingFeeOrderEntity ownerPayFeeOrder(Long ownerId, Long orderId) {
        ParkingFeeOrderEntity order = parkingFeeOrderRepository.findByIdAndOwnerId(orderId, ownerId)
            .orElseThrow(() -> new BizException("PARKING_FEE_ORDER_NOT_FOUND", "费用单不存在"));
        if ("PAID".equals(order.getStatus())) {
            return order;
        }
        order.setStatus("PAID");
        order.setPaidAt(Instant.now());
        order.setUpdatedAt(Instant.now());
        return parkingFeeOrderRepository.save(order);
    }

    public PagedResponse<VehicleEntity> adminListVehicles(String plateNo, String houseNo, String ownerName, String ownerMobile, String status, int page, int size) {
        Specification<VehicleEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            if (plateNo != null && !plateNo.isBlank()) {
                predicates.add(cb.like(cb.upper(root.get("plateNo")), "%" + plateNo.trim().toUpperCase() + "%"));
            }
            if (houseNo != null && !houseNo.isBlank()) {
                predicates.add(cb.like(root.get("houseNo"), "%" + houseNo.trim() + "%"));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (ownerName != null && !ownerName.isBlank()) {
                List<Long> ownerIds = userRepository.findAll().stream()
                    .filter(user -> user.getName() != null && user.getName().contains(ownerName.trim()))
                    .map(UserEntity::getId)
                    .toList();
                if (ownerIds.isEmpty()) {
                    predicates.add(cb.equal(root.get("ownerId"), -1L));
                } else {
                    predicates.add(root.get("ownerId").in(ownerIds));
                }
            }
            if (ownerMobile != null && !ownerMobile.isBlank()) {
                List<Long> ownerIds = userRepository.findAll().stream()
                    .filter(user -> user.getMobile() != null && user.getMobile().contains(ownerMobile.trim()))
                    .map(UserEntity::getId)
                    .toList();
                if (ownerIds.isEmpty()) {
                    predicates.add(cb.equal(root.get("ownerId"), -1L));
                } else {
                    predicates.add(root.get("ownerId").in(ownerIds));
                }
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        var result = vehicleRepository.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.of(result.getContent(), page, size, result.getTotalElements());
    }

    public Map<String, Object> adminGetVehicleDetail(Long vehicleId) {
        return vehicleDetailView(requireVehicle(vehicleId));
    }

    @Transactional
    public VehicleEntity adminAuditVehicle(Long vehicleId, String status, String remark, String operatorRole) {
        ensureSuperAdmin(operatorRole);
        VehicleEntity vehicle = requireVehicle(vehicleId);
        String next = status == null ? "REJECTED" : status.trim().toUpperCase();
        if (!List.of("APPROVED", "REJECTED", "PENDING_MATERIAL").contains(next)) {
            throw new BizException("VEHICLE_AUDIT_STATUS_INVALID", "\u5ba1\u6838\u72b6\u6001\u4ec5\u652f\u6301 APPROVED/REJECTED/PENDING_MATERIAL");
        }
        vehicle.setStatus(next);
        vehicle.setAuditRemark(remark);
        vehicle.setUpdatedAt(Instant.now());
        VehicleEntity saved = vehicleRepository.save(vehicle);
        reminderService.create(
            saved.getOwnerId(),
            "VEHICLE_AUDIT",
            "\u8f66\u8f86\u5ba1\u6838\u7ed3\u679c\u901a\u77e5",
            "\u8f66\u724c " + saved.getPlateNo() + " \u5ba1\u6838\u7ed3\u679c\uff1a"
                + ("APPROVED".equals(next) ? "\u901a\u8fc7" : ("PENDING_MATERIAL".equals(next) ? "\u5f85\u8865\u5145\u6750\u6599" : "\u9a73\u56de")),
            "VEHICLE",
            saved.getId()
        );
        return saved;
    }

    @Transactional
    public VehicleEntity adminCreateVehicle(Long ownerId, String plateNo, String brand, String model, String color, String houseNo, String photoUrl) {
        if (ownerId == null || ownerId <= 0) {
            throw new BizException("OWNER_REQUIRED", "ownerId is required");
        }
        UserEntity owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new BizException("OWNER_NOT_FOUND", "owner not found"));
        if (!"OWNER".equalsIgnoreCase(owner.getRole())) {
            throw new BizException("OWNER_INVALID", "target user is not owner");
        }
        if (plateNo == null || plateNo.isBlank()) {
            throw new BizException("VEHICLE_PLATE_REQUIRED", "plateNo is required");
        }
        String normalizedPlate = plateNo.trim().toUpperCase();
        vehicleRepository.findByPlateNoAndDeletedFalse(normalizedPlate).ifPresent(existing -> {
            throw new BizException("VEHICLE_PLATE_EXISTS", "plate already exists");
        });
        VehicleEntity vehicle = new VehicleEntity();
        vehicle.setOwnerId(ownerId);
        vehicle.setPlateNo(normalizedPlate);
        vehicle.setPlateType(detectPlateType(normalizedPlate));
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setHouseNo(houseNo);
        if (photoUrl != null && !photoUrl.isBlank()) {
            vehicle.setPhotoUrl(photoUrl.trim());
        }
        vehicle.setStatus("APPROVED");
        vehicle.setAuditRemark("created-by-admin");
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public VehicleEntity adminUpdateVehicle(Long vehicleId, String brand, String model, String color, String houseNo, String photoUrl) {
        VehicleEntity vehicle = requireVehicle(vehicleId);
        vehicle.setBrand(brand);
        vehicle.setModel(model);
        vehicle.setColor(color);
        vehicle.setHouseNo(houseNo);
        if (photoUrl != null && !photoUrl.isBlank()) {
            vehicle.setPhotoUrl(photoUrl.trim());
        }
        vehicle.setUpdatedAt(Instant.now());
        return vehicleRepository.save(vehicle);
    }

    @Transactional
    public void adminDeleteVehicle(Long vehicleId) {
        VehicleEntity vehicle = requireVehicle(vehicleId);
        vehicle.setDeleted(true);
        vehicle.setUpdatedAt(Instant.now());
        vehicleRepository.save(vehicle);
    }

    public PagedResponse<ParkingSpaceEntity> adminListSpaces(String status, String type, String keyword, int page, int size) {
        Specification<ParkingSpaceEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(root.get("spaceType"), type.trim().toUpperCase()));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(
                    cb.like(root.get("spaceCode"), like),
                    cb.like(root.get("areaName"), like),
                    cb.like(root.get("areaBuilding"), like),
                    cb.like(root.get("areaFloor"), like),
                    cb.like(root.get("areaZone"), like)
                ));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        var result = parkingSpaceRepository.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "spaceCode")));
        return PagedResponse.of(result.getContent(), page, size, result.getTotalElements());
    }

    @Transactional
    public ParkingSpaceEntity adminSaveSpace(Long id, String code, String area, String areaBuilding, String areaFloor, String areaZone, String type, String status, String remark) {
        if (code == null || code.isBlank()) {
            throw new BizException("PARKING_SPACE_CODE_REQUIRED", "车位编码不能为空");
        }
        ParkingSpaceEntity space = id == null
            ? new ParkingSpaceEntity()
            : parkingSpaceRepository.findById(id).orElseThrow(() -> new BizException("PARKING_SPACE_NOT_FOUND", "车位不存在"));
        if (id == null && parkingSpaceRepository.findBySpaceCode(code.trim().toUpperCase()).isPresent()) {
            throw new BizException("PARKING_SPACE_EXISTS", "\u8f66\u4f4d\u7f16\u53f7\u5df2\u5b58\u5728");
        }
        space.setSpaceCode(code.trim().toUpperCase());
        space.setAreaName(area);
        space.setAreaBuilding(areaBuilding);
        space.setAreaFloor(areaFloor);
        space.setAreaZone(areaZone);
        if (type != null && !type.isBlank()) {
            space.setSpaceType(type.trim().toUpperCase());
        }
        if (status != null && !status.isBlank()) {
            space.setStatus(status.trim().toUpperCase());
        }
        space.setRemark(remark);
        return parkingSpaceRepository.save(space);
    }

    @Transactional
    public void adminDeleteSpace(Long spaceId) {
        ParkingSpaceEntity space = parkingSpaceRepository.findById(spaceId)
            .orElseThrow(() -> new BizException("PARKING_SPACE_NOT_FOUND", "车位不存在"));
        if ("OCCUPIED".equals(space.getStatus())) {
            throw new BizException("PARKING_SPACE_DELETE_FORBIDDEN", "车位已占用，不能删除");
        }
        parkingSpaceRepository.delete(space);
    }

    @Transactional
    public ParkingSpaceEntity adminAssignSpace(Long spaceId, Long ownerId, Long vehicleId, Instant expireAt) {
        ParkingSpaceEntity space = parkingSpaceRepository.findById(spaceId)
            .orElseThrow(() -> new BizException("PARKING_SPACE_NOT_FOUND", "车位不存在"));
        if (ownerId == null || ownerId <= 0) {
            throw new BizException("OWNER_REQUIRED", "业主ID不能为空");
        }

        UserEntity owner = userRepository.findById(ownerId)
            .orElseThrow(() -> new BizException("OWNER_NOT_FOUND", "业主不存在"));
        if (!"OWNER".equalsIgnoreCase(owner.getRole())) {
            throw new BizException("OWNER_INVALID", "当前用户不是业主");
        }

        if (space.getCurrentVehicleId() != null && (vehicleId == null || !space.getCurrentVehicleId().equals(vehicleId))) {
            vehicleRepository.findByIdAndDeletedFalse(space.getCurrentVehicleId()).ifPresent(oldVehicle -> {
                oldVehicle.setBoundSpaceId(null);
                vehicleRepository.save(oldVehicle);
            });
        }

        VehicleEntity vehicle = null;
        if (vehicleId != null && vehicleId > 0) {
            vehicle = requireVehicle(vehicleId);
            if (!ownerId.equals(vehicle.getOwnerId())) {
                throw new BizException("SPACE_ASSIGN_OWNER_MISMATCH", "车辆与业主不匹配");
            }
            if (!"APPROVED".equals(vehicle.getStatus())) {
                throw new BizException("VEHICLE_NOT_APPROVED", "\u8f66\u8f86\u672a\u901a\u8fc7\u5ba1\u6838\uff0c\u4e0d\u80fd\u5206\u914d\u8f66\u4f4d");
            }
            if (vehicle.getBoundSpaceId() != null && !spaceId.equals(vehicle.getBoundSpaceId())) {
                parkingSpaceRepository.findById(vehicle.getBoundSpaceId()).ifPresent(oldSpace -> {
                    oldSpace.setCurrentVehicleId(null);
                    oldSpace.setOwnerId(null);
                    oldSpace.setExpireAt(null);
                    oldSpace.setStatus("VACANT");
                    parkingSpaceRepository.save(oldSpace);
                });
            }
        }

        space.setOwnerId(ownerId);
        space.setCurrentVehicleId(vehicle == null ? null : vehicle.getId());
        space.setExpireAt(expireAt);
        space.setStatus("OCCUPIED");
        ParkingSpaceEntity saved = parkingSpaceRepository.save(space);
        if (vehicle != null) {
            vehicle.setBoundSpaceId(saved.getId());
            vehicleRepository.save(vehicle);
        }
        reminderService.create(
            ownerId,
            "SPACE_ASSIGN",
            "车位分配通知",
            vehicle == null
                ? ("您已分配车位：" + saved.getSpaceCode())
                : ("您的车辆 " + vehicle.getPlateNo() + " 已分配车位：" + saved.getSpaceCode()),
            "PARKING_SPACE",
            saved.getId()
        );
        return saved;
    }

    private void ensureSuperAdmin(String operatorRole) {
        if (operatorRole == null || !"ADMIN".equalsIgnoreCase(operatorRole.trim())) {
            throw new BizException("ROLE_NOT_ALLOWED", "only super admin can audit vehicles");
        }
    }

    @Transactional
    public ParkingSpaceEntity adminUnbindSpace(Long spaceId) {
        ParkingSpaceEntity space = parkingSpaceRepository.findById(spaceId)
            .orElseThrow(() -> new BizException("PARKING_SPACE_NOT_FOUND", "车位不存在"));
        if (space.getCurrentVehicleId() != null) {
            vehicleRepository.findByIdAndDeletedFalse(space.getCurrentVehicleId()).ifPresent(vehicle -> {
                vehicle.setBoundSpaceId(null);
                vehicleRepository.save(vehicle);
            });
        }
        space.setOwnerId(null);
        space.setCurrentVehicleId(null);
        space.setExpireAt(null);
        space.setStatus("VACANT");
        return parkingSpaceRepository.save(space);
    }

    public Map<String, Object> adminVehicleStats() {
        long total = vehicleRepository.count((root, query, cb) -> cb.isFalse(root.get("deleted")));
        long pending = vehicleRepository.count((root, query, cb) -> cb.and(cb.isFalse(root.get("deleted")), cb.equal(root.get("status"), "PENDING")));
        long approved = vehicleRepository.count((root, query, cb) -> cb.and(cb.isFalse(root.get("deleted")), cb.equal(root.get("status"), "APPROVED")));
        long alertOpen = vehicleAlertRepository.countByStatus("OPEN");
        return Map.of(
            "totalVehicles", total,
            "pendingVehicles", pending,
            "approvedVehicles", approved,
            "openAlerts", alertOpen
        );
    }

    public Map<String, Object> adminParkingStats() {
        long total = parkingSpaceRepository.count();
        long vacant = parkingSpaceRepository.countByStatus("VACANT");
        long occupied = parkingSpaceRepository.countByStatus("OCCUPIED");
        long reserved = parkingSpaceRepository.countByStatus("RESERVED");
        return Map.of(
            "totalSpaces", total,
            "vacantSpaces", vacant,
            "occupiedSpaces", occupied,
            "reservedSpaces", reserved
        );
    }

    public PagedResponse<VehicleAlertEntity> adminListAlerts(String type, String status, int page, int size) {
        Specification<VehicleAlertEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (type != null && !type.isBlank()) {
                predicates.add(cb.equal(root.get("alertType"), type.trim().toUpperCase()));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        var result = vehicleAlertRepository.findAll(spec, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.of(result.getContent(), page, size, result.getTotalElements());
    }

    @Transactional
    public VehicleAlertEntity adminHandleAlert(Long alertId, Long handlerId, String status, String detail) {
        VehicleAlertEntity alert = vehicleAlertRepository.findById(alertId)
            .orElseThrow(() -> new BizException("VEHICLE_ALERT_NOT_FOUND", "告警记录不存在"));
        alert.setStatus(status == null ? "RESOLVED" : status.trim().toUpperCase());
        alert.setHandledBy(handlerId);
        alert.setHandledAt(Instant.now());
        if (detail != null && !detail.isBlank()) {
            alert.setDetailText(detail.trim());
        }
        alert.setUpdatedAt(Instant.now());
        return vehicleAlertRepository.save(alert);
    }

    @Transactional
    public int detectVehicleAlerts() {
        int count = 0;
        List<ParkingRecordEntity> latestRecords = parkingRecordRepository.findAll(PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "entryAt"))).getContent();
        for (ParkingRecordEntity record : latestRecords) {
            String plate = record.getPlateNo().trim().toUpperCase();
            Optional<VehicleEntity> vehicleOpt = vehicleRepository.findByPlateNoAndDeletedFalse(plate);
            if (vehicleOpt.isEmpty()) {
                createAlert("UNREGISTERED", plate, null, null, record.getSpaceId(), "\u68c0\u6d4b\u5230\u672a\u767b\u8bb0\u8f66\u8f86\u8fdb\u5165");
                count++;
                continue;
            }
            if (vehicleBlacklistRepository.findByPlateNoAndEnabled(plate, true).isPresent()) {
                VehicleEntity vehicle = vehicleOpt.get();
                createAlert("BLACKLIST", plate, vehicle.getOwnerId(), vehicle.getId(), record.getSpaceId(), "\u68c0\u6d4b\u5230\u9ed1\u540d\u5355\u8f66\u8f86\u8fdb\u5165");
                count++;
            }
            if (record.getExitAt() == null) {
                long parkedMinutes = Duration.between(record.getEntryAt(), Instant.now()).toMinutes();
                if (parkedMinutes > 24 * 60) {
                    VehicleEntity vehicle = vehicleOpt.get();
                    createAlert("OVERTIME", plate, vehicle.getOwnerId(), vehicle.getId(), record.getSpaceId(), "临停车辆超时停车，已停" + parkedMinutes + "分钟");
                    count++;
                }
            }
        }
        return count;
    }

    @Transactional
    public ParkingFeeOrderEntity createFeeOrder(Long ownerId, Long vehicleId, String orderType, BigDecimal amount, Instant dueAt, String remark) {
        if (ownerId == null || amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("PARKING_FEE_ORDER_INVALID", "费用单参数不合法");
        }
        BigDecimal finalAmount = applyBestDiscount(amount, Instant.now());
        ParkingFeeOrderEntity order = new ParkingFeeOrderEntity();
        order.setOrderNo("PK" + UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase());
        order.setOwnerId(ownerId);
        order.setVehicleId(vehicleId);
        order.setOrderType(orderType == null ? "TEMP" : orderType.trim().toUpperCase());
        order.setAmount(finalAmount);
        order.setStatus("UNPAID");
        order.setDueAt(dueAt);
        order.setRemark(remark);
        ParkingFeeOrderEntity saved = parkingFeeOrderRepository.save(order);
        reminderService.create(
            ownerId,
            "PARKING_FEE",
            "停车费待缴通知",
            "您有一笔停车费待缴，金额：" + finalAmount + " 元",
            "PARKING_FEE_ORDER",
            saved.getId()
        );
        return saved;
    }

    public List<ParkingFeeRuleEntity> listFeeRules() {
        return parkingFeeRuleRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional
    public ParkingFeeRuleEntity saveFeeRule(Long id, String ruleName, String ruleType, BigDecimal priceAmount,
        String unitText, Boolean enabled, String remark) {
        if (ruleName == null || ruleName.isBlank() || priceAmount == null || priceAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("PARKING_FEE_RULE_INVALID", "\u6536\u8d39\u89c4\u5219\u53c2\u6570\u4e0d\u5408\u6cd5");
        }
        ParkingFeeRuleEntity entity = id == null
            ? new ParkingFeeRuleEntity()
            : parkingFeeRuleRepository.findById(id).orElseThrow(() -> new BizException("PARKING_FEE_RULE_NOT_FOUND", "\u6536\u8d39\u89c4\u5219\u4e0d\u5b58\u5728"));
        entity.setRuleName(ruleName.trim());
        entity.setRuleType((ruleType == null || ruleType.isBlank()) ? "TEMP" : ruleType.trim().toUpperCase());
        entity.setPriceAmount(priceAmount);
        entity.setUnitText(unitText);
        if (enabled != null) {
            entity.setEnabled(enabled);
        }
        entity.setRemark(remark);
        return parkingFeeRuleRepository.save(entity);
    }

    public List<ParkingDiscountCampaignEntity> listDiscountCampaigns() {
        return parkingDiscountCampaignRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    @Transactional
    public ParkingDiscountCampaignEntity saveDiscountCampaign(Long id, String campaignName, String discountType, BigDecimal discountValue,
        BigDecimal minAmount, Instant startAt, Instant endAt, Boolean enabled, String remark) {
        if (campaignName == null || campaignName.isBlank() || discountValue == null || discountValue.compareTo(BigDecimal.ZERO) <= 0
            || startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BizException("PARKING_DISCOUNT_INVALID", "\u4f18\u60e0\u6d3b\u52a8\u53c2\u6570\u4e0d\u5408\u6cd5");
        }
        ParkingDiscountCampaignEntity entity = id == null
            ? new ParkingDiscountCampaignEntity()
            : parkingDiscountCampaignRepository.findById(id)
                .orElseThrow(() -> new BizException("PARKING_DISCOUNT_NOT_FOUND", "\u4f18\u60e0\u6d3b\u52a8\u4e0d\u5b58\u5728"));
        entity.setCampaignName(campaignName.trim());
        entity.setDiscountType((discountType == null || discountType.isBlank()) ? "AMOUNT" : discountType.trim().toUpperCase());
        entity.setDiscountValue(discountValue);
        entity.setMinAmount(minAmount);
        entity.setStartAt(startAt);
        entity.setEndAt(endAt);
        if (enabled != null) {
            entity.setEnabled(enabled);
        }
        entity.setRemark(remark);
        return parkingDiscountCampaignRepository.save(entity);
    }

    public Map<String, Object> financeSummary(Instant from, Instant to) {
        Instant start = from == null ? Instant.now().minus(Duration.ofDays(30)) : from;
        Instant end = to == null ? Instant.now() : to;
        List<ParkingFeeOrderEntity> orders = parkingFeeOrderRepository.findAll().stream()
            .filter(v -> !v.getCreatedAt().isBefore(start) && !v.getCreatedAt().isAfter(end))
            .toList();

        BigDecimal totalIncome = orders.stream()
            .filter(v -> "PAID".equals(v.getStatus()))
            .map(ParkingFeeOrderEntity::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal unpaidAmount = orders.stream()
            .filter(v -> !"PAID".equals(v.getStatus()))
            .map(ParkingFeeOrderEntity::getAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        Map<String, Long> orderTypeCount = new LinkedHashMap<>();
        for (ParkingFeeOrderEntity order : orders) {
            orderTypeCount.put(order.getOrderType(), orderTypeCount.getOrDefault(order.getOrderType(), 0L) + 1);
        }
        return Map.of(
            "from", start,
            "to", end,
            "orderCount", orders.size(),
            "paidOrderCount", orders.stream().filter(v -> "PAID".equals(v.getStatus())).count(),
            "totalIncome", totalIncome,
            "unpaidAmount", unpaidAmount,
            "orderTypeCount", orderTypeCount
        );
    }

    @Transactional
    public Map<String, Object> importVehiclesFromExcel(MultipartFile file, boolean autoApprove) {
        if (file == null || file.isEmpty()) {
            throw new BizException("VEHICLE_IMPORT_FILE_EMPTY", "导入文件不能为空");
        }
        String fileName = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String text;
        try {
            text = new String(file.getBytes(), java.nio.charset.StandardCharsets.UTF_8);
        } catch (Exception ex) {
            throw new BizException("VEHICLE_IMPORT_READ_FAILED", "读取导入文件失败");
        }
        List<List<String>> rows = fileName.endsWith(".csv")
            ? parseCsv(text)
            : parseExcelHtmlTable(text);
        if (rows.isEmpty()) {
            throw new BizException("VEHICLE_IMPORT_EMPTY", "导入文件没有有效数据");
        }
        int imported = 0;
        int updated = 0;
        List<String> errors = new ArrayList<>();
        for (int i = 1; i < rows.size(); i++) {
            List<String> row = rows.get(i);
            try {
                String plateNo = valueAt(row, 0).toUpperCase();
                if (plateNo.isBlank()) {
                    continue;
                }
                Long ownerId = parseLong(valueAt(row, 1));
                String houseNo = valueAt(row, 2);
                String brand = valueAt(row, 3);
                String model = valueAt(row, 4);
                String color = valueAt(row, 5);
                Optional<VehicleEntity> existing = vehicleRepository.findByPlateNoAndDeletedFalse(plateNo);
                if (existing.isPresent()) {
                    VehicleEntity vehicle = existing.get();
                    if (ownerId != null && ownerId > 0) vehicle.setOwnerId(ownerId);
                    vehicle.setHouseNo(houseNo);
                    vehicle.setBrand(brand);
                    vehicle.setModel(model);
                    vehicle.setColor(color);
                    if (autoApprove) vehicle.setStatus("APPROVED");
                    vehicleRepository.save(vehicle);
                    updated++;
                } else {
                    if (ownerId == null || ownerId <= 0) {
                        throw new BizException("VEHICLE_IMPORT_OWNER_REQUIRED", "ownerId不能为空");
                    }
                    VehicleEntity vehicle = new VehicleEntity();
                    vehicle.setOwnerId(ownerId);
                    vehicle.setPlateNo(plateNo);
                    vehicle.setHouseNo(houseNo);
                    vehicle.setBrand(brand);
                    vehicle.setModel(model);
                    vehicle.setColor(color);
                    vehicle.setStatus(autoApprove ? "APPROVED" : "PENDING");
                    vehicleRepository.save(vehicle);
                    imported++;
                }
            } catch (Exception ex) {
                errors.add("第" + (i + 1) + "行： " + ex.getMessage());
            }
        }
        return Map.of("imported", imported, "updated", updated, "errorCount", errors.size(), "errors", errors);
    }

    public List<VehicleEntity> adminExportVehicles(String status) {
        if (status == null || status.isBlank()) {
            return vehicleRepository.findAll((root, query, cb) -> cb.isFalse(root.get("deleted")), Sort.by(Sort.Direction.DESC, "createdAt"));
        }
        return vehicleRepository.findAll((root, query, cb) -> cb.and(
            cb.isFalse(root.get("deleted")),
            cb.equal(root.get("status"), status.trim().toUpperCase())
        ), Sort.by(Sort.Direction.DESC, "createdAt"));
    }

    private Map<String, Object> toSpaceView(ParkingSpaceEntity space) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", space.getId());
        map.put("spaceCode", space.getSpaceCode());
        map.put("areaName", space.getAreaName());
        map.put("areaBuilding", space.getAreaBuilding());
        map.put("areaFloor", space.getAreaFloor());
        map.put("areaZone", space.getAreaZone());
        map.put("spaceType", space.getSpaceType());
        map.put("status", space.getStatus());
        map.put("ownerId", space.getOwnerId());
        map.put("currentVehicleId", space.getCurrentVehicleId());
        map.put("expireAt", space.getExpireAt());
        map.put("remark", space.getRemark());
        map.put("createdAt", space.getCreatedAt());
        map.put("updatedAt", space.getUpdatedAt());
        return map;
    }

    private Map<String, Object> toReservationRow(ParkingReservationEntity row) {
        UserEntity owner = row.getOwnerId() == null ? null : userRepository.findById(row.getOwnerId()).orElse(null);
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", row.getId());
        map.put("ownerId", row.getOwnerId());
        map.put("ownerName", owner == null ? null : owner.getName());
        map.put("ownerMobile", owner == null ? null : owner.getMobile());
        map.put("vehicleId", row.getVehicleId());
        map.put("plateNo", row.getPlateNo());
        map.put("spaceId", row.getSpaceId());
        map.put("reserveStartAt", row.getReserveStartAt());
        map.put("reserveEndAt", row.getReserveEndAt());
        map.put("status", row.getStatus());
        map.put("noteText", row.getNoteText());
        map.put("createdAt", row.getCreatedAt());
        return map;
    }

    private VehicleEntity requireVehicle(Long vehicleId) {
        return vehicleRepository.findByIdAndDeletedFalse(vehicleId)
            .orElseThrow(() -> new BizException("VEHICLE_NOT_FOUND", "车辆不存在"));
    }

    private BigDecimal applyBestDiscount(BigDecimal amount, Instant now) {
        List<ParkingDiscountCampaignEntity> campaigns = parkingDiscountCampaignRepository
            .findByEnabledAndStartAtLessThanEqualAndEndAtGreaterThanEqual(true, now, now);
        if (campaigns.isEmpty()) {
            return amount;
        }
        BigDecimal best = amount;
        for (ParkingDiscountCampaignEntity campaign : campaigns) {
            if (campaign.getMinAmount() != null && amount.compareTo(campaign.getMinAmount()) < 0) {
                continue;
            }
            BigDecimal candidate;
            if ("PERCENT".equals(campaign.getDiscountType())) {
                candidate = amount.subtract(amount.multiply(campaign.getDiscountValue()).divide(BigDecimal.valueOf(100), 2, java.math.RoundingMode.HALF_UP));
            } else {
                candidate = amount.subtract(campaign.getDiscountValue());
            }
            if (candidate.compareTo(BigDecimal.ZERO) < 0) {
                candidate = BigDecimal.ZERO;
            }
            if (candidate.compareTo(best) < 0) {
                best = candidate;
            }
        }
        return best;
    }

    private List<List<String>> parseCsv(String text) {
        List<List<String>> rows = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            if (line == null || line.trim().isEmpty()) continue;
            String[] arr = line.split(",", -1);
            List<String> cols = new ArrayList<>();
            for (String col : arr) {
                cols.add(col == null ? "" : col.trim().replaceAll("^\"|\"$", ""));
            }
            rows.add(cols);
        }
        return rows;
    }

    private List<List<String>> parseExcelHtmlTable(String text) {
        List<List<String>> rows = new ArrayList<>();
        String normalized = text.replaceAll("(?is).*?<table[^>]*>", "").replaceAll("(?is)</table>.*", "");
        String[] trArr = normalized.split("(?i)</tr>");
        for (String tr : trArr) {
            if (tr == null || tr.isBlank()) continue;
            List<String> cols = new ArrayList<>();
            java.util.regex.Matcher matcher = java.util.regex.Pattern.compile("(?is)<t[dh][^>]*>(.*?)</t[dh]>").matcher(tr);
            while (matcher.find()) {
                String cell = matcher.group(1).replaceAll("(?is)<[^>]+>", "").replace("&nbsp;", " ").trim();
                cols.add(cell);
            }
            if (!cols.isEmpty()) {
                rows.add(cols);
            }
        }
        if (rows.isEmpty()) {
            return parseCsv(text);
        }
        return rows;
    }

    private String valueAt(List<String> row, int idx) {
        if (row == null || idx < 0 || idx >= row.size() || row.get(idx) == null) return "";
        return row.get(idx).trim();
    }

    private Long parseLong(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Long.parseLong(value.trim());
        } catch (Exception ex) {
            return null;
        }
    }

    private VehicleEntity requireOwnerVehicle(Long ownerId, Long vehicleId) {
        VehicleEntity vehicle = requireVehicle(vehicleId);
        if (!vehicle.getOwnerId().equals(ownerId)) {
            throw new BizException("VEHICLE_FORBIDDEN", "\u65e0\u6743\u64cd\u4f5c\u8be5\u8f66\u8f86");
        }
        return vehicle;
    }

    private String detectPlateType(String plateNo) {
        if (plateNo == null) {
            return "NORMAL";
        }
        String normalized = plateNo.trim().toUpperCase();
        return normalized.length() >= 8 ? "NEW_ENERGY" : "NORMAL";
    }

    private void createAlert(String type, String plateNo, Long ownerId, Long vehicleId, Long spaceId, String detailText) {
        VehicleAlertEntity alert = new VehicleAlertEntity();
        alert.setAlertType(type);
        alert.setPlateNo(plateNo);
        alert.setOwnerId(ownerId);
        alert.setVehicleId(vehicleId);
        alert.setSpaceId(spaceId);
        alert.setStatus("OPEN");
        alert.setAlertLevel("HIGH");
        alert.setDetailText(detailText);
        VehicleAlertEntity saved = vehicleAlertRepository.save(alert);
        if (ownerId != null && ownerId > 0) {
            reminderService.create(ownerId, "VEHICLE_ALERT", "车辆异常告警", detailText, "VEHICLE_ALERT", saved.getId());
        }
    }

    public Map<String, Object> vehicleDetailView(VehicleEntity vehicle) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("vehicle", vehicle);
        map.put("owner", userRepository.findById(vehicle.getOwnerId()).orElse(null));
        if (vehicle.getBoundSpaceId() != null) {
            map.put("space", parkingSpaceRepository.findById(vehicle.getBoundSpaceId()).orElse(null));
        }
        return map;
    }
}



