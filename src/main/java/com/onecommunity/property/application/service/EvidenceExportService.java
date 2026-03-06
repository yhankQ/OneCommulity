package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.domain.entity.EvidenceExportEntity;
import com.onecommunity.property.domain.entity.ImMessageEntity;
import com.onecommunity.property.domain.entity.ImSessionEntity;
import com.onecommunity.property.domain.entity.WorkOrderProcessLogEntity;
import com.onecommunity.property.repository.EvidenceExportRepository;
import com.onecommunity.property.repository.ImMessageRepository;
import com.onecommunity.property.repository.ImSessionRepository;
import com.onecommunity.property.repository.WorkOrderProcessLogRepository;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EvidenceExportService {

    private final ImSessionRepository imSessionRepository;
    private final ImMessageRepository imMessageRepository;
    private final WorkOrderProcessLogRepository processLogRepository;
    private final EvidenceExportRepository evidenceExportRepository;

    public EvidenceExportService(ImSessionRepository imSessionRepository, ImMessageRepository imMessageRepository,
        WorkOrderProcessLogRepository processLogRepository, EvidenceExportRepository evidenceExportRepository) {
        this.imSessionRepository = imSessionRepository;
        this.imMessageRepository = imMessageRepository;
        this.processLogRepository = processLogRepository;
        this.evidenceExportRepository = evidenceExportRepository;
    }

    @Transactional
    public Map<String, Object> export(Long workOrderId, Long operatorId) {
        List<WorkOrderProcessLogEntity> timeline = processLogRepository.findByWorkOrderIdOrderByCreatedAtAsc(workOrderId);
        List<ImMessageEntity> messages = imSessionRepository.findByWorkOrderId(workOrderId)
            .map(ImSessionEntity::getId)
            .map(imMessageRepository::findBySessionIdOrderByCreatedAtAsc)
            .orElse(List.of());

        // Unified export naming: use Chinese file name and Excel suffix.
        String fileName = "工单证据导出_工单" + workOrderId + "_" + Instant.now().toEpochMilli() + ".xlsx";
        EvidenceExportEntity export = new EvidenceExportEntity();
        export.setWorkOrderId(workOrderId);
        export.setOperatorId(operatorId);
        export.setExportScope("FULL");
        export.setFileUrl("s3://exports/" + fileName);
        export.setExportStatus("SUCCESS");
        export.setFileSize((long) (timeline.size() + messages.size()));
        export.setFinishedAt(Instant.now());
        evidenceExportRepository.save(export);

        Map<String, Object> payload = new HashMap<>();
        payload.put("workOrderId", workOrderId);
        payload.put("timeline", timeline);
        payload.put("messages", messages);
        payload.put("fileUrl", export.getFileUrl());
        payload.put("fileName", fileName);
        return payload;
    }

    public List<EvidenceExportEntity> list(Long workOrderId) {
        return evidenceExportRepository.findByWorkOrderIdOrderByCreatedAtDesc(workOrderId);
    }

    public EvidenceExportEntity detail(Long workOrderId, Long exportId) {
        return evidenceExportRepository.findByIdAndWorkOrderId(exportId, workOrderId)
            .orElseThrow(() -> new BizException("EVIDENCE_EXPORT_NOT_FOUND", "证据导出记录不存在"));
    }

    public Map<String, Object> download(Long workOrderId, Long exportId) {
        EvidenceExportEntity export = detail(workOrderId, exportId);
        return Map.of(
            "exportId", export.getId(),
            "workOrderId", export.getWorkOrderId(),
            "fileUrl", export.getFileUrl(),
            "status", export.getExportStatus());
    }
}
