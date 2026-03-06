package com.onecommunity.property.application.service;

import com.onecommunity.property.application.service.audit.AuditWriteRequest;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.AttendanceRecordEntity;
import com.onecommunity.property.domain.entity.HolidayConfigEntity;
import com.onecommunity.property.domain.entity.LeaveRequestEntity;
import com.onecommunity.property.domain.entity.MessageReminderEntity;
import com.onecommunity.property.domain.entity.ScheduleRuleEntity;
import com.onecommunity.property.domain.entity.ShiftDefinitionEntity;
import com.onecommunity.property.domain.entity.ShiftSwapRequestEntity;
import com.onecommunity.property.domain.entity.ShiftTemplateEntity;
import com.onecommunity.property.domain.entity.StaffScheduleEntity;
import com.onecommunity.property.repository.AttendanceRecordRepository;
import com.onecommunity.property.repository.HolidayConfigRepository;
import com.onecommunity.property.repository.LeaveRequestRepository;
import com.onecommunity.property.repository.MessageReminderRepository;
import com.onecommunity.property.repository.ScheduleRuleRepository;
import com.onecommunity.property.repository.ShiftDefinitionRepository;
import com.onecommunity.property.repository.ShiftSwapRequestRepository;
import com.onecommunity.property.repository.ShiftTemplateRepository;
import com.onecommunity.property.repository.StaffScheduleRepository;
import com.onecommunity.property.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SchedulingService {

    private final ShiftDefinitionRepository shiftDefinitionRepository;
    private final ShiftTemplateRepository shiftTemplateRepository;
    private final ScheduleRuleRepository scheduleRuleRepository;
    private final HolidayConfigRepository holidayConfigRepository;
    private final StaffScheduleRepository staffScheduleRepository;
    private final ShiftSwapRequestRepository shiftSwapRequestRepository;
    private final AttendanceRecordRepository attendanceRecordRepository;
    private final LeaveRequestRepository leaveRequestRepository;
    private final MessageReminderRepository messageReminderRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;
    private final ReminderService reminderService;
    private final OperatorContextResolver operatorContextResolver;

    public SchedulingService(
        ShiftDefinitionRepository shiftDefinitionRepository,
        ShiftTemplateRepository shiftTemplateRepository,
        ScheduleRuleRepository scheduleRuleRepository,
        HolidayConfigRepository holidayConfigRepository,
        StaffScheduleRepository staffScheduleRepository,
        ShiftSwapRequestRepository shiftSwapRequestRepository,
        AttendanceRecordRepository attendanceRecordRepository,
        LeaveRequestRepository leaveRequestRepository,
        MessageReminderRepository messageReminderRepository,
        UserRepository userRepository,
        AuditService auditService,
        ReminderService reminderService,
        OperatorContextResolver operatorContextResolver
    ) {
        this.shiftDefinitionRepository = shiftDefinitionRepository;
        this.shiftTemplateRepository = shiftTemplateRepository;
        this.scheduleRuleRepository = scheduleRuleRepository;
        this.holidayConfigRepository = holidayConfigRepository;
        this.staffScheduleRepository = staffScheduleRepository;
        this.shiftSwapRequestRepository = shiftSwapRequestRepository;
        this.attendanceRecordRepository = attendanceRecordRepository;
        this.leaveRequestRepository = leaveRequestRepository;
        this.messageReminderRepository = messageReminderRepository;
        this.userRepository = userRepository;
        this.auditService = auditService;
        this.reminderService = reminderService;
        this.operatorContextResolver = operatorContextResolver;
    }

    public List<ShiftDefinitionEntity> listShifts() {
        return shiftDefinitionRepository.findAllByOrderBySortNoAscCreatedAtAsc();
    }

    @Transactional
    public ShiftDefinitionEntity saveShift(String shiftCode, String shiftName, LocalTime startTime, LocalTime endTime,
        boolean restDay, boolean enabled, Integer sortNo) {
        if (shiftName == null || shiftName.isBlank()) {
            throw new BizException("SHIFT_PARAM_INVALID", "班次编码和班次名称不能为空");
        }
        String normalizedCode = (shiftCode == null || shiftCode.isBlank()) ? ("SHIFT_" + Math.abs(shiftName.trim().hashCode())) : shiftCode.trim().toUpperCase();
        ShiftDefinitionEntity entity = shiftDefinitionRepository.findByShiftCode(normalizedCode)
            .orElseGet(ShiftDefinitionEntity::new);
        entity.setShiftCode(normalizedCode);
        entity.setShiftName(shiftName.trim());
        entity.setStartTime(startTime);
        entity.setEndTime(endTime);
        entity.setRestDay(restDay);
        entity.setEnabled(enabled);
        entity.setSortNo(sortNo == null ? 0 : sortNo);
        ShiftDefinitionEntity saved = shiftDefinitionRepository.save(entity);
        writeAudit("SHIFT_SAVE", "SHIFT", saved.getId(), saved.getShiftName(), "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public ShiftDefinitionEntity updateShift(Long id, String shiftCode, String shiftName, LocalTime startTime, LocalTime endTime,
        boolean restDay, boolean enabled, Integer sortNo) {
        if (id == null) {
            throw new BizException("SHIFT_ID_REQUIRED", "shift id is required");
        }
        ShiftDefinitionEntity entity = shiftDefinitionRepository.findById(id)
            .orElseThrow(() -> new BizException("SHIFT_NOT_FOUND", "shift not found"));
        if (shiftName == null || shiftName.isBlank()) {
            throw new BizException("SHIFT_PARAM_INVALID", "shift name cannot be blank");
        }
        if (!restDay && (startTime == null || endTime == null)) {
            throw new BizException("SHIFT_TIME_REQUIRED", "startTime and endTime are required");
        }
        if (shiftCode != null && !shiftCode.isBlank()) {
            String normalizedCode = shiftCode.trim().toUpperCase();
            shiftDefinitionRepository.findByShiftCode(normalizedCode).ifPresent(found -> {
                if (!found.getId().equals(id)) {
                    throw new BizException("SHIFT_CODE_DUPLICATE", "shift code already exists");
                }
            });
            entity.setShiftCode(normalizedCode);
        }
        entity.setShiftName(shiftName.trim());
        entity.setStartTime(restDay ? null : startTime);
        entity.setEndTime(restDay ? null : endTime);
        entity.setRestDay(restDay);
        entity.setEnabled(enabled);
        entity.setSortNo(sortNo == null ? entity.getSortNo() : sortNo);
        ShiftDefinitionEntity saved = shiftDefinitionRepository.save(entity);
        writeAudit("SHIFT_UPDATE", "SHIFT", saved.getId(), saved.getShiftName(), "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public void deleteShift(Long id) {
        if (id == null) {
            throw new BizException("SHIFT_ID_REQUIRED", "shift id is required");
        }
        ShiftDefinitionEntity entity = shiftDefinitionRepository.findById(id)
            .orElseThrow(() -> new BizException("SHIFT_NOT_FOUND", "shift not found"));
        if (staffScheduleRepository.countByShiftId(id) > 0) {
            throw new BizException("SHIFT_IN_USE", "shift is referenced by schedules and cannot be deleted");
        }
        shiftDefinitionRepository.delete(entity);
        writeAudit("SHIFT_DELETE", "SHIFT", id, entity.getShiftName(), "{\"impactCount\":1}");
    }

    public List<ShiftTemplateEntity> listTemplates() {
        return shiftTemplateRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public ShiftTemplateEntity saveTemplate(Long id, String templateName, String descriptionText, String contentJson, Boolean enabled) {
        if (templateName == null || templateName.isBlank()) {
            throw new BizException("SHIFT_TEMPLATE_NAME_REQUIRED", "模板名称不能为空");
        }
        ShiftTemplateEntity entity = id == null
            ? new ShiftTemplateEntity()
            : shiftTemplateRepository.findById(id).orElseThrow(() -> new BizException("SHIFT_TEMPLATE_NOT_FOUND", "排班模板不存在"));
        entity.setTemplateName(templateName.trim());
        entity.setDescriptionText(descriptionText);
        entity.setContentJson(contentJson == null ? "[]" : contentJson);
        if (enabled != null) {
            entity.setEnabled(enabled);
        }
        ShiftTemplateEntity saved = shiftTemplateRepository.save(entity);
        writeAudit("SHIFT_TEMPLATE_SAVE", "SHIFT_TEMPLATE", saved.getId(), saved.getTemplateName(), "{\"impactCount\":1}");
        return saved;
    }

    public ScheduleRuleEntity getRule() {
        return scheduleRuleRepository.findAll(PageRequest.of(0, 1, Sort.by(Sort.Direction.DESC, "id")))
            .stream().findFirst().orElseGet(() -> {
                ScheduleRuleEntity entity = new ScheduleRuleEntity();
                return scheduleRuleRepository.save(entity);
            });
    }

    @Transactional
    public ScheduleRuleEntity saveRule(Integer maxWeeklyMinutes, Integer maxConsecutiveWorkDays,
        Integer minShiftIntervalMinutes, Boolean allowHolidayAutoSkip) {
        ScheduleRuleEntity entity = getRule();
        if (maxWeeklyMinutes != null) entity.setMaxWeeklyMinutes(maxWeeklyMinutes);
        if (maxConsecutiveWorkDays != null) entity.setMaxConsecutiveWorkDays(maxConsecutiveWorkDays);
        if (minShiftIntervalMinutes != null) entity.setMinShiftIntervalMinutes(minShiftIntervalMinutes);
        if (allowHolidayAutoSkip != null) entity.setAllowHolidayAutoSkip(allowHolidayAutoSkip);
        ScheduleRuleEntity saved = scheduleRuleRepository.save(entity);
        writeAudit("SCHEDULE_RULE_SAVE", "SCHEDULE_RULE", saved.getId(), "排班规则", "{\"impactCount\":1}");
        return saved;
    }

    public List<HolidayConfigEntity> listHolidays(LocalDate from, LocalDate to) {
        LocalDate f = from == null ? LocalDate.now().minusMonths(1) : from;
        LocalDate t = to == null ? LocalDate.now().plusMonths(3) : to;
        return holidayConfigRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(f, t);
    }

    @Transactional
    public HolidayConfigEntity saveHoliday(LocalDate holidayDate, String holidayName, String holidayType, Boolean enabled) {
        if (holidayDate == null) {
            throw new BizException("HOLIDAY_DATE_REQUIRED", "节假日日期不能为空");
        }
        HolidayConfigEntity entity = holidayConfigRepository.findByHolidayDateBetweenOrderByHolidayDateAsc(holidayDate, holidayDate)
            .stream().findFirst().orElseGet(HolidayConfigEntity::new);
        entity.setHolidayDate(holidayDate);
        entity.setHolidayName(holidayName == null ? "节假日" : holidayName.trim());
        entity.setHolidayType(holidayType == null ? "STATUTORY" : holidayType.trim().toUpperCase());
        if (enabled != null) {
            entity.setEnabled(enabled);
        }
        HolidayConfigEntity saved = holidayConfigRepository.save(entity);
        writeAudit("HOLIDAY_SAVE", "HOLIDAY", saved.getId(), saved.getHolidayName(), "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public int deleteHolidays(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new BizException("HOLIDAY_IDS_REQUIRED", "holiday ids is required");
        }
        List<Long> validIds = ids.stream().filter(id -> id != null && id > 0).distinct().toList();
        if (validIds.isEmpty()) {
            throw new BizException("HOLIDAY_IDS_INVALID", "holiday ids is invalid");
        }
        List<HolidayConfigEntity> rows = holidayConfigRepository.findAllById(validIds);
        if (rows.isEmpty()) {
            return 0;
        }
        holidayConfigRepository.deleteAllByIdInBatch(rows.stream().map(HolidayConfigEntity::getId).toList());
        writeAudit("HOLIDAY_DELETE", "HOLIDAY", null, "节假日批量删除", "{\"impactCount\":" + rows.size() + "}");
        return rows.size();
    }

    public List<Map<String, Object>> calendar(LocalDate from, LocalDate to, Long staffId) {
        LocalDate f = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate t = to == null ? f.plusMonths(1).minusDays(1) : to;
        List<StaffScheduleEntity> rows = staffId == null
            ? staffScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAsc(f, t)
            : staffScheduleRepository.findByStaffIdAndScheduleDateBetweenOrderByScheduleDateAsc(staffId, f, t);
        Map<Long, ShiftDefinitionEntity> shiftMap = shiftDefinitionRepository.findAllById(rows.stream().map(StaffScheduleEntity::getShiftId).distinct().toList())
            .stream().collect(java.util.stream.Collectors.toMap(ShiftDefinitionEntity::getId, v -> v));
        Map<Long, String> staffNameMap = userRepository.findAllById(rows.stream().map(StaffScheduleEntity::getStaffId).distinct().toList())
            .stream().collect(java.util.stream.Collectors.toMap(com.onecommunity.property.domain.entity.UserEntity::getId,
                com.onecommunity.property.domain.entity.UserEntity::getName));
        return rows.stream().map(row -> {
            Map<String, Object> item = new HashMap<>();
            item.put("id", row.getId());
            item.put("staffId", row.getStaffId());
            item.put("staffName", staffNameMap.getOrDefault(row.getStaffId(), "员工#" + row.getStaffId()));
            item.put("scheduleDate", row.getScheduleDate());
            item.put("shiftId", row.getShiftId());
            item.put("shiftName", shiftMap.get(row.getShiftId()) == null ? "-" : shiftMap.get(row.getShiftId()).getShiftName());
            item.put("locked", row.isLocked());
            item.put("status", row.getStatus());
            item.put("overtimeMinutes", row.getOvertimeMinutes());
            item.put("noteText", row.getNoteText());
            return item;
        }).toList();
    }

    @Transactional
    public StaffScheduleEntity assign(Long staffId, LocalDate scheduleDate, Long shiftId, Long operatorId, String noteText) {
        if (staffId == null || scheduleDate == null || shiftId == null) {
            throw new BizException("SCHEDULE_ASSIGN_INVALID", "人员、日期、班次不能为空");
        }
        ShiftDefinitionEntity shift = shiftDefinitionRepository.findById(shiftId)
            .orElseThrow(() -> new BizException("SHIFT_NOT_FOUND", "班次不存在"));
        StaffScheduleEntity entity = staffScheduleRepository.findByStaffIdAndScheduleDate(staffId, scheduleDate).orElseGet(StaffScheduleEntity::new);
        if (entity.getId() != null && entity.isLocked()) {
            throw new BizException("SCHEDULE_LOCKED", "排班已锁定，无法修改");
        }
        validateRule(staffId, scheduleDate, shift);
        entity.setStaffId(staffId);
        entity.setScheduleDate(scheduleDate);
        entity.setShiftId(shiftId);
        entity.setAssignedBy(operatorId);
        entity.setStatus("PUBLISHED");
        entity.setNoteText(noteText);
        StaffScheduleEntity saved = staffScheduleRepository.save(entity);
        reminderService.create(
            staffId,
            "SCHEDULE_PUBLISHED",
            "您有新的排班安排",
            "排班日期：" + scheduleDate + "，班次：" + shift.getShiftName(),
            "SCHEDULE",
            saved.getId()
        );
        writeAudit("SCHEDULE_ASSIGN", "SCHEDULE", saved.getId(), "staffId=" + staffId, "{\"impactCount\":1}", operatorId);
        return saved;
    }

    @Transactional
    public StaffScheduleEntity updateSchedule(Long id, Long staffId, LocalDate scheduleDate, Long shiftId, Long operatorId, String noteText) {
        if (id == null || staffId == null || scheduleDate == null || shiftId == null) {
            throw new BizException("SCHEDULE_UPDATE_INVALID", "id/staffId/scheduleDate/shiftId are required");
        }
        StaffScheduleEntity entity = staffScheduleRepository.findById(id)
            .orElseThrow(() -> new BizException("SCHEDULE_NOT_FOUND", "schedule not found"));
        if (entity.isLocked()) {
            throw new BizException("SCHEDULE_LOCKED", "schedule is locked");
        }
        ShiftDefinitionEntity shift = shiftDefinitionRepository.findById(shiftId)
            .orElseThrow(() -> new BizException("SHIFT_NOT_FOUND", "shift not found"));
        Optional<StaffScheduleEntity> duplicated = staffScheduleRepository.findByStaffIdAndScheduleDate(staffId, scheduleDate);
        if (duplicated.isPresent() && !duplicated.get().getId().equals(id)) {
            throw new BizException("SCHEDULE_DUPLICATED", "staff already has schedule on this date");
        }
        validateRule(staffId, scheduleDate, shift);
        entity.setStaffId(staffId);
        entity.setScheduleDate(scheduleDate);
        entity.setShiftId(shiftId);
        entity.setAssignedBy(operatorId);
        entity.setNoteText(noteText);
        entity.setStatus("PUBLISHED");
        StaffScheduleEntity saved = staffScheduleRepository.save(entity);
        writeAudit("SCHEDULE_UPDATE", "SCHEDULE", saved.getId(), "staffId=" + staffId, "{\"impactCount\":1}", operatorId);
        return saved;
    }

    @Transactional
    public void deleteSchedule(Long id, Long operatorId) {
        if (id == null) {
            throw new BizException("SCHEDULE_ID_REQUIRED", "schedule id is required");
        }
        StaffScheduleEntity entity = staffScheduleRepository.findById(id)
            .orElseThrow(() -> new BizException("SCHEDULE_NOT_FOUND", "schedule not found"));
        if (entity.isLocked()) {
            throw new BizException("SCHEDULE_LOCKED", "schedule is locked");
        }
        staffScheduleRepository.delete(entity);
        writeAudit("SCHEDULE_DELETE", "SCHEDULE", id, "staffId=" + entity.getStaffId(), "{\"impactCount\":1}", operatorId);
    }

    @Transactional
    public Map<String, Object> batchAssign(List<Long> staffIds, LocalDate scheduleDate, Long shiftId, Long operatorId) {
        if (staffIds == null || staffIds.isEmpty()) {
            throw new BizException("SCHEDULE_BATCH_EMPTY", "请选择员工");
        }
        int success = 0;
        List<String> errors = new ArrayList<>();
        for (Long staffId : staffIds.stream().distinct().toList()) {
            try {
                assign(staffId, scheduleDate, shiftId, operatorId, null);
                success++;
            } catch (Exception ex) {
                errors.add("staffId=" + staffId + ": " + ex.getMessage());
            }
        }
        writeAudit("SCHEDULE_BATCH_ASSIGN", "SCHEDULE", null, "batch", "{\"impactCount\":" + success + "}", operatorId);
        return Map.of("successCount", success, "errorCount", errors.size(), "errors", errors);
    }

    @Transactional
    public StaffScheduleEntity markOvertime(Long scheduleId, Integer overtimeMinutes, Long operatorId, String noteText) {
        StaffScheduleEntity schedule = staffScheduleRepository.findById(scheduleId)
            .orElseThrow(() -> new BizException("SCHEDULE_NOT_FOUND", "排班记录不存在"));
        if (schedule.isLocked()) {
            throw new BizException("SCHEDULE_LOCKED", "排班已锁定，无法修改");
        }
        schedule.setOvertimeMinutes(overtimeMinutes == null ? 0 : Math.max(0, overtimeMinutes));
        if (noteText != null && !noteText.isBlank()) {
            schedule.setNoteText(noteText.trim());
        }
        StaffScheduleEntity saved = staffScheduleRepository.save(schedule);
        writeAudit("SCHEDULE_OVERTIME_MARK", "SCHEDULE", saved.getId(), "staffId=" + saved.getStaffId(), "{\"impactCount\":1}", operatorId);
        return saved;
    }

    @Transactional
    public Map<String, Object> copyWeek(LocalDate fromWeekStart, LocalDate toWeekStart, Long operatorId) {
        if (fromWeekStart == null || toWeekStart == null) {
            throw new BizException("SCHEDULE_COPY_INVALID", "复制周起始日期不能为空");
        }
        LocalDate fromEnd = fromWeekStart.plusDays(6);
        List<StaffScheduleEntity> source = staffScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAsc(fromWeekStart, fromEnd);
        int copied = 0;
        for (StaffScheduleEntity row : source) {
            LocalDate targetDate = toWeekStart.plusDays(java.time.temporal.ChronoUnit.DAYS.between(fromWeekStart, row.getScheduleDate()));
            assign(row.getStaffId(), targetDate, row.getShiftId(), operatorId, row.getNoteText());
            copied++;
        }
        writeAudit("SCHEDULE_COPY_WEEK", "SCHEDULE", null, "copyWeek", "{\"impactCount\":" + copied + "}", operatorId);
        return Map.of("copiedCount", copied);
    }

    @Transactional
    public int lockHistory(LocalDate lockBeforeDate, String reason, Long operatorId) {
        LocalDate threshold = lockBeforeDate == null ? LocalDate.now().minusDays(1) : lockBeforeDate;
        List<StaffScheduleEntity> rows = staffScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAsc(LocalDate.of(2000, 1, 1), threshold);
        int count = 0;
        for (StaffScheduleEntity row : rows) {
            if (!row.isLocked()) {
                row.setLocked(true);
                row.setLockReason(reason == null ? "历史排班锁定" : reason);
                staffScheduleRepository.save(row);
                count++;
            }
        }
        writeAudit("SCHEDULE_LOCK", "SCHEDULE", null, "lock", "{\"impactCount\":" + count + "}", operatorId);
        return count;
    }

    @Transactional
    public ShiftSwapRequestEntity requestSwap(Long fromStaffId, Long toStaffId, Long fromScheduleId, Long toScheduleId, String reason) {
        ShiftSwapRequestEntity entity = new ShiftSwapRequestEntity();
        entity.setFromStaffId(fromStaffId);
        entity.setToStaffId(toStaffId);
        entity.setFromScheduleId(fromScheduleId);
        entity.setToScheduleId(toScheduleId);
        entity.setReasonText(reason);
        entity.setStatus("PENDING");
        ShiftSwapRequestEntity saved = shiftSwapRequestRepository.save(entity);
        writeAudit("SWAP_REQUEST", "SWAP_REQUEST", saved.getId(), "swap", "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public ShiftSwapRequestEntity reviewSwap(Long requestId, String status, Long reviewerId, String note) {
        ShiftSwapRequestEntity request = shiftSwapRequestRepository.findById(requestId)
            .orElseThrow(() -> new BizException("SWAP_REQUEST_NOT_FOUND", "调班申请不存在"));
        String next = status == null ? "REJECTED" : status.trim().toUpperCase();
        if (!Set.of("APPROVED", "REJECTED").contains(next)) {
            throw new BizException("SWAP_REVIEW_STATUS_INVALID", "审批状态仅支持 APPROVED 或 REJECTED");
        }
        request.setStatus(next);
        request.setReviewerId(reviewerId);
        request.setReviewedAt(Instant.now());
        if ("APPROVED".equals(next)) {
            StaffScheduleEntity from = staffScheduleRepository.findById(request.getFromScheduleId())
                .orElseThrow(() -> new BizException("SCHEDULE_NOT_FOUND", "原排班记录不存在"));
            StaffScheduleEntity to = staffScheduleRepository.findById(request.getToScheduleId())
                .orElseThrow(() -> new BizException("SCHEDULE_NOT_FOUND", "目标排班记录不存在"));
            Long fromStaffId = from.getStaffId();
            from.setStaffId(to.getStaffId());
            to.setStaffId(fromStaffId);
            staffScheduleRepository.save(from);
            staffScheduleRepository.save(to);
        }
        ShiftSwapRequestEntity saved = shiftSwapRequestRepository.save(request);
        writeAudit("SWAP_REVIEW", "SWAP_REQUEST", saved.getId(), note, "{\"impactCount\":1}", reviewerId);
        reminderService.createBatch(
            List.of(saved.getFromStaffId(), saved.getToStaffId()),
            "SWAP_REVIEW",
            "调班申请结果通知",
            "调班申请已" + ("APPROVED".equals(saved.getStatus()) ? "通过" : "驳回"),
            "SWAP_REQUEST",
            saved.getId()
        );
        return saved;
    }

    public PagedResponse<ShiftSwapRequestEntity> listSwapRequests(String status, int page, int size) {
        PageRequest pageable = PageRequest.of(
            Math.max(page, 0),
            Math.min(Math.max(size, 1), 200),
            Sort.by(Sort.Direction.DESC, "createdAt")
        );
        Page<ShiftSwapRequestEntity> result;
        if (status == null || status.isBlank()) {
            result = shiftSwapRequestRepository.findAll(pageable);
        } else {
            result = shiftSwapRequestRepository.findByStatusOrderByCreatedAtDesc(
                status.trim().toUpperCase(),
                pageable
            );
        }
        return new PagedResponse<>(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isFirst(),
            result.isLast()
        );
    }

    @Transactional
    public AttendanceRecordEntity checkInOut(Long staffId, LocalDate attendanceDate, String type, String location) {
        if (staffId == null || attendanceDate == null) {
            throw new BizException("ATTENDANCE_INVALID", "人员和考勤日期不能为空");
        }
        AttendanceRecordEntity record = attendanceRecordRepository.findByStaffIdAndAttendanceDate(staffId, attendanceDate)
            .orElseGet(() -> {
                AttendanceRecordEntity row = new AttendanceRecordEntity();
                row.setStaffId(staffId);
                row.setAttendanceDate(attendanceDate);
                return row;
            });

        Instant now = Instant.now();
        if ("CHECK_IN".equalsIgnoreCase(type)) {
            record.setCheckInAt(now);
            record.setCheckInLocation(location);
        } else if ("CHECK_OUT".equalsIgnoreCase(type)) {
            record.setCheckOutAt(now);
            record.setCheckOutLocation(location);
            if (record.getCheckInAt() != null) {
                long minutes = Duration.between(record.getCheckInAt(), record.getCheckOutAt()).toMinutes();
                record.setWorkMinutes((int) Math.max(minutes, 0));
            }
        } else {
            throw new BizException("ATTENDANCE_TYPE_INVALID", "考勤类型仅支持 CHECK_IN 或 CHECK_OUT");
        }
        AttendanceRecordEntity saved = attendanceRecordRepository.save(record);
        writeAudit("ATTENDANCE_" + type.toUpperCase(), "ATTENDANCE", saved.getId(), "staffId=" + staffId, "{\"impactCount\":1}");
        return saved;
    }

    public List<AttendanceRecordEntity> listAttendance(LocalDate from, LocalDate to, Long staffId) {
        LocalDate f = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate t = to == null ? LocalDate.now() : to;
        return staffId == null
            ? attendanceRecordRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(f, t)
            : attendanceRecordRepository.findByStaffIdAndAttendanceDateBetweenOrderByAttendanceDateAsc(staffId, f, t);
    }

    @Transactional
    public AttendanceRecordEntity updateAttendance(Long id, Instant checkInAt, Instant checkOutAt, String checkInLocation,
        String checkOutLocation, String status, String abnormalReason, Integer overtimeMinutes, Long operatorId) {
        AttendanceRecordEntity entity = attendanceRecordRepository.findById(id)
            .orElseThrow(() -> new BizException("ATTENDANCE_NOT_FOUND", "attendance not found"));

        if (checkInAt != null) {
            entity.setCheckInAt(checkInAt);
        }
        if (checkOutAt != null) {
            entity.setCheckOutAt(checkOutAt);
        }
        if (checkInLocation != null) {
            entity.setCheckInLocation(checkInLocation.trim());
        }
        if (checkOutLocation != null) {
            entity.setCheckOutLocation(checkOutLocation.trim());
        }
        if (status != null && !status.isBlank()) {
            entity.setStatus(status.trim().toUpperCase());
        }
        if (abnormalReason != null) {
            entity.setAbnormalReason(abnormalReason.trim());
        }
        if (overtimeMinutes != null) {
            entity.setOvertimeMinutes(Math.max(0, overtimeMinutes));
        }
        if (entity.getCheckInAt() != null && entity.getCheckOutAt() != null) {
            long minutes = Duration.between(entity.getCheckInAt(), entity.getCheckOutAt()).toMinutes();
            entity.setWorkMinutes((int) Math.max(minutes, 0));
        }

        AttendanceRecordEntity saved = attendanceRecordRepository.save(entity);
        writeAudit("ATTENDANCE_UPDATE", "ATTENDANCE", saved.getId(), "staffId=" + saved.getStaffId(), "{\"impactCount\":1}", operatorId);
        return saved;
    }

    public Map<String, Object> exportAttendanceCsv(LocalDate from, LocalDate to, Long staffId) {
        LocalDate f = from == null ? LocalDate.now().minusDays(30) : from;
        LocalDate t = to == null ? LocalDate.now() : to;
        List<AttendanceRecordEntity> rows = listAttendance(f, t, staffId);
        StringBuilder csv = new StringBuilder();
        csv.append("ID,员工ID,考勤日期,签到时间,签退时间,签到地点,签退地点,状态,异常原因,工时(分钟),加班(分钟)\n");
        for (AttendanceRecordEntity row : rows) {
            csv.append(row.getId()).append(',')
                .append(row.getStaffId()).append(',')
                .append(row.getAttendanceDate()).append(',')
                .append(safeCsv(row.getCheckInAt())).append(',')
                .append(safeCsv(row.getCheckOutAt())).append(',')
                .append(safeCsv(row.getCheckInLocation())).append(',')
                .append(safeCsv(row.getCheckOutLocation())).append(',')
                .append(safeCsv(row.getStatus())).append(',')
                .append(safeCsv(row.getAbnormalReason())).append(',')
                .append(row.getWorkMinutes()).append(',')
                .append(row.getOvertimeMinutes()).append('\n');
        }
        String fileName = "attendance_" + f + "_" + t + ".csv";
        return Map.of("fileName", fileName, "content", csv.toString());
    }

    @Transactional
    public LeaveRequestEntity submitLeave(Long staffId, String leaveType, Instant startAt, Instant endAt, String reasonText) {
        if (staffId == null || startAt == null || endAt == null || !endAt.isAfter(startAt)) {
            throw new BizException("LEAVE_REQUEST_INVALID", "请假时间范围不合法");
        }
        LeaveRequestEntity entity = new LeaveRequestEntity();
        entity.setStaffId(staffId);
        entity.setLeaveType(leaveType == null ? "PERSONAL" : leaveType.trim().toUpperCase());
        entity.setStartAt(startAt);
        entity.setEndAt(endAt);
        entity.setReasonText(reasonText);
        entity.setStatus("PENDING");
        LeaveRequestEntity saved = leaveRequestRepository.save(entity);
        writeAudit("LEAVE_SUBMIT", "LEAVE", saved.getId(), "staffId=" + staffId, "{\"impactCount\":1}");
        return saved;
    }

    @Transactional
    public LeaveRequestEntity reviewLeave(Long requestId, String status, Long reviewerId, String note) {
        LeaveRequestEntity entity = leaveRequestRepository.findById(requestId)
            .orElseThrow(() -> new BizException("LEAVE_REQUEST_NOT_FOUND", "请假申请不存在"));
        String next = status == null ? "REJECTED" : status.trim().toUpperCase();
        if (!Set.of("APPROVED", "REJECTED").contains(next)) {
            throw new BizException("LEAVE_REVIEW_STATUS_INVALID", "审批状态仅支持 APPROVED 或 REJECTED");
        }
        entity.setStatus(next);
        entity.setReviewerId(reviewerId);
        entity.setReviewedAt(Instant.now());
        LeaveRequestEntity saved = leaveRequestRepository.save(entity);
        reminderService.create(
            saved.getStaffId(),
            "LEAVE_REVIEW",
            "请假审批结果通知",
            "您的请假申请已" + ("APPROVED".equals(saved.getStatus()) ? "通过" : "驳回"),
            "LEAVE",
            saved.getId()
        );
        writeAudit("LEAVE_REVIEW", "LEAVE", saved.getId(), note, "{\"impactCount\":1}", reviewerId);
        return saved;
    }

    public PagedResponse<LeaveRequestEntity> listLeaves(int page, int size) {
        return listLeaves(null, null, null, null, page, size);
    }

    public PagedResponse<LeaveRequestEntity> listLeaves(String status, Long staffId, Instant from, Instant to, int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = leaveRequestRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), status.trim().toUpperCase()));
            }
            if (staffId != null) {
                predicates.add(cb.equal(root.get("staffId"), staffId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("startAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("endAt"), to));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
        return new PagedResponse<>(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isFirst(),
            result.isLast()
        );
    }

    public Map<String, Object> leaveStatistics(String period, LocalDate anchorDate, String status) {
        String normalizedPeriod = normalizePeriod(period);
        LocalDate anchor = anchorDate == null ? LocalDate.now() : anchorDate;
        LocalDate[] range = resolveLeaveStatsRange(normalizedPeriod, anchor);
        List<LeaveRequestEntity> leaves = listLeavesByStartAt(range[0], range[1]);
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            leaves = leaves.stream()
                .filter(row -> normalizedStatus.equalsIgnoreCase(row.getStatus()))
                .toList();
        }

        Map<Long, Long> leaveCountByStaff = new HashMap<>();
        for (LeaveRequestEntity leave : leaves) {
            leaveCountByStaff.put(leave.getStaffId(), leaveCountByStaff.getOrDefault(leave.getStaffId(), 0L) + 1);
        }

        List<Map<String, Object>> staffLeaveCount = leaveCountByStaff.entrySet().stream()
            .sorted(Map.Entry.<Long, Long>comparingByValue(Comparator.reverseOrder())
                .thenComparing(Map.Entry.comparingByKey()))
            .map(entry -> {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("staffId", entry.getKey());
                item.put("leaveCount", entry.getValue());
                return item;
            })
            .toList();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("period", normalizedPeriod);
        payload.put("from", range[0]);
        payload.put("to", range[1]);
        payload.put("totalLeaveCount", leaves.size());
        payload.put("staffLeaveCount", staffLeaveCount);
        return payload;
    }

    public PagedResponse<MessageReminderEntity> listReminders(Long userId, String remindType, Boolean readFlag, Instant from, Instant to,
        int page, int size) {
        var pageable = PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 200), Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = messageReminderRepository.findAll((root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (userId != null) {
                predicates.add(cb.equal(root.get("userId"), userId));
            }
            if (remindType != null && !remindType.isBlank()) {
                predicates.add(cb.equal(root.get("remindType"), remindType.trim().toUpperCase()));
            }
            if (readFlag != null) {
                predicates.add(cb.equal(root.get("readFlag"), readFlag));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        }, pageable);
        return new PagedResponse<>(
            result.getContent(),
            result.getNumber(),
            result.getSize(),
            result.getTotalElements(),
            result.getTotalPages(),
            result.isFirst(),
            result.isLast()
        );
    }

    @Transactional
    public int sendBatchReminders(List<Long> userIds, String remindType, String title, String contentText, String refType, Long refId) {
        if (title == null || title.isBlank()) {
            throw new BizException("REMINDER_TITLE_REQUIRED", "title is required");
        }
        if (contentText == null || contentText.isBlank()) {
            throw new BizException("REMINDER_CONTENT_REQUIRED", "contentText is required");
        }
        String type = (remindType == null || remindType.isBlank()) ? "MANUAL_NOTIFY" : remindType.trim().toUpperCase();
        String ref = (refType == null || refType.isBlank()) ? "MANUAL" : refType.trim().toUpperCase();
        return reminderService.createBatch(userIds, type, title.trim(), contentText.trim(), ref, refId);
    }

    public Map<String, Object> statistics(LocalDate from, LocalDate to) {
        LocalDate f = from == null ? LocalDate.now().withDayOfMonth(1) : from;
        LocalDate t = to == null ? LocalDate.now() : to;
        List<AttendanceRecordEntity> attendance = attendanceRecordRepository.findByAttendanceDateBetweenOrderByAttendanceDateAsc(f, t);
        List<LeaveRequestEntity> leaves = listLeavesByStartAt(f, t);

        long totalAttendance = attendance.size();
        long normalAttendance = attendance.stream().filter(v -> "NORMAL".equalsIgnoreCase(v.getStatus())).count();
        long totalWorkMinutes = attendance.stream().mapToLong(AttendanceRecordEntity::getWorkMinutes).sum();
        long totalOvertimeMinutes = attendance.stream().mapToLong(AttendanceRecordEntity::getOvertimeMinutes).sum();

        Map<String, Long> leaveTypeCount = new LinkedHashMap<>();
        for (LeaveRequestEntity leave : leaves) {
            leaveTypeCount.put(leave.getLeaveType(), leaveTypeCount.getOrDefault(leave.getLeaveType(), 0L) + 1);
        }

        List<Map<String, Object>> conflicts = detectConflicts(f, t);

        Map<String, Object> payload = new HashMap<>();
        payload.put("attendanceRate", totalAttendance == 0 ? 0D : (double) normalAttendance / totalAttendance);
        payload.put("totalWorkMinutes", totalWorkMinutes);
        payload.put("totalOvertimeMinutes", totalOvertimeMinutes);
        payload.put("leaveTypeCount", leaveTypeCount);
        payload.put("conflicts", conflicts);
        return payload;
    }

    private List<LeaveRequestEntity> listLeavesByStartAt(LocalDate from, LocalDate to) {
        return leaveRequestRepository.findByStartAtBetweenOrderByCreatedAtDesc(
            from.atStartOfDay(ZoneId.systemDefault()).toInstant(),
            to.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant()
        );
    }

    private String normalizePeriod(String period) {
        if (period == null || period.isBlank()) {
            return "MONTH";
        }
        String normalized = period.trim().toUpperCase();
        return Set.of("DAY", "WEEK", "MONTH", "YEAR").contains(normalized) ? normalized : "MONTH";
    }

    private LocalDate[] resolveLeaveStatsRange(String period, LocalDate anchorDate) {
        switch (period) {
            case "DAY":
                return new LocalDate[] { anchorDate, anchorDate };
            case "WEEK":
                LocalDate weekStart = anchorDate.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
                return new LocalDate[] { weekStart, weekStart.plusDays(6) };
            case "YEAR":
                return new LocalDate[] { anchorDate.withDayOfYear(1), anchorDate.withDayOfYear(anchorDate.lengthOfYear()) };
            case "MONTH":
            default:
                return new LocalDate[] { anchorDate.withDayOfMonth(1), anchorDate.withDayOfMonth(anchorDate.lengthOfMonth()) };
        }
    }

    @Transactional
    public int sendAttendanceReminders(LocalDate scheduleDate, int beforeMinutes) {
        LocalDate targetDate = scheduleDate == null ? LocalDate.now() : scheduleDate;
        int minutes = beforeMinutes <= 0 ? 30 : beforeMinutes;
        List<StaffScheduleEntity> rows = staffScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAsc(targetDate, targetDate);
        if (rows.isEmpty()) {
            return 0;
        }
        Map<Long, ShiftDefinitionEntity> shiftMap = shiftDefinitionRepository.findAllById(rows.stream().map(StaffScheduleEntity::getShiftId).distinct().toList())
            .stream().collect(java.util.stream.Collectors.toMap(ShiftDefinitionEntity::getId, v -> v));
        int sent = 0;
        for (StaffScheduleEntity row : rows) {
            ShiftDefinitionEntity shift = shiftMap.get(row.getShiftId());
            if (shift == null || shift.getStartTime() == null || row.isLocked()) {
                continue;
            }
            LocalDateTime shiftStartAt = LocalDateTime.of(targetDate, shift.getStartTime());
            LocalDateTime remindAt = shiftStartAt.minusMinutes(minutes);
            LocalDateTime now = LocalDateTime.now();
            if (now.isAfter(remindAt) && now.isBefore(shiftStartAt.plusMinutes(10))) {
                boolean exists = reminderService.existsRecent(
                    row.getStaffId(),
                    "ATTENDANCE_REMINDER",
                    "SCHEDULE",
                    row.getId(),
                    targetDate.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant()
                );
                if (exists) {
                    continue;
                }
                reminderService.create(
                    row.getStaffId(),
                    "ATTENDANCE_REMINDER",
                    "上班签到提醒",
                    "请在 " + shift.getStartTime() + " 前完成签到，班次：" + shift.getShiftName(),
                    "SCHEDULE",
                    row.getId()
                );
                sent++;
            }
        }
        return sent;
    }

    @Scheduled(cron = "0 */10 * * * ?")
    public void attendanceReminderJob() {
        sendAttendanceReminders(LocalDate.now(), 30);
    }

    public List<Map<String, Object>> detectConflicts(LocalDate from, LocalDate to) {
        List<StaffScheduleEntity> rows = staffScheduleRepository.findByScheduleDateBetweenOrderByScheduleDateAsc(from, to);
        Map<String, List<StaffScheduleEntity>> grouped = new HashMap<>();
        for (StaffScheduleEntity row : rows) {
            grouped.computeIfAbsent(row.getStaffId() + "-" + row.getScheduleDate(), k -> new ArrayList<>()).add(row);
        }
        List<Map<String, Object>> conflicts = new ArrayList<>();
        grouped.forEach((key, list) -> {
            if (list.size() > 1) {
                Map<String, Object> conflict = new HashMap<>();
                conflict.put("key", key);
                conflict.put("staffId", list.get(0).getStaffId());
                conflict.put("scheduleDate", list.get(0).getScheduleDate());
                conflict.put("reason", "同一人员同一天存在多个班次");
                conflict.put("scheduleIds", list.stream().map(StaffScheduleEntity::getId).toList());
                conflicts.add(conflict);
            }
        });
        return conflicts;
    }

    private void validateRule(Long staffId, LocalDate scheduleDate, ShiftDefinitionEntity shift) {
        ScheduleRuleEntity rule = getRule();
        if (rule.isAllowHolidayAutoSkip() && holidayConfigRepository.existsByHolidayDateAndEnabled(scheduleDate, true)) {
            throw new BizException("SCHEDULE_HOLIDAY_BLOCKED", "节假日配置为自动跳过，无法排班");
        }
        if (!shift.isRestDay()) {
            LocalDate weekStart = scheduleDate.minusDays(scheduleDate.getDayOfWeek().getValue() - 1L);
            LocalDate weekEnd = weekStart.plusDays(6);
            long weeklyCount = staffScheduleRepository.countByStaffIdAndScheduleDateBetweenAndShiftIdNot(
                staffId, weekStart, weekEnd, -1L);
            if ((weeklyCount + 1) * 8 * 60 > rule.getMaxWeeklyMinutes()) {
                throw new BizException("SCHEDULE_RULE_MAX_WEEKLY_HOURS", "超过每周最长工时限制");
            }
        }
    }

    private String safeCsv(Object value) {
        if (value == null) {
            return "";
        }
        String text = String.valueOf(value).replace("\"", "\"\"");
        if (text.contains(",") || text.contains("\"") || text.contains("\n")) {
            return "\"" + text + "\"";
        }
        return text;
    }

    private void writeAudit(String eventType, String targetType, Long targetId, String targetName, String extraJson) {
        writeAudit(eventType, targetType, targetId, targetName, extraJson, null);
    }

    private void writeAudit(String eventType, String targetType, Long targetId, String targetName, String extraJson, Long operatorId) {
        AuditWriteRequest audit = new AuditWriteRequest();
        Long actorId = operatorId != null && operatorId > 0 ? operatorId : operatorContextResolver.actorId();
        String actorName = operatorContextResolver.actorName();
        String actorRole = operatorContextResolver.actorRole();
        if (actorId != null) {
            audit.setActorId(actorId);
        }
        if (actorName != null) {
            audit.setActorName(actorName);
        }
        if (actorRole != null) {
            audit.setActorRole(actorRole);
        }
        audit.setModule("SCHEDULING");
        audit.setEventType(eventType);
        audit.setAction(eventType);
        audit.setTargetType(targetType);
        audit.setTargetId(targetId);
        audit.setTargetName(targetName);
        audit.setExtraJson(extraJson);
        auditService.record(audit);
    }
}
