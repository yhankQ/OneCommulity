package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.SystemConfigService;
import com.onecommunity.property.common.ApiResponse;
import com.onecommunity.property.controller.dto.SystemConfigRollbackRequest;
import com.onecommunity.property.controller.dto.SystemConfigSaveItemRequest;
import com.onecommunity.property.controller.dto.SystemConfigSaveRequest;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/system-config")
public class AdminSystemConfigController {

    private final SystemConfigService systemConfigService;

    public AdminSystemConfigController(SystemConfigService systemConfigService) {
        this.systemConfigService = systemConfigService;
    }

    @GetMapping("/groups")
    public ApiResponse<Object> groups() {
        return ApiResponse.ok(systemConfigService.groups());
    }

    @GetMapping("/items")
    public ApiResponse<Object> items(@RequestParam(name = "group", required = false) String group) {
        return ApiResponse.ok(systemConfigService.listItems(group));
    }

    @GetMapping("/history")
    public ApiResponse<Object> history(@RequestParam("configKey") String configKey) {
        return ApiResponse.ok(systemConfigService.listHistory(configKey));
    }

    @PostMapping("/items")
    public ApiResponse<Object> saveItems(@RequestBody SystemConfigSaveRequest request) {
        List<Map<String, Object>> payload = new ArrayList<>();
        if (request != null && request.getItems() != null) {
            for (SystemConfigSaveItemRequest item : request.getItems()) {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("configKey", item.getConfigKey());
                row.put("configGroup", item.getConfigGroup());
                row.put("valueType", item.getValueType());
                row.put("valueJson", item.getValueJson());
                row.put("enabled", item.getEnabled());
                row.put("remark", item.getRemark());
                payload.add(row);
            }
        }
        return ApiResponse.ok(systemConfigService.saveItems(payload));
    }

    @PostMapping("/publish")
    public ApiResponse<Map<String, Object>> publish() {
        systemConfigService.publish();
        return ApiResponse.ok(Map.of("published", true));
    }

    @PostMapping("/rollback")
    public ApiResponse<Object> rollback(@RequestBody SystemConfigRollbackRequest request) {
        long targetVersion = request == null || request.getVersionNo() == null ? 0L : request.getVersionNo();
        return ApiResponse.ok(systemConfigService.rollback(request == null ? null : request.getConfigKey(), targetVersion));
    }
}
