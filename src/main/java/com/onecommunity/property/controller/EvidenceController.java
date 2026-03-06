package com.onecommunity.property.controller;

import com.onecommunity.property.application.service.EvidenceExportService;
import com.onecommunity.property.common.ApiResponse;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/work-orders")
public class EvidenceController {

    private final EvidenceExportService evidenceExportService;

    public EvidenceController(EvidenceExportService evidenceExportService) {
        this.evidenceExportService = evidenceExportService;
    }

    @PostMapping("/{id}/evidence-exports")
    public ApiResponse<Object> export(@PathVariable("id") Long id, @RequestBody Map<String, Long> payload) {
        Long operatorId = payload.getOrDefault("operatorId", 0L);
        return ApiResponse.ok(evidenceExportService.export(id, operatorId));
    }

    @GetMapping("/{id}/evidence-exports")
    public ApiResponse<Object> list(@PathVariable("id") Long id) {
        return ApiResponse.ok(evidenceExportService.list(id));
    }

    @GetMapping("/{id}/evidence-exports/{exportId}")
    public ApiResponse<Object> detail(@PathVariable("id") Long id, @PathVariable("exportId") Long exportId) {
        return ApiResponse.ok(evidenceExportService.detail(id, exportId));
    }

    @GetMapping("/{id}/evidence-exports/{exportId}/download")
    public ApiResponse<Object> download(@PathVariable("id") Long id, @PathVariable("exportId") Long exportId) {
        return ApiResponse.ok(evidenceExportService.download(id, exportId));
    }
}
