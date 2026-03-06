package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.SchedulingService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.AttendancePunchRequest;
import com.onecommunity.property.controller.dto.AttendanceReminderSendRequest;
import com.onecommunity.property.controller.dto.AttendanceUpdateRequest;
import com.onecommunity.property.controller.dto.HolidaySaveRequest;
import com.onecommunity.property.controller.dto.LeaveReviewRequest;
import com.onecommunity.property.controller.dto.LeaveSubmitRequest;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.controller.dto.ReminderBatchSendRequest;
import com.onecommunity.property.controller.dto.ScheduleAssignRequest;
import com.onecommunity.property.controller.dto.ScheduleCopyWeekRequest;
import com.onecommunity.property.controller.dto.ScheduleLockRequest;
import com.onecommunity.property.controller.dto.ScheduleOvertimeMarkRequest;
import com.onecommunity.property.controller.dto.ScheduleRuleSaveRequest;
import com.onecommunity.property.controller.dto.ScheduleUpdateRequest;
import com.onecommunity.property.controller.dto.ShiftSaveRequest;
import com.onecommunity.property.controller.dto.ShiftTemplateSaveRequest;
import com.onecommunity.property.controller.dto.SwapRequestCreateRequest;
import com.onecommunity.property.controller.dto.SwapReviewRequest;
import com.onecommunity.property.domain.entity.AttendanceRecordEntity;
import com.onecommunity.property.domain.entity.HolidayConfigEntity;
import com.onecommunity.property.domain.entity.LeaveRequestEntity;
import com.onecommunity.property.domain.entity.MessageReminderEntity;
import com.onecommunity.property.domain.entity.ScheduleRuleEntity;
import com.onecommunity.property.domain.entity.ShiftDefinitionEntity;
import com.onecommunity.property.domain.entity.ShiftSwapRequestEntity;
import com.onecommunity.property.domain.entity.ShiftTemplateEntity;
import com.onecommunity.property.domain.entity.StaffScheduleEntity;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.DeleteMapping;

@RestController
@RequestMapping("/api/admin/scheduling")
public class AdminSchedulingController {

    private final SchedulingService schedulingService;

    public AdminSchedulingController(SchedulingService schedulingService) {
        this.schedulingService = schedulingService;
    }

    @GetMapping("/shifts")
    public ApiResponse<List<ShiftDefinitionEntity>> listShifts() {
        return ApiResponse.ok(schedulingService.listShifts());
    }

    @PostMapping("/shifts")
    public ApiResponse<ShiftDefinitionEntity> saveShift(@RequestBody ShiftSaveRequest request) {
        return ApiResponse.ok(schedulingService.saveShift(
            request.getShiftCode(),
            request.getShiftName(),
            request.getStartTime(),
            request.getEndTime(),
            Boolean.TRUE.equals(request.getRestDay()),
            request.getEnabled() == null || request.getEnabled(),
            request.getSortNo()
        ));
    }

    @PutMapping("/shifts/{id}")
    public ApiResponse<ShiftDefinitionEntity> updateShift(@PathVariable("id") Long id, @RequestBody ShiftSaveRequest request) {
        return ApiResponse.ok(schedulingService.updateShift(
            id,
            request.getShiftCode(),
            request.getShiftName(),
            request.getStartTime(),
            request.getEndTime(),
            Boolean.TRUE.equals(request.getRestDay()),
            request.getEnabled() == null || request.getEnabled(),
            request.getSortNo()
        ));
    }

    @DeleteMapping("/shifts/{id}")
    public ApiResponse<Map<String, Object>> deleteShift(@PathVariable("id") Long id) {
        schedulingService.deleteShift(id);
        return ApiResponse.ok(Map.of("deleted", true));
    }

    @GetMapping("/templates")
    public ApiResponse<List<ShiftTemplateEntity>> listTemplates() {
        return ApiResponse.ok(schedulingService.listTemplates());
    }

    @PostMapping("/templates")
    public ApiResponse<ShiftTemplateEntity> saveTemplate(@RequestBody ShiftTemplateSaveRequest request) {
        return ApiResponse.ok(schedulingService.saveTemplate(
            request.getId(),
            request.getTemplateName(),
            request.getDescriptionText(),
            request.getContentJson(),
            request.getEnabled()
        ));
    }

    @GetMapping("/rules")
    public ApiResponse<ScheduleRuleEntity> getRule() {
        return ApiResponse.ok(schedulingService.getRule());
    }

    @PutMapping("/rules")
    public ApiResponse<ScheduleRuleEntity> saveRule(@RequestBody ScheduleRuleSaveRequest request) {
        return ApiResponse.ok(schedulingService.saveRule(
            request.getMaxWeeklyMinutes(),
            request.getMaxConsecutiveWorkDays(),
            request.getMinShiftIntervalMinutes(),
            request.getAllowHolidayAutoSkip()
        ));
    }

    @GetMapping("/holidays")
    public ApiResponse<List<HolidayConfigEntity>> listHolidays(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to
    ) {
        return ApiResponse.ok(schedulingService.listHolidays(from, to));
    }

    @PostMapping("/holidays")
    public ApiResponse<HolidayConfigEntity> saveHoliday(@RequestBody HolidaySaveRequest request) {
        return ApiResponse.ok(schedulingService.saveHoliday(
            request.getHolidayDate(),
            request.getHolidayName(),
            request.getHolidayType(),
            request.getEnabled()
        ));
    }

    @DeleteMapping("/holidays")
    public ApiResponse<Map<String, Object>> deleteHolidays(@RequestParam(name = "ids") List<Long> ids) {
        int deletedCount = schedulingService.deleteHolidays(ids);
        return ApiResponse.ok(Map.of("deletedCount", deletedCount));
    }

    @GetMapping("/calendar")
    public ApiResponse<List<Map<String, Object>>> calendar(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to,
        @RequestParam(name = "staffId", required = false) Long staffId
    ) {
        return ApiResponse.ok(schedulingService.calendar(from, to, staffId));
    }

    @PostMapping("/assign")
    public ApiResponse<StaffScheduleEntity> assign(@RequestBody ScheduleAssignRequest request) {
        return ApiResponse.ok(schedulingService.assign(
            request.getStaffId(),
            request.getScheduleDate(),
            request.getShiftId(),
            request.getOperatorId(),
            request.getNoteText()
        ));
    }

    @PutMapping("/schedules/{id}")
    public ApiResponse<StaffScheduleEntity> updateSchedule(@PathVariable("id") Long id, @RequestBody ScheduleUpdateRequest request) {
        return ApiResponse.ok(schedulingService.updateSchedule(
            id,
            request.getStaffId(),
            request.getScheduleDate(),
            request.getShiftId(),
            request.getOperatorId(),
            request.getNoteText()
        ));
    }

    @DeleteMapping("/schedules/{id}")
    public ApiResponse<Map<String, Object>> deleteSchedule(@PathVariable("id") Long id,
        @RequestParam(name = "operatorId", required = false) Long operatorId) {
        schedulingService.deleteSchedule(id, operatorId);
        return ApiResponse.ok(Map.of("deleted", true));
    }

    @PostMapping("/batch-assign")
    public ApiResponse<Map<String, Object>> batchAssign(@RequestBody ScheduleAssignRequest request) {
        return ApiResponse.ok(schedulingService.batchAssign(
            request.getStaffIds(),
            request.getScheduleDate(),
            request.getShiftId(),
            request.getOperatorId()
        ));
    }

    @PostMapping("/copy-week")
    public ApiResponse<Map<String, Object>> copyWeek(@RequestBody ScheduleCopyWeekRequest request) {
        return ApiResponse.ok(schedulingService.copyWeek(request.getFromWeekStart(), request.getToWeekStart(), request.getOperatorId()));
    }

    @PostMapping("/lock-history")
    public ApiResponse<Map<String, Object>> lockHistory(@RequestBody ScheduleLockRequest request) {
        int count = schedulingService.lockHistory(request.getLockBeforeDate(), request.getReason(), request.getOperatorId());
        return ApiResponse.ok(Map.of("lockedCount", count));
    }

    @PatchMapping("/schedules/{id}/overtime")
    public ApiResponse<StaffScheduleEntity> markOvertime(@PathVariable("id") Long id,
        @RequestBody ScheduleOvertimeMarkRequest request) {
        return ApiResponse.ok(schedulingService.markOvertime(id, request.getOvertimeMinutes(), request.getOperatorId(), request.getNoteText()));
    }

    @PostMapping("/swap-requests")
    public ApiResponse<ShiftSwapRequestEntity> requestSwap(@RequestBody SwapRequestCreateRequest request) {
        return ApiResponse.ok(schedulingService.requestSwap(
            request.getFromStaffId(),
            request.getToStaffId(),
            request.getFromScheduleId(),
            request.getToScheduleId(),
            request.getReasonText()
        ));
    }

    @GetMapping("/swap-requests")
    public ApiResponse<PagedResponse<ShiftSwapRequestEntity>> listSwapRequests(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(schedulingService.listSwapRequests(status, page, size));
    }

    @PostMapping("/swap-requests/{id}/review")
    public ApiResponse<ShiftSwapRequestEntity> reviewSwap(@PathVariable("id") Long id, @RequestBody SwapReviewRequest request) {
        return ApiResponse.ok(schedulingService.reviewSwap(id, request.getStatus(), request.getReviewerId(), request.getNote()));
    }

    @PostMapping("/attendance/punch")
    public ApiResponse<AttendanceRecordEntity> punch(@RequestBody AttendancePunchRequest request) {
        return ApiResponse.ok(schedulingService.checkInOut(
            request.getStaffId(),
            request.getAttendanceDate(),
            request.getType(),
            request.getLocation()
        ));
    }

    @GetMapping("/attendance")
    public ApiResponse<List<AttendanceRecordEntity>> listAttendance(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to,
        @RequestParam(name = "staffId", required = false) Long staffId
    ) {
        return ApiResponse.ok(schedulingService.listAttendance(from, to, staffId));
    }

    @PatchMapping("/attendance/{id}")
    public ApiResponse<AttendanceRecordEntity> updateAttendance(@PathVariable("id") Long id,
        @RequestBody AttendanceUpdateRequest request,
        @RequestParam(name = "operatorId", required = false) Long operatorId) {
        return ApiResponse.ok(schedulingService.updateAttendance(
            id,
            request.getCheckInAt(),
            request.getCheckOutAt(),
            request.getCheckInLocation(),
            request.getCheckOutLocation(),
            request.getStatus(),
            request.getAbnormalReason(),
            request.getOvertimeMinutes(),
            operatorId
        ));
    }

    @GetMapping("/attendance/export")
    public ApiResponse<Map<String, Object>> exportAttendance(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to,
        @RequestParam(name = "staffId", required = false) Long staffId
    ) {
        return ApiResponse.ok(schedulingService.exportAttendanceCsv(from, to, staffId));
    }

    @PostMapping("/attendance/reminders/send")
    public ApiResponse<Map<String, Object>> sendAttendanceReminders(@RequestBody(required = false) AttendanceReminderSendRequest request) {
        int count = schedulingService.sendAttendanceReminders(
            request == null ? null : request.getScheduleDate(),
            request == null || request.getBeforeMinutes() == null ? 30 : request.getBeforeMinutes()
        );
        return ApiResponse.ok(Map.of("sentCount", count));
    }

    @PostMapping("/leave-requests")
    public ApiResponse<LeaveRequestEntity> submitLeave(@RequestBody LeaveSubmitRequest request) {
        return ApiResponse.ok(schedulingService.submitLeave(
            request.getStaffId(),
            request.getLeaveType(),
            request.getStartAt(),
            request.getEndAt(),
            request.getReasonText()
        ));
    }

    @GetMapping("/leave-requests")
    public ApiResponse<PagedResponse<LeaveRequestEntity>> listLeaveRequests(
        @RequestParam(name = "status", required = false) String status,
        @RequestParam(name = "staffId", required = false) Long staffId,
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(schedulingService.listLeaves(
            status,
            staffId,
            from == null ? null : from.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            to == null ? null : to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
            page,
            size
        ));
    }

    @PostMapping("/leave-requests/{id}/review")
    public ApiResponse<LeaveRequestEntity> reviewLeave(@PathVariable("id") Long id, @RequestBody LeaveReviewRequest request) {
        return ApiResponse.ok(schedulingService.reviewLeave(id, request.getStatus(), request.getReviewerId(), request.getNote()));
    }

    @GetMapping("/leave-requests/statistics")
    public ApiResponse<Map<String, Object>> leaveStatistics(
        @RequestParam(name = "period", required = false) String period,
        @RequestParam(name = "anchor", required = false) LocalDate anchor,
        @RequestParam(name = "status", required = false) String status
    ) {
        return ApiResponse.ok(schedulingService.leaveStatistics(period, anchor, status));
    }

    @GetMapping("/statistics")
    public ApiResponse<Map<String, Object>> statistics(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to
    ) {
        return ApiResponse.ok(schedulingService.statistics(from, to));
    }

    @GetMapping("/reminders")
    public ApiResponse<PagedResponse<MessageReminderEntity>> listReminders(
        @RequestParam(name = "userId", required = false) Long userId,
        @RequestParam(name = "remindType", required = false) String remindType,
        @RequestParam(name = "readFlag", required = false) Boolean readFlag,
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to,
        @RequestParam(name = "page", defaultValue = "0") int page,
        @RequestParam(name = "size", defaultValue = "20") int size
    ) {
        return ApiResponse.ok(schedulingService.listReminders(
            userId,
            remindType,
            readFlag,
            from == null ? null : from.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            to == null ? null : to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant(),
            page,
            size
        ));
    }

    @PostMapping("/reminders/send-batch")
    public ApiResponse<Map<String, Object>> sendBatchReminders(@RequestBody ReminderBatchSendRequest request) {
        int count = schedulingService.sendBatchReminders(
            request.getUserIds(),
            request.getRemindType(),
            request.getTitle(),
            request.getContentText(),
            request.getRefType(),
            request.getRefId()
        );
        return ApiResponse.ok(Map.of("sentCount", count));
    }

    @GetMapping("/conflicts")
    public ApiResponse<List<Map<String, Object>>> conflicts(
        @RequestParam(name = "from", required = false) LocalDate from,
        @RequestParam(name = "to", required = false) LocalDate to
    ) {
        LocalDate rangeFrom = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate rangeTo = to == null ? LocalDate.now().plusMonths(1).minusDays(1) : to;
        return ApiResponse.ok(schedulingService.detectConflicts(rangeFrom, rangeTo));
    }
}
