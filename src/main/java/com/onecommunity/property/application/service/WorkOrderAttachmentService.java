package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.domain.entity.WorkOrderAttachmentEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.repository.WorkOrderAttachmentRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class WorkOrderAttachmentService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final WorkOrderAttachmentRepository attachmentRepository;
    private final WorkOrderRepository workOrderRepository;

    public WorkOrderAttachmentService(WorkOrderAttachmentRepository attachmentRepository,
        WorkOrderRepository workOrderRepository) {
        this.attachmentRepository = attachmentRepository;
        this.workOrderRepository = workOrderRepository;
    }

    public Map<String, Object> upload(MultipartFile file, Long uploaderId) {
        if (file == null || file.isEmpty()) {
            throw new BizException("WORK_ORDER_ATTACHMENT_REQUIRED", "attachment file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BizException("WORK_ORDER_ATTACHMENT_TOO_LARGE", "attachment exceeds 10MB limit");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BizException("WORK_ORDER_ATTACHMENT_READ_FAILED", "failed to read attachment");
        }

        String contentType = file.getContentType();
        if (contentType == null || contentType.isBlank()) {
            contentType = "application/octet-stream";
        }

        WorkOrderAttachmentEntity entity = new WorkOrderAttachmentEntity();
        entity.setUploaderId(uploaderId == null ? 0L : uploaderId);
        entity.setFileName(file.getOriginalFilename() == null ? "upload.bin" : file.getOriginalFilename());
        entity.setContentType(contentType);
        entity.setFileSize((long) bytes.length);
        entity.setFileData(bytes);
        WorkOrderAttachmentEntity saved = attachmentRepository.save(entity);

        return Map.of(
            "attachmentId", saved.getId(),
            "fileName", saved.getFileName(),
            "contentType", saved.getContentType(),
            "fileSize", saved.getFileSize(),
            "url", "/api/work-orders/attachments/" + saved.getId() + "/content"
        );
    }

    @Transactional
    public void bindToWorkOrder(Long workOrderId, Long ownerId, List<Long> attachmentIds) {
        if (attachmentIds == null || attachmentIds.isEmpty()) {
            return;
        }
        List<WorkOrderAttachmentEntity> attachments = attachmentRepository.findByIdIn(attachmentIds);
        if (attachments.size() != attachmentIds.size()) {
            throw new BizException("WORK_ORDER_ATTACHMENT_NOT_FOUND", "some attachments are not found");
        }
        for (WorkOrderAttachmentEntity attachment : attachments) {
            if (attachment.getWorkOrderId() != null && !attachment.getWorkOrderId().equals(workOrderId)) {
                throw new BizException("WORK_ORDER_ATTACHMENT_ALREADY_BOUND", "attachment is already bound to another work order");
            }
            if (attachment.getUploaderId() != null && ownerId != null
                && attachment.getUploaderId() > 0 && !attachment.getUploaderId().equals(ownerId)) {
                throw new BizException("WORK_ORDER_ATTACHMENT_FORBIDDEN", "attachment does not belong to current owner");
            }
            attachment.setWorkOrderId(workOrderId);
        }
        attachmentRepository.saveAll(attachments);
    }

    public WorkOrderAttachmentEntity get(Long attachmentId, Long requesterId) {
        if (requesterId == null || requesterId <= 0) {
            throw new BizException("WORK_ORDER_ATTACHMENT_FORBIDDEN", "requesterId is required");
        }
        WorkOrderAttachmentEntity attachment = attachmentRepository.findById(attachmentId)
            .orElseThrow(() -> new BizException("WORK_ORDER_ATTACHMENT_NOT_FOUND", "attachment not found"));
        if (attachment.getUploaderId() != null && attachment.getUploaderId().equals(requesterId)) {
            return attachment;
        }
        Long workOrderId = attachment.getWorkOrderId();
        if (workOrderId != null) {
            WorkOrderEntity workOrder = workOrderRepository.findById(workOrderId)
                .orElseThrow(() -> new BizException("WORK_ORDER_NOT_FOUND", "work order not found"));
            if (canAccessWorkOrder(workOrder, requesterId)) {
                return attachment;
            }
        }
        throw new BizException("WORK_ORDER_ATTACHMENT_FORBIDDEN", "no permission to access this attachment");
    }

    public List<Map<String, Object>> listByWorkOrder(Long workOrderId, Long requesterId) {
        if (requesterId == null || requesterId <= 0) {
            throw new BizException("WORK_ORDER_ATTACHMENT_FORBIDDEN", "requesterId is required");
        }
        WorkOrderEntity workOrder = workOrderRepository.findById(workOrderId)
            .orElseThrow(() -> new BizException("WORK_ORDER_NOT_FOUND", "work order not found"));
        if (!canAccessWorkOrder(workOrder, requesterId)) {
            throw new BizException("WORK_ORDER_ATTACHMENT_FORBIDDEN", "no permission to access attachments");
        }
        return attachmentRepository.findByWorkOrderIdOrderByIdAsc(workOrderId).stream()
            .map(attachment -> {
                Map<String, Object> item = new HashMap<>();
                item.put("attachmentId", attachment.getId());
                item.put("fileName", attachment.getFileName() == null ? "" : attachment.getFileName());
                item.put("contentType", attachment.getContentType() == null ? "application/octet-stream" : attachment.getContentType());
                item.put("fileSize", attachment.getFileSize() == null ? 0L : attachment.getFileSize());
                item.put("url",
                    "/api/work-orders/attachments/" + attachment.getId() + "/content?requesterId=" + requesterId);
                return item;
            })
            .collect(Collectors.toList());
    }

    private boolean canAccessWorkOrder(WorkOrderEntity workOrder, Long requesterId) {
        return requesterId.equals(workOrder.getOwnerId())
            || requesterId.equals(workOrder.getAcceptedBy())
            || requesterId.equals(workOrder.getAssignedBy());
    }
}
