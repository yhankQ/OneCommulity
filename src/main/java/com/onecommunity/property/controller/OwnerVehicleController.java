package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.ParkingVehicleService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.OwnerReserveSpaceRequest;
import com.onecommunity.property.controller.dto.OwnerVehicleRegisterRequest;
import com.onecommunity.property.controller.dto.OwnerVehicleUpdateRequest;
import com.onecommunity.property.controller.dto.OwnerVisitorVehicleRequest;
import java.util.Map;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/owner/vehicles")
public class OwnerVehicleController {

    private final ParkingVehicleService parkingVehicleService;

    public OwnerVehicleController(ParkingVehicleService parkingVehicleService) {
        this.parkingVehicleService = parkingVehicleService;
    }

    @PostMapping("/register")
    public ApiResponse<Object> register(@RequestBody OwnerVehicleRegisterRequest request) {
        return ApiResponse.ok(parkingVehicleService.ownerRegisterVehicle(
            request.getOwnerId(),
            request.getPlateNo(),
            request.getBrand(),
            request.getModel(),
            request.getColor(),
            request.getHouseNo(),
            request.getPhotoUrl()
        ));
    }

    @PostMapping("/upload-photo")
    public ApiResponse<Object> uploadPhoto(@RequestParam("file") MultipartFile file) {
        String url = parkingVehicleService.uploadVehiclePhoto(file);
        return ApiResponse.ok(Map.of("url", url));
    }

    @GetMapping
    public ApiResponse<Object> list(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerListVehicles(ownerId));
    }

    @PutMapping("/{id}")
    public ApiResponse<Object> update(@PathVariable("id") Long id, @RequestBody OwnerVehicleUpdateRequest request) {
        return ApiResponse.ok(parkingVehicleService.ownerUpdateVehicle(
            request.getOwnerId(),
            id,
            request.getBrand(),
            request.getModel(),
            request.getColor(),
            request.getHouseNo(),
            request.getPhotoUrl()
        ));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@PathVariable("id") Long id, @RequestParam("ownerId") Long ownerId) {
        parkingVehicleService.ownerDeleteVehicle(ownerId, id);
        return ApiResponse.ok(null);
    }

    @PostMapping("/{id}/unbind")
    public ApiResponse<Object> unbind(@PathVariable("id") Long id, @RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerUnbindVehicle(ownerId, id));
    }

    @PostMapping("/reservations")
    public ApiResponse<Object> reserve(@RequestBody OwnerReserveSpaceRequest request) {
        return ApiResponse.ok(parkingVehicleService.ownerReserveSpace(
            request.getOwnerId(),
            request.getVehicleId(),
            request.getPlateNo(),
            request.getSpaceId(),
            request.getReserveStartAt(),
            request.getReserveEndAt(),
            request.getNoteText()
        ));
    }

    @PostMapping("/visitor-register")
    public ApiResponse<Object> visitorRegister(@RequestBody OwnerVisitorVehicleRequest request) {
        return ApiResponse.ok(parkingVehicleService.ownerRegisterVisitorVehicle(
            request.getOwnerId(),
            request.getPlateNo(),
            request.getSpaceId(),
            request.getReserveStartAt(),
            request.getReserveEndAt(),
            request.getNoteText()
        ));
    }

    @GetMapping("/parking-records")
    public ApiResponse<Object> parkingRecords(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerParkingRecords(ownerId));
    }

    @GetMapping("/visitor-records")
    public ApiResponse<Object> visitorRecords(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerVisitorRecords(ownerId));
    }

    @GetMapping("/fee-orders")
    public ApiResponse<Object> feeOrders(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerFeeOrders(ownerId));
    }

    @GetMapping("/spaces")
    public ApiResponse<Object> spaces(@RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerListSpaces(ownerId));
    }

    @PostMapping("/fee-orders/{id}/pay")
    public ApiResponse<Object> pay(@PathVariable("id") Long id, @RequestParam("ownerId") Long ownerId) {
        return ApiResponse.ok(parkingVehicleService.ownerPayFeeOrder(ownerId, id));
    }
}
