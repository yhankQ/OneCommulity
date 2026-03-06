package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.ParkingVehicleService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AdminAssignSpaceRequest;
import com.onecommunity.property.controller.dto.AdminCreateFeeOrderRequest;
import com.onecommunity.property.controller.dto.AdminHandleVehicleAlertRequest;
import com.onecommunity.property.controller.dto.AdminParkingDiscountSaveRequest;
import com.onecommunity.property.controller.dto.AdminParkingFeeRuleSaveRequest;
import com.onecommunity.property.controller.dto.AdminParkingReservationReviewRequest;
import com.onecommunity.property.controller.dto.AdminParkingSpaceSaveRequest;
import com.onecommunity.property.controller.dto.AdminVehicleAuditRequest;
import com.onecommunity.property.controller.dto.AdminVehicleCreateRequest;
import com.onecommunity.property.controller.dto.AdminVehicleUpdateRequest;
import java.time.Instant;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/admin/vehicles")
public class AdminVehicleController {

    private final ParkingVehicleService parkingVehicleService;

    public AdminVehicleController(ParkingVehicleService parkingVehicleService) {
        this.parkingVehicleService = parkingVehicleService;
    }

    @GetMapping
    public ApiResponse<Object> list(
        @RequestParam(name = "plateNo", required = false) String plateNo,
        @RequestParam(name = "houseNo", required = false) String houseNo,
        @RequestParam(name = "ownerName", required = false) String ownerName,
        @RequestParam(name = "ownerMobile", required = false) String ownerMobile,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(parkingVehicleService.adminListVehicles(plateNo, houseNo, ownerName, ownerMobile, status, page, size));
    }

    @GetMapping("/{id}")
    public ApiResponse<Object> getById(@PathVariable("id") Long id) {
        return ApiResponse.ok(parkingVehicleService.adminGetVehicleDetail(id));
    }

    @PatchMapping("/{id}/audit")
    public ApiResponse<Object> audit(@PathVariable("id") Long id,
                                     @RequestBody AdminVehicleAuditRequest request,
                                     @RequestHeader(name = "X-Operator-Role", required = false) String operatorRole) {
        return ApiResponse.ok(parkingVehicleService.adminAuditVehicle(id, request.getStatus(), request.getRemark(), operatorRole));
    }

    @PostMapping
    public ApiResponse<Object> create(@RequestBody AdminVehicleCreateRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminCreateVehicle(
            request.getOwnerId(),
            request.getPlateNo(),
            request.getBrand(),
            request.getModel(),
            request.getColor(),
            request.getHouseNo(),
            request.getPhotoUrl()
        ));
    }

    @PutMapping("/{id}")
    public ApiResponse<Object> update(@PathVariable("id") Long id, @RequestBody AdminVehicleUpdateRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminUpdateVehicle(
            id,
            request.getBrand(),
            request.getModel(),
            request.getColor(),
            request.getHouseNo(),
            request.getPhotoUrl()
        ));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id) {
        parkingVehicleService.adminDeleteVehicle(id);
        return ApiResponse.ok(null);
    }

    @GetMapping("/stats")
    public ApiResponse<Object> stats() {
        return ApiResponse.ok(parkingVehicleService.adminVehicleStats());
    }

    @GetMapping("/export")
    public ApiResponse<Object> export(@RequestParam(name = "status", required = false) String status) {
        return ApiResponse.ok(parkingVehicleService.adminExportVehicles(status));
    }

    @GetMapping("/parking-spaces")
    public ApiResponse<Object> parkingSpaces(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "type", required = false) String type,
        @RequestParam(name = "keyword", required = false) String keyword,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(parkingVehicleService.adminListSpaces(status, type, keyword, page, size));
    }

    @PostMapping("/parking-spaces")
    public ApiResponse<Object> saveParkingSpace(@RequestBody AdminParkingSpaceSaveRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminSaveSpace(
            request.getId(),
            request.getSpaceCode(),
            request.getAreaName(),
            request.getAreaBuilding(),
            request.getAreaFloor(),
            request.getAreaZone(),
            request.getSpaceType(),
            request.getStatus(),
            request.getRemark()
        ));
    }

    @DeleteMapping("/parking-spaces/{id}")
    public ApiResponse<Void> deleteParkingSpace(@PathVariable("id") Long id) {
        parkingVehicleService.adminDeleteSpace(id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/parking-spaces/{id}/assign")
    public ApiResponse<Object> assignParkingSpace(@PathVariable("id") Long id, @RequestBody AdminAssignSpaceRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminAssignSpace(id, request.getOwnerId(), request.getVehicleId(), request.getExpireAt()));
    }

    @PostMapping("/parking-spaces/{id}/unbind")
    public ApiResponse<Object> unbindParkingSpace(@PathVariable("id") Long id) {
        return ApiResponse.ok(parkingVehicleService.adminUnbindSpace(id));
    }

    @GetMapping("/parking-stats")
    public ApiResponse<Object> parkingStats() {
        return ApiResponse.ok(parkingVehicleService.adminParkingStats());
    }

    @GetMapping("/reservations")
    public ApiResponse<Object> reservations(
        @RequestParam(name = "plateNo", required = false) String plateNo,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(parkingVehicleService.adminListReservations(plateNo, status, page, size));
    }

    @PatchMapping("/reservations/{id}")
    public ApiResponse<Object> reviewReservation(@PathVariable("id") Long id, @RequestBody AdminParkingReservationReviewRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminReviewReservation(id, request.getStatus(), request.getRemark()));
    }

    @GetMapping("/alerts")
    public ApiResponse<Object> listAlerts(
        @RequestParam(name = "type", required = false) String type,
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(parkingVehicleService.adminListAlerts(type, status, page, size));
    }

    @PatchMapping("/alerts/{id}")
    public ApiResponse<Object> handleAlert(@PathVariable("id") Long id, @RequestBody AdminHandleVehicleAlertRequest request) {
        return ApiResponse.ok(parkingVehicleService.adminHandleAlert(id, request.getHandlerId(), request.getStatus(), request.getDetailText()));
    }

    @PostMapping("/alerts/detect")
    public ApiResponse<Object> detectAlerts() {
        return ApiResponse.ok(java.util.Map.of("detectedCount", parkingVehicleService.detectVehicleAlerts()));
    }

    @PostMapping("/fee-orders")
    public ApiResponse<Object> createFeeOrder(@RequestBody AdminCreateFeeOrderRequest request) {
        return ApiResponse.ok(parkingVehicleService.createFeeOrder(
            request.getOwnerId(),
            request.getVehicleId(),
            request.getOrderType(),
            request.getAmount(),
            request.getDueAt(),
            request.getRemark()
        ));
    }

    @PostMapping("/import")
    public ApiResponse<Object> importVehicles(
        @RequestParam("file") MultipartFile file,
        @RequestParam(name = "autoApprove", defaultValue = "false") boolean autoApprove
    ) {
        return ApiResponse.ok(parkingVehicleService.importVehiclesFromExcel(file, autoApprove));
    }

    @GetMapping("/fee-rules")
    public ApiResponse<Object> listFeeRules() {
        return ApiResponse.ok(parkingVehicleService.listFeeRules());
    }

    @PostMapping("/fee-rules")
    public ApiResponse<Object> saveFeeRule(@RequestBody AdminParkingFeeRuleSaveRequest request) {
        return ApiResponse.ok(parkingVehicleService.saveFeeRule(
            request.getId(),
            request.getRuleName(),
            request.getRuleType(),
            request.getPriceAmount(),
            request.getUnitText(),
            request.getEnabled(),
            request.getRemark()
        ));
    }

    @GetMapping("/discount-campaigns")
    public ApiResponse<Object> listDiscountCampaigns() {
        return ApiResponse.ok(parkingVehicleService.listDiscountCampaigns());
    }

    @PostMapping("/discount-campaigns")
    public ApiResponse<Object> saveDiscountCampaign(@RequestBody AdminParkingDiscountSaveRequest request) {
        return ApiResponse.ok(parkingVehicleService.saveDiscountCampaign(
            request.getId(),
            request.getCampaignName(),
            request.getDiscountType(),
            request.getDiscountValue(),
            request.getMinAmount(),
            request.getStartAt(),
            request.getEndAt(),
            request.getEnabled(),
            request.getRemark()
        ));
    }

    @GetMapping("/finance-summary")
    public ApiResponse<Object> financeSummary(
        @RequestParam(name = "from", required = false) Instant from,
        @RequestParam(name = "to", required = false) Instant to
    ) {
        return ApiResponse.ok(parkingVehicleService.financeSummary(from, to));
    }
}
