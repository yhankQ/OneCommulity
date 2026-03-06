package com.onecommunity.property.application.service.dashboard;

import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class DashboardLabelMapper {

    private static final Map<String, String> WORK_ORDER_CATEGORY_LABELS = Map.of(
        "REPAIR", "报修",
        "COMPLAINT", "投诉",
        "PRAISE", "表扬",
        "SUGGESTION", "建议",
        "HELP", "咨询"
    );

    private static final Map<String, String> WORK_ORDER_STATUS_LABELS = Map.of(
        "PENDING", "待受理",
        "ASSIGNED", "已指派",
        "IN_PROGRESS", "处理中",
        "COMPLETED", "已完成",
        "CLOSED", "已关闭"
    );

    private static final Map<String, String> FEEDBACK_TYPE_LABELS = Map.of(
        "COMPLAINT", "投诉",
        "SUGGESTION", "建议",
        "REPORT", "报事",
        "PRAISE", "表扬"
    );

    private static final Map<String, String> FEEDBACK_STATUS_LABELS = Map.of(
        "PENDING", "待受理",
        "ACCEPTED", "已受理",
        "PROCESSING", "处理中",
        "REPLIED", "已回复",
        "CLOSED", "已关闭",
        "REJECTED", "已驳回"
    );

    private static final Map<String, String> URGENCY_LABELS = Map.of(
        "NORMAL", "普通",
        "URGENT", "紧急",
        "VERY_URGENT", "非常紧急"
    );

    private static final Map<String, String> AUDIT_MODULE_LABELS = Map.of(
        "AUTH", "认证",
        "STAFF", "人员管理",
        "ROLE", "角色管理",
        "DEPARTMENT", "部门管理",
        "WORK_ORDER", "工单管理",
        "NOTICE", "公告管理",
        "EVAL_TAG", "评价标签",
        "SCHEDULING", "排班管理",
        "VEHICLE", "车辆管理",
        "PARKING", "车位与停车"
    );

    private static final Map<String, String> AUDIT_ACTION_LABELS = Map.ofEntries(
        Map.entry("LOGIN", "登录"),
        Map.entry("LOGIN_SUCCESS", "登录成功"),
        Map.entry("LOGIN_FAIL", "登录失败"),
        Map.entry("LOGOUT", "退出登录"),
        Map.entry("CREATE", "创建"),
        Map.entry("UPDATE", "更新"),
        Map.entry("DELETE", "删除"),
        Map.entry("EXPORT", "导出"),
        Map.entry("STATUS_CHANGE", "状态变更"),
        Map.entry("CLAIM", "认领"),
        Map.entry("ASSIGN", "指派"),
        Map.entry("BATCH_ASSIGN", "批量指派"),
        Map.entry("PROCESS", "处理"),
        Map.entry("COMPLETE", "完成"),
        Map.entry("EVALUATE", "评价"),
        Map.entry("EDIT_EVALUATION", "修改评价"),
        Map.entry("SCHEDULE_COPY_WEEK", "按周复制排班")
    );

    private static final Map<String, String> TARGET_TYPE_LABELS = Map.ofEntries(
        Map.entry("USER", "用户"),
        Map.entry("ROLE", "角色"),
        Map.entry("DEPARTMENT", "部门"),
        Map.entry("WORK_ORDER", "工单"),
        Map.entry("NOTICE", "公告"),
        Map.entry("SHIFT", "班次"),
        Map.entry("SCHEDULE", "排班"),
        Map.entry("SWAP_REQUEST", "调班申请")
    );

    private static final Map<String, String> RISK_LEVEL_LABELS = Map.of(
        "LOW", "低",
        "MEDIUM", "中",
        "HIGH", "高",
        "CRITICAL", "严重"
    );

    public Map<String, String> codeLabel(String code, String fallbackLabel) {
        return Map.of(
            "code", code == null ? "" : code,
            "label", fallbackLabel == null || fallbackLabel.isBlank() ? "-" : fallbackLabel
        );
    }

    public Map<String, String> workOrderCategory(String code) {
        return codeLabel(code, WORK_ORDER_CATEGORY_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> workOrderStatus(String code) {
        return codeLabel(code, WORK_ORDER_STATUS_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> feedbackType(String code) {
        return codeLabel(code, FEEDBACK_TYPE_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> feedbackStatus(String code) {
        return codeLabel(code, FEEDBACK_STATUS_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> urgency(String code) {
        return codeLabel(code, URGENCY_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> auditModule(String code) {
        return codeLabel(code, AUDIT_MODULE_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> auditAction(String code) {
        return codeLabel(code, AUDIT_ACTION_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> auditEventType(String code) {
        return codeLabel(code, AUDIT_ACTION_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> targetType(String code) {
        return codeLabel(code, TARGET_TYPE_LABELS.getOrDefault(code, code));
    }

    public Map<String, String> riskLevel(String code) {
        return codeLabel(code, RISK_LEVEL_LABELS.getOrDefault(code, code));
    }
}
