package com.onecommunity.property.common;

import java.util.Map;

public final class ErrorMessageResolver {

    private static final Map<String, String> CODE_TO_ZH = Map.ofEntries(
        Map.entry("INTERNAL_ERROR", "系统内部错误，请稍后重试"),
        Map.entry("INVALID_CREDENTIALS", "手机号或密码错误"),
        Map.entry("ACCOUNT_DISABLED", "账号已被禁用"),
        Map.entry("SUPER_ADMIN_PROTECTED", "超级管理员不可删除或禁用"),
        Map.entry("ROLE_NOT_ALLOWED", "当前账号无权执行该操作"),
        Map.entry("ADMIN_USER_NOT_FOUND", "管理员账号不存在"),
        Map.entry("OWNER_NOT_FOUND", "业主不存在"),
        Map.entry("STAFF_NOT_FOUND", "员工不存在"),
        Map.entry("STAFF_DELETED", "员工账号已删除"),
        Map.entry("WORK_ORDER_NOT_FOUND", "工单不存在"),
        Map.entry("WORK_ORDER_EVALUATION_NOT_FOUND", "工单评价不存在"),
        Map.entry("WORK_ORDER_EVALUATION_FORBIDDEN", "无权操作该工单评价"),
        Map.entry("WORK_ORDER_EVALUATION_EDIT_LIMIT", "评价仅允许修改一次"),
        Map.entry("WORK_ORDER_EVALUATION_EDIT_EXPIRED", "评价修改时间已过期"),
        Map.entry("WORK_ORDER_EVALUATION_STAR_INVALID", "评分必须在1到5星之间"),
        Map.entry("WORK_ORDER_EVALUATION_EMPTY", "请填写评价内容或选择评价标签"),
        Map.entry("WORK_ORDER_EVALUATION_TAG_INVALID", "评价标签无效或已停用"),
        Map.entry("WORK_ORDER_BATCH_ASSIGN_EMPTY", "请先选择需要批量指派的工单"),
        Map.entry("DUPLICATED_EVALUATION", "该工单已评价，不能重复提交"),
        Map.entry("INVALID_STATUS", "当前状态不允许执行该操作"),
        Map.entry("INVALID_ROLE", "角色信息无效"),
        Map.entry("ROLE_NOT_FOUND", "角色不存在或已禁用"),
        Map.entry("ROLE_DISABLED", "角色已禁用"),
        Map.entry("ROLE_CODE_EXISTS", "角色编码已存在"),
        Map.entry("ROLE_NAME_EXISTS", "角色名称已存在"),
        Map.entry("DEPARTMENT_NOT_FOUND", "部门不存在或已禁用"),
        Map.entry("DEPARTMENT_DISABLED", "部门已禁用"),
        Map.entry("DEPT_CODE_EXISTS", "部门编码已存在"),
        Map.entry("DEPT_NAME_EXISTS", "部门名称已存在"),
        Map.entry("WECHAT_OPEN_ID_ALREADY_USED", "该微信已绑定其他账号"),
        Map.entry("WECHAT_ALREADY_BOUND_TO_ANOTHER_OPEN_ID", "账号已绑定其他微信"),
        Map.entry("WECHAT_CODE_REQUIRED", "请提供微信登录凭证"),
        Map.entry("WECHAT_STATE_REQUIRED", "请提供微信登录状态参数"),
        Map.entry("WECHAT_STATE_INVALID", "微信登录状态已失效，请重新登录"),
        Map.entry("WECHAT_OAUTH_FAILED", "微信授权失败，请稍后重试"),
        Map.entry("WECHAT_CONFIG_MISSING", "微信登录配置缺失"),
        Map.entry("PASSWORD_NOT_SET", "账号尚未设置密码"),
        Map.entry("HASH_ERROR", "密码加密服务不可用"),
        Map.entry("NOTICE_NOT_FOUND", "公告不存在"),
        Map.entry("NOTICE_ATTACHMENT_EMPTY", "附件不能为空"),
        Map.entry("NOTICE_ATTACHMENT_SAVE_FAILED", "公告附件保存失败"),
        Map.entry("NOTICE_CANNOT_REVOKE", "仅已发布公告可撤回"),
        Map.entry("NOTICE_CANNOT_PUBLISH", "仅草稿公告可发布"),
        Map.entry("NOTICE_CANNOT_REPUBLISH", "仅已撤回或已过期公告可重发"),
        Map.entry("INVALID_NOTICE_STATUS", "公告状态不合法"),
        Map.entry("INVALID_NOTICE_LEVEL", "公告级别不合法"),
        Map.entry("INVALID_NOTICE_TIME", "公告结束时间必须晚于开始时间"),
        Map.entry("INVALID_RECEIPT_TYPE", "回执类型不合法"),
        Map.entry("SESSION_NOT_FOUND", "会话不存在"),
        Map.entry("SESSION_READ_ONLY", "当前会话为只读状态"),
        Map.entry("MESSAGE_BLOCKED", "消息包含高风险敏感词，发送失败"),
        Map.entry("ALERT_EVENT_NOT_FOUND", "告警事件不存在"),
        Map.entry("EVIDENCE_EXPORT_NOT_FOUND", "证据导出记录不存在"),
        Map.entry("WORK_ORDER_ATTACHMENT_REQUIRED", "请上传附件文件"),
        Map.entry("WORK_ORDER_ATTACHMENT_TOO_LARGE", "附件大小不能超过10MB"),
        Map.entry("WORK_ORDER_ATTACHMENT_READ_FAILED", "附件读取失败"),
        Map.entry("WORK_ORDER_ATTACHMENT_NOT_FOUND", "附件不存在"),
        Map.entry("WORK_ORDER_ATTACHMENT_ALREADY_BOUND", "附件已绑定到其他工单"),
        Map.entry("WORK_ORDER_ATTACHMENT_FORBIDDEN", "无权限访问附件"),
        Map.entry("WORK_ORDER_EVAL_TAG_DUPLICATED", "评价标签编码已存在"),
        Map.entry("WORK_ORDER_EVAL_TAG_NOT_FOUND", "评价标签不存在"),
        Map.entry("WORK_ORDER_EVAL_TAG_CODE_REQUIRED", "评价标签编码不能为空"),
        Map.entry("WORK_ORDER_EVAL_TAG_SENTIMENT_REQUIRED", "请选择评价标签类型"),
        Map.entry("WORK_ORDER_EVAL_TAG_SENTIMENT_INVALID", "评价标签类型仅支持好评或差评"),
        Map.entry("WORK_ORDER_RATING_STAFF_REQUIRED", "请选择员工后再查看评分趋势")
    );

    private ErrorMessageResolver() {
    }

    public static String resolve(String code, String fallbackMessage) {
        if (code == null || code.trim().isEmpty()) {
            return fallbackMessage == null || fallbackMessage.trim().isEmpty() ? "系统处理失败" : fallbackMessage;
        }
        return CODE_TO_ZH.getOrDefault(code, fallbackMessage == null || fallbackMessage.trim().isEmpty() ? "系统处理失败" : fallbackMessage);
    }
}
