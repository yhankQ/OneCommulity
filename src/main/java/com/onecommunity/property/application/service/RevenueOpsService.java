package com.onecommunity.property.application.service;

import com.onecommunity.property.common.BizException;
import com.onecommunity.property.controller.dto.PagedResponse;
import com.onecommunity.property.domain.entity.RevenueContractEntity;
import com.onecommunity.property.domain.entity.RevenueProjectEntity;
import com.onecommunity.property.domain.entity.RevenueReceivableEntity;
import com.onecommunity.property.domain.entity.RevenueReceiptEntity;
import com.onecommunity.property.domain.entity.RevenueResourcePointEntity;
import com.onecommunity.property.repository.RevenueContractRepository;
import com.onecommunity.property.repository.RevenueProjectRepository;
import com.onecommunity.property.repository.RevenueReceivableRepository;
import com.onecommunity.property.repository.RevenueReceiptRepository;
import com.onecommunity.property.repository.RevenueResourcePointRepository;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RevenueOpsService {

    private static final String BUSINESS_AD = "ADVERTISING";
    private static final String BUSINESS_VENUE = "VENUE_RENT";
    private static final ZoneId DEFAULT_ZONE = ZoneId.of("Asia/Shanghai");

    private final RevenueProjectRepository projectRepository;
    private final RevenueResourcePointRepository resourcePointRepository;
    private final RevenueContractRepository contractRepository;
    private final RevenueReceivableRepository receivableRepository;
    private final RevenueReceiptRepository receiptRepository;

    public RevenueOpsService(
        RevenueProjectRepository projectRepository,
        RevenueResourcePointRepository resourcePointRepository,
        RevenueContractRepository contractRepository,
        RevenueReceivableRepository receivableRepository,
        RevenueReceiptRepository receiptRepository
    ) {
        this.projectRepository = projectRepository;
        this.resourcePointRepository = resourcePointRepository;
        this.contractRepository = contractRepository;
        this.receivableRepository = receivableRepository;
        this.receiptRepository = receiptRepository;
    }

    public PagedResponse<RevenueProjectEntity> listProjects(String keyword, String businessType, String status, String area, int page, int size) {
        Specification<RevenueProjectEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (keyword != null && !keyword.isBlank()) {
                predicates.add(cb.like(root.get("projectName"), "%" + keyword.trim() + "%"));
            }
            if (businessType != null && !businessType.isBlank()) {
                predicates.add(cb.equal(root.get("businessType"), normalizeBusinessType(businessType)));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), normalizeProjectStatus(status)));
            }
            if (area != null && !area.isBlank()) {
                predicates.add(cb.or(
                    cb.like(root.get("areaName"), "%" + area.trim() + "%"),
                    cb.like(root.get("buildingName"), "%" + area.trim() + "%")
                ));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = projectRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    @Transactional
    public RevenueProjectEntity saveProject(
        Long id,
        String projectName,
        String businessType,
        String buildingName,
        String areaName,
        Long ownerUserId,
        String status,
        String remark
    ) {
        if (projectName == null || projectName.isBlank()) {
            throw new BizException("REVENUE_PROJECT_NAME_REQUIRED", "项目名称不能为空");
        }
        RevenueProjectEntity entity = id == null
            ? new RevenueProjectEntity()
            : projectRepository.findById(id).orElseThrow(() -> new BizException("REVENUE_PROJECT_NOT_FOUND", "经营项目不存在"));
        entity.setProjectName(projectName.trim());
        entity.setBusinessType(normalizeBusinessType(businessType));
        entity.setBuildingName(trimToNull(buildingName));
        entity.setAreaName(trimToNull(areaName));
        entity.setOwnerUserId(ownerUserId);
        entity.setStatus(status == null || status.isBlank() ? entity.getStatus() : normalizeProjectStatus(status));
        entity.setRemark(trimToNull(remark));
        entity.setUpdatedAt(Instant.now());
        return projectRepository.save(entity);
    }

    @Transactional
    public void deleteProject(Long id) {
        RevenueProjectEntity entity = projectRepository.findById(id)
            .orElseThrow(() -> new BizException("REVENUE_PROJECT_NOT_FOUND", "经营项目不存在"));
        if (resourcePointRepository.countByProjectId(entity.getId()) > 0) {
            throw new BizException("REVENUE_PROJECT_DELETE_FORBIDDEN", "该项目下存在资源点位，无法删除");
        }
        if (contractRepository.countByProjectId(entity.getId()) > 0) {
            throw new BizException("REVENUE_PROJECT_DELETE_FORBIDDEN", "该项目下存在合同，无法删除");
        }
        projectRepository.delete(entity);
    }

    public PagedResponse<RevenueResourcePointEntity> listResourcePoints(
        Long projectId,
        String keyword,
        String status,
        String rentableStatus,
        int page,
        int size
    ) {
        Specification<RevenueResourcePointEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(cb.like(root.get("pointCode"), like), cb.like(root.get("pointName"), like), cb.like(root.get("locationText"), like)));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), normalizeProjectStatus(status)));
            }
            if (rentableStatus != null && !rentableStatus.isBlank()) {
                predicates.add(cb.equal(root.get("rentableStatus"), normalizeRentableStatus(rentableStatus)));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = resourcePointRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    @Transactional
    public RevenueResourcePointEntity saveResourcePoint(
        Long id,
        Long projectId,
        String pointCode,
        String pointName,
        String locationText,
        String specText,
        BigDecimal unitPrice,
        String pricingStrategy,
        String rentableStatus,
        String status
    ) {
        if (projectId == null || projectId <= 0) {
            throw new BizException("REVENUE_PROJECT_REQUIRED", "项目不能为空");
        }
        requireProject(projectId);
        if (pointCode == null || pointCode.isBlank()) {
            throw new BizException("REVENUE_POINT_CODE_REQUIRED", "点位编码不能为空");
        }
        String normalizedCode = pointCode.trim().toUpperCase(Locale.ROOT);
        Optional<RevenueResourcePointEntity> existingByCode = resourcePointRepository.findByPointCode(normalizedCode);
        if (existingByCode.isPresent() && (id == null || !existingByCode.get().getId().equals(id))) {
            throw new BizException("REVENUE_POINT_CODE_EXISTS", "点位编码已存在");
        }
        RevenueResourcePointEntity entity = id == null
            ? new RevenueResourcePointEntity()
            : resourcePointRepository.findById(id).orElseThrow(() -> new BizException("REVENUE_POINT_NOT_FOUND", "资源点位不存在"));
        entity.setProjectId(projectId);
        entity.setPointCode(normalizedCode);
        entity.setPointName(trimToNull(pointName));
        entity.setLocationText(trimToNull(locationText));
        entity.setSpecText(trimToNull(specText));
        entity.setUnitPrice(unitPrice);
        entity.setPricingStrategy(trimToNull(pricingStrategy));
        entity.setRentableStatus(rentableStatus == null || rentableStatus.isBlank() ? entity.getRentableStatus() : normalizeRentableStatus(rentableStatus));
        entity.setStatus(status == null || status.isBlank() ? entity.getStatus() : normalizeProjectStatus(status));
        entity.setUpdatedAt(Instant.now());
        return resourcePointRepository.save(entity);
    }

    @Transactional
    public void deleteResourcePoint(Long id) {
        RevenueResourcePointEntity entity = resourcePointRepository.findById(id)
            .orElseThrow(() -> new BizException("REVENUE_POINT_NOT_FOUND", "资源点位不存在"));
        if (contractRepository.countByResourcePointId(entity.getId()) > 0) {
            throw new BizException("REVENUE_POINT_DELETE_FORBIDDEN", "该点位已有关联合同，无法删除");
        }
        resourcePointRepository.delete(entity);
    }

    public PagedResponse<RevenueContractEntity> listContracts(
        Long projectId,
        Long resourcePointId,
        String businessType,
        String status,
        String keyword,
        int page,
        int size
    ) {
        Specification<RevenueContractEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (projectId != null) {
                predicates.add(cb.equal(root.get("projectId"), projectId));
            }
            if (resourcePointId != null) {
                predicates.add(cb.equal(root.get("resourcePointId"), resourcePointId));
            }
            if (businessType != null && !businessType.isBlank()) {
                predicates.add(cb.equal(root.get("businessType"), normalizeBusinessType(businessType)));
            }
            if (status != null && !status.isBlank()) {
                predicates.add(cb.equal(root.get("status"), normalizeContractStatus(status)));
            }
            if (keyword != null && !keyword.isBlank()) {
                String like = "%" + keyword.trim() + "%";
                predicates.add(cb.or(cb.like(root.get("contractNo"), like), cb.like(root.get("partyName"), like)));
            }
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = contractRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return PagedResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    @Transactional
    public RevenueContractEntity saveContract(
        Long id,
        String contractNo,
        String partyName,
        String businessType,
        Long projectId,
        Long resourcePointId,
        LocalDate startDate,
        LocalDate endDate,
        String billingCycle,
        String amountRule,
        BigDecimal amountValue,
        String remark
    ) {
        if (contractNo == null || contractNo.isBlank()) {
            throw new BizException("REVENUE_CONTRACT_NO_REQUIRED", "合同编号不能为空");
        }
        if (partyName == null || partyName.isBlank()) {
            throw new BizException("REVENUE_CONTRACT_PARTY_REQUIRED", "合同甲方不能为空");
        }
        if (projectId == null || projectId <= 0) {
            throw new BizException("REVENUE_PROJECT_REQUIRED", "项目不能为空");
        }
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            throw new BizException("REVENUE_CONTRACT_PERIOD_INVALID", "合同周期不合法");
        }
        if (amountValue == null || amountValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BizException("REVENUE_CONTRACT_AMOUNT_INVALID", "金额必须大于0");
        }
        RevenueProjectEntity project = requireProject(projectId);
        String normalizedNo = contractNo.trim().toUpperCase(Locale.ROOT);
        Optional<RevenueContractEntity> existingByNo = contractRepository.findByContractNo(normalizedNo);
        if (existingByNo.isPresent() && (id == null || !existingByNo.get().getId().equals(id))) {
            throw new BizException("REVENUE_CONTRACT_NO_EXISTS", "合同编号已存在");
        }
        if (resourcePointId != null) {
            RevenueResourcePointEntity point = resourcePointRepository.findById(resourcePointId)
                .orElseThrow(() -> new BizException("REVENUE_POINT_NOT_FOUND", "资源点位不存在"));
            if (!projectId.equals(point.getProjectId())) {
                throw new BizException("REVENUE_CONTRACT_POINT_MISMATCH", "合同点位与项目不匹配");
            }
        }
        RevenueContractEntity entity = id == null
            ? new RevenueContractEntity()
            : contractRepository.findById(id).orElseThrow(() -> new BizException("REVENUE_CONTRACT_NOT_FOUND", "合同不存在"));
        if ("TERMINATED".equals(entity.getStatus())) {
            throw new BizException("REVENUE_CONTRACT_TERMINATED", "已终止合同不能修改");
        }
        if ("ACTIVE".equals(entity.getStatus()) && id != null) {
            throw new BizException("REVENUE_CONTRACT_ACTIVE_EDIT_FORBIDDEN", "生效中的合同请先终止后再调整");
        }
        entity.setContractNo(normalizedNo);
        entity.setPartyName(partyName.trim());
        entity.setBusinessType(normalizeBusinessType(businessType == null ? project.getBusinessType() : businessType));
        entity.setProjectId(projectId);
        entity.setResourcePointId(resourcePointId);
        entity.setStartDate(startDate);
        entity.setEndDate(endDate);
        entity.setBillingCycle(normalizeBillingCycle(billingCycle));
        entity.setAmountRule(normalizeAmountRule(amountRule));
        entity.setAmountValue(amountValue);
        if (id == null || entity.getStatus() == null || entity.getStatus().isBlank()) {
            entity.setStatus("DRAFT");
        }
        entity.setRemark(trimToNull(remark));
        entity.setUpdatedAt(Instant.now());
        return contractRepository.save(entity);
    }

    @Transactional
    public RevenueContractEntity activateContract(Long contractId) {
        RevenueContractEntity contract = contractRepository.findById(contractId)
            .orElseThrow(() -> new BizException("REVENUE_CONTRACT_NOT_FOUND", "合同不存在"));
        if ("TERMINATED".equals(contract.getStatus())) {
            throw new BizException("REVENUE_CONTRACT_TERMINATED", "已终止合同不能再次生效");
        }
        if (!"ACTIVE".equals(contract.getStatus())) {
            contract.setStatus("ACTIVE");
            contract.setActivatedAt(Instant.now());
            contract.setUpdatedAt(Instant.now());
            contractRepository.save(contract);
        }
        createReceivablePlans(contract);
        return contract;
    }

    @Transactional
    public RevenueContractEntity terminateContract(Long contractId) {
        RevenueContractEntity contract = contractRepository.findById(contractId)
            .orElseThrow(() -> new BizException("REVENUE_CONTRACT_NOT_FOUND", "合同不存在"));
        if (!"ACTIVE".equals(contract.getStatus())) {
            throw new BizException("REVENUE_CONTRACT_NOT_ACTIVE", "仅生效中的合同可终止");
        }
        LocalDate today = LocalDate.now(DEFAULT_ZONE);
        Instant now = Instant.now();
        contract.setStatus("TERMINATED");
        contract.setTerminatedAt(now);
        contract.setUpdatedAt(now);
        contractRepository.save(contract);
        List<RevenueReceivableEntity> plans = receivableRepository.findByContractIdOrderByPeriodYearAscPeriodMonthAsc(contract.getId());
        for (RevenueReceivableEntity plan : plans) {
            if ("PAID".equals(plan.getStatus())) {
                continue;
            }
            if (plan.getPeriodStartDate().isAfter(today)) {
                plan.setStatus("CANCELLED");
                plan.setUpdatedAt(now);
                receivableRepository.save(plan);
            }
        }
        return contract;
    }

    public PagedResponse<RevenueReceivableEntity> listReceivables(
        Long contractId,
        Long projectId,
        String businessType,
        Integer year,
        Integer month,
        String status,
        int page,
        int size
    ) {
        Specification<RevenueReceivableEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (contractId != null) predicates.add(cb.equal(root.get("contractId"), contractId));
            if (projectId != null) predicates.add(cb.equal(root.get("projectId"), projectId));
            if (businessType != null && !businessType.isBlank()) predicates.add(cb.equal(root.get("businessType"), normalizeBusinessType(businessType)));
            if (year != null && year > 0) predicates.add(cb.equal(root.get("periodYear"), year));
            if (month != null && month > 0) predicates.add(cb.equal(root.get("periodMonth"), month));
            if (status != null && !status.isBlank()) predicates.add(cb.equal(root.get("status"), normalizeReceivableStatus(status)));
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = receivableRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "periodYear").and(Sort.by(Sort.Direction.DESC, "periodMonth"))));
        return PagedResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    @Transactional
    public RevenueReceiptEntity saveReceipt(
        Long contractId,
        Long receivableId,
        Integer periodYear,
        Integer periodMonth,
        Instant receiptDate,
        BigDecimal amount,
        String payMethod,
        String voucherNo,
        String remark
    ) {
        if (contractId == null || contractId <= 0) throw new BizException("REVENUE_CONTRACT_REQUIRED", "合同不能为空");
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) throw new BizException("REVENUE_RECEIPT_AMOUNT_INVALID", "收款金额必须大于0");

        RevenueContractEntity contract = contractRepository.findById(contractId)
            .orElseThrow(() -> new BizException("REVENUE_CONTRACT_NOT_FOUND", "合同不存在"));

        RevenueReceivableEntity receivable;
        if (receivableId != null) {
            receivable = receivableRepository.findById(receivableId)
                .orElseThrow(() -> new BizException("REVENUE_RECEIVABLE_NOT_FOUND", "应收计划不存在"));
            if (!contractId.equals(receivable.getContractId())) {
                throw new BizException("REVENUE_RECEIPT_CONTRACT_MISMATCH", "收款与应收合同不匹配");
            }
        } else {
            LocalDate period = resolvePeriodDate(periodYear, periodMonth, receiptDate);
            int y = period.getYear();
            int m = period.getMonthValue();
            receivable = receivableRepository.findByContractIdAndPeriodYearAndPeriodMonth(contractId, y, m)
                .orElseGet(() -> createSupplementReceivable(contract, y, m, amount));
        }

        RevenueReceiptEntity entity = new RevenueReceiptEntity();
        entity.setContractId(contract.getId());
        entity.setProjectId(contract.getProjectId());
        entity.setBusinessType(contract.getBusinessType());
        entity.setReceivableId(receivable.getId());
        entity.setPeriodYear(receivable.getPeriodYear());
        entity.setPeriodMonth(receivable.getPeriodMonth());
        entity.setReceiptDate(receiptDate == null ? Instant.now() : receiptDate);
        entity.setAmount(amount);
        entity.setPayMethod(trimToNull(payMethod));
        entity.setVoucherNo(trimToNull(voucherNo));
        entity.setRemark(trimToNull(remark));
        entity.setUpdatedAt(Instant.now());
        RevenueReceiptEntity saved = receiptRepository.save(entity);
        recalcReceivable(receivable.getId());
        return saved;
    }

    public PagedResponse<RevenueReceiptEntity> listReceipts(
        Long contractId,
        Long projectId,
        String businessType,
        Integer year,
        Integer month,
        int page,
        int size
    ) {
        Specification<RevenueReceiptEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (contractId != null) predicates.add(cb.equal(root.get("contractId"), contractId));
            if (projectId != null) predicates.add(cb.equal(root.get("projectId"), projectId));
            if (businessType != null && !businessType.isBlank()) predicates.add(cb.equal(root.get("businessType"), normalizeBusinessType(businessType)));
            if (year != null && year > 0) predicates.add(cb.equal(root.get("periodYear"), year));
            if (month != null && month > 0) predicates.add(cb.equal(root.get("periodMonth"), month));
            return predicates.isEmpty() ? cb.conjunction() : cb.and(predicates.toArray(new Predicate[0]));
        };
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 200);
        var result = receiptRepository.findAll(spec, PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "receiptDate").and(Sort.by(Sort.Direction.DESC, "id"))));
        return PagedResponse.of(result.getContent(), safePage, safeSize, result.getTotalElements());
    }

    public Map<String, Object> statsOverview(int year, Integer month, String businessType, Long projectId, String area, String caliber) {
        ensureCaliber(caliber);
        if (year <= 0) throw new BizException("REVENUE_STATS_YEAR_REQUIRED", "year 不能为空");
        Filter filter = new Filter(businessType, projectId, area);
        BigDecimal current = sumForPeriod(filter, year, month);
        BigDecimal yearAccumulated = sumForYear(filter, year);
        BigDecimal yoyBase = month == null ? sumForYear(filter, year - 1) : sumForPeriod(filter, year - 1, month);
        BigDecimal momBase = null;
        if (month != null) {
            YearMonth prev = YearMonth.of(year, month).minusMonths(1);
            momBase = sumForPeriod(filter, prev.getYear(), prev.getMonthValue());
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("caliber", "RECEIVED");
        result.put("year", year);
        result.put("month", month);
        result.put("currentPeriodReceived", current);
        result.put("yearAccumulatedReceived", yearAccumulated);
        result.put("yoyRate", calculateRate(current, yoyBase));
        result.put("momRate", calculateRate(current, momBase));
        result.put("targetRate", null);
        return result;
    }

    public Map<String, Object> statsTrend(String granularity, int year, Integer month, String businessType, Long projectId, String area, String caliber) {
        ensureCaliber(caliber);
        String g = normalizeGranularity(granularity);
        Filter filter = new Filter(businessType, projectId, area);
        List<Map<String, Object>> items = new ArrayList<>();
        if ("MONTH".equals(g)) {
            YearMonth end = YearMonth.of(year, month == null ? 12 : month);
            for (int i = 11; i >= 0; i--) {
                YearMonth ym = end.minusMonths(i);
                items.add(Map.of(
                    "year", ym.getYear(),
                    "month", ym.getMonthValue(),
                    "label", ym.getYear() + "-" + String.format("%02d", ym.getMonthValue()),
                    "receivedAmount", sumForPeriod(filter, ym.getYear(), ym.getMonthValue())
                ));
            }
        } else {
            for (int y = year - 2; y <= year; y++) {
                items.add(Map.of(
                    "year", y,
                    "label", String.valueOf(y),
                    "receivedAmount", sumForYear(filter, y)
                ));
            }
        }
        return Map.of("caliber", "RECEIVED", "granularity", g, "items", items);
    }

    public Map<String, Object> statsByBusiness(int year, Integer month, Long projectId, String area, String caliber) {
        ensureCaliber(caliber);
        Filter adFilter = new Filter(BUSINESS_AD, projectId, area);
        Filter venueFilter = new Filter(BUSINESS_VENUE, projectId, area);
        BigDecimal ad = month == null ? sumForYear(adFilter, year) : sumForPeriod(adFilter, year, month);
        BigDecimal venue = month == null ? sumForYear(venueFilter, year) : sumForPeriod(venueFilter, year, month);
        BigDecimal total = ad.add(venue);
        List<Map<String, Object>> rows = new ArrayList<>();
        rows.add(Map.of("businessType", BUSINESS_AD, "businessLabel", "广告位", "receivedAmount", ad, "ratio", ratio(ad, total)));
        rows.add(Map.of("businessType", BUSINESS_VENUE, "businessLabel", "场地租赁", "receivedAmount", venue, "ratio", ratio(venue, total)));
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("caliber", "RECEIVED");
        result.put("year", year);
        result.put("month", month);
        result.put("items", rows);
        return result;
    }

    public Map<String, Object> statsProjectRanking(int year, Integer month, String businessType, String area, int topN, String caliber) {
        ensureCaliber(caliber);
        int limit = Math.min(Math.max(topN, 1), 50);
        Filter filter = new Filter(businessType, null, area);
        Map<Long, RevenueProjectEntity> projectMap = projectRepository.findAll().stream()
            .collect(java.util.stream.Collectors.toMap(RevenueProjectEntity::getId, v -> v));
        Map<Long, BigDecimal> grouped = new LinkedHashMap<>();
        for (RevenueReceiptEntity receipt : loadFilteredReceipts(filter)) {
            if (receipt.getPeriodYear() != year) continue;
            if (month != null && receipt.getPeriodMonth() != month) continue;
            grouped.put(receipt.getProjectId(), grouped.getOrDefault(receipt.getProjectId(), BigDecimal.ZERO).add(defaultAmount(receipt.getAmount())));
        }
        List<Map<String, Object>> items = grouped.entrySet().stream()
            .sorted(Map.Entry.<Long, BigDecimal>comparingByValue().reversed())
            .limit(limit)
            .map(entry -> {
                RevenueProjectEntity project = projectMap.get(entry.getKey());
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("projectId", entry.getKey());
                row.put("projectName", project == null ? ("项目#" + entry.getKey()) : project.getProjectName());
                row.put("areaName", project == null ? null : project.getAreaName());
                row.put("buildingName", project == null ? null : project.getBuildingName());
                row.put("receivedAmount", entry.getValue());
                return row;
            })
            .toList();
        for (int i = 0; i < items.size(); i++) {
            items.get(i).put("rank", i + 1);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("caliber", "RECEIVED");
        result.put("year", year);
        result.put("month", month);
        result.put("topN", limit);
        result.put("items", items);
        return result;
    }

    private void createReceivablePlans(RevenueContractEntity contract) {
        int stepMonths = "QUARTER".equals(contract.getBillingCycle()) ? 3 : 1;
        LocalDate cursor = contract.getStartDate();
        while (!cursor.isAfter(contract.getEndDate())) {
            LocalDate periodStart = cursor;
            LocalDate periodEnd = cursor.plusMonths(stepMonths).minusDays(1);
            if (periodEnd.isAfter(contract.getEndDate())) periodEnd = contract.getEndDate();
            int year = periodStart.getYear();
            int month = periodStart.getMonthValue();
            RevenueReceivableEntity plan = receivableRepository.findByContractIdAndPeriodYearAndPeriodMonth(contract.getId(), year, month)
                .orElseGet(RevenueReceivableEntity::new);
            if (plan.getId() == null) {
                plan.setContractId(contract.getId());
                plan.setProjectId(contract.getProjectId());
                plan.setBusinessType(contract.getBusinessType());
                plan.setPeriodYear(year);
                plan.setPeriodMonth(month);
                plan.setPeriodStartDate(periodStart);
                plan.setPeriodEndDate(periodEnd);
                plan.setDueDate(periodEnd);
                plan.setReceivableAmount(contract.getAmountValue());
                plan.setReceivedAmount(BigDecimal.ZERO);
                plan.setStatus("PENDING");
                plan.setUpdatedAt(Instant.now());
                receivableRepository.save(plan);
            }
            cursor = periodEnd.plusDays(1);
        }
    }

    private RevenueReceivableEntity createSupplementReceivable(RevenueContractEntity contract, int year, int month, BigDecimal amount) {
        YearMonth ym = YearMonth.of(year, month);
        RevenueReceivableEntity plan = new RevenueReceivableEntity();
        plan.setContractId(contract.getId());
        plan.setProjectId(contract.getProjectId());
        plan.setBusinessType(contract.getBusinessType());
        plan.setPeriodYear(year);
        plan.setPeriodMonth(month);
        plan.setPeriodStartDate(ym.atDay(1));
        plan.setPeriodEndDate(ym.atEndOfMonth());
        plan.setDueDate(ym.atEndOfMonth());
        plan.setReceivableAmount(amount);
        plan.setReceivedAmount(BigDecimal.ZERO);
        plan.setStatus("PENDING");
        plan.setUpdatedAt(Instant.now());
        return receivableRepository.save(plan);
    }

    private void recalcReceivable(Long receivableId) {
        RevenueReceivableEntity plan = receivableRepository.findById(receivableId)
            .orElseThrow(() -> new BizException("REVENUE_RECEIVABLE_NOT_FOUND", "应收计划不存在"));
        BigDecimal totalReceived = receiptRepository.findByReceivableIdOrderByReceiptDateAscIdAsc(receivableId).stream()
            .map(item -> defaultAmount(item.getAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        plan.setReceivedAmount(totalReceived);
        if (!"CANCELLED".equals(plan.getStatus())) {
            if (totalReceived.compareTo(BigDecimal.ZERO) <= 0) plan.setStatus("PENDING");
            else if (totalReceived.compareTo(defaultAmount(plan.getReceivableAmount())) >= 0) plan.setStatus("PAID");
            else plan.setStatus("PARTIAL");
        }
        plan.setUpdatedAt(Instant.now());
        receivableRepository.save(plan);
    }

    private BigDecimal sumForYear(Filter filter, int year) {
        return loadFilteredReceipts(filter).stream()
            .filter(item -> item.getPeriodYear() == year)
            .map(item -> defaultAmount(item.getAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal sumForPeriod(Filter filter, int year, Integer month) {
        if (month == null) return sumForYear(filter, year);
        return loadFilteredReceipts(filter).stream()
            .filter(item -> item.getPeriodYear() == year && item.getPeriodMonth() == month)
            .map(item -> defaultAmount(item.getAmount()))
            .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private List<RevenueReceiptEntity> loadFilteredReceipts(Filter filter) {
        Map<Long, RevenueProjectEntity> projectMap = projectRepository.findAll().stream()
            .collect(java.util.stream.Collectors.toMap(RevenueProjectEntity::getId, v -> v));
        return receiptRepository.findAll().stream().filter(item -> {
            if (filter.businessType != null && !normalizeBusinessType(filter.businessType).equals(item.getBusinessType())) return false;
            if (filter.projectId != null && !filter.projectId.equals(item.getProjectId())) return false;
            if (filter.area != null && !filter.area.isBlank()) {
                RevenueProjectEntity project = projectMap.get(item.getProjectId());
                String keyword = filter.area.trim().toLowerCase(Locale.ROOT);
                String areaName = project == null || project.getAreaName() == null ? "" : project.getAreaName().toLowerCase(Locale.ROOT);
                String building = project == null || project.getBuildingName() == null ? "" : project.getBuildingName().toLowerCase(Locale.ROOT);
                if (!areaName.contains(keyword) && !building.contains(keyword)) return false;
            }
            return true;
        }).toList();
    }

    private RevenueProjectEntity requireProject(Long projectId) {
        return projectRepository.findById(projectId)
            .orElseThrow(() -> new BizException("REVENUE_PROJECT_NOT_FOUND", "经营项目不存在"));
    }

    private LocalDate resolvePeriodDate(Integer periodYear, Integer periodMonth, Instant receiptDate) {
        if (periodYear != null && periodYear > 0 && periodMonth != null && periodMonth >= 1 && periodMonth <= 12) {
            return LocalDate.of(periodYear, periodMonth, 1);
        }
        Instant base = receiptDate == null ? Instant.now() : receiptDate;
        return base.atZone(DEFAULT_ZONE).toLocalDate().withDayOfMonth(1);
    }

    private void ensureCaliber(String caliber) {
        if (caliber == null || caliber.isBlank()) return;
        if ("RECEIVED".equalsIgnoreCase(caliber.trim())) return;
        throw new BizException("REVENUE_STATS_CALIBER_INVALID", "V1 仅支持实收口径 RECEIVED");
    }

    private String normalizeBusinessType(String value) {
        String normalized = normalize(value);
        if (normalized == null) throw new BizException("REVENUE_BUSINESS_TYPE_REQUIRED", "业务类型不能为空");
        if (Set.of("ADVERTISING", "AD", "ADS", "广告", "广告位").contains(normalized)) return BUSINESS_AD;
        if (Set.of("VENUE_RENT", "VENUE", "LEASE", "场地", "场地租赁").contains(normalized)) return BUSINESS_VENUE;
        throw new BizException("REVENUE_BUSINESS_TYPE_INVALID", "业务类型仅支持广告位或场地租赁");
    }

    private String normalizeProjectStatus(String value) {
        String normalized = normalize(value);
        if (normalized == null) return "ENABLED";
        if (Set.of("ENABLED", "ON", "启用").contains(normalized)) return "ENABLED";
        if (Set.of("DISABLED", "OFF", "停用").contains(normalized)) return "DISABLED";
        throw new BizException("REVENUE_STATUS_INVALID", "状态不合法");
    }

    private String normalizeRentableStatus(String value) {
        String normalized = normalize(value);
        if (normalized == null) return "AVAILABLE";
        if (Set.of("AVAILABLE", "空闲").contains(normalized)) return "AVAILABLE";
        if (Set.of("RENTED", "已租").contains(normalized)) return "RENTED";
        if (Set.of("DISABLED", "停用").contains(normalized)) return "DISABLED";
        throw new BizException("REVENUE_RENTABLE_STATUS_INVALID", "可租状态不合法");
    }

    private String normalizeContractStatus(String value) {
        String normalized = normalize(value);
        if (normalized == null) return "DRAFT";
        if (Set.of("DRAFT", "草稿").contains(normalized)) return "DRAFT";
        if (Set.of("ACTIVE", "生效").contains(normalized)) return "ACTIVE";
        if (Set.of("TERMINATED", "终止").contains(normalized)) return "TERMINATED";
        throw new BizException("REVENUE_CONTRACT_STATUS_INVALID", "合同状态不合法");
    }

    private String normalizeReceivableStatus(String value) {
        String normalized = normalize(value);
        if (normalized == null) return "PENDING";
        if (Set.of("PENDING", "待收").contains(normalized)) return "PENDING";
        if (Set.of("PARTIAL", "部分到账").contains(normalized)) return "PARTIAL";
        if (Set.of("PAID", "已收").contains(normalized)) return "PAID";
        if (Set.of("CANCELLED", "已取消").contains(normalized)) return "CANCELLED";
        throw new BizException("REVENUE_RECEIVABLE_STATUS_INVALID", "应收状态不合法");
    }

    private String normalizeBillingCycle(String value) {
        String normalized = normalize(value);
        if (normalized == null || Set.of("MONTH", "MONTHLY", "月").contains(normalized)) return "MONTH";
        if (Set.of("QUARTER", "QUARTERLY", "季").contains(normalized)) return "QUARTER";
        throw new BizException("REVENUE_BILLING_CYCLE_INVALID", "计费周期仅支持月或季");
    }

    private String normalizeAmountRule(String value) {
        String normalized = normalize(value);
        if (normalized == null || Set.of("FIXED", "固定").contains(normalized)) return "FIXED";
        if (Set.of("FLOAT", "浮动").contains(normalized)) return "FLOAT";
        return normalized;
    }

    private String normalizeGranularity(String value) {
        String normalized = normalize(value);
        if (normalized == null || Set.of("MONTH", "月").contains(normalized)) return "MONTH";
        if (Set.of("YEAR", "年").contains(normalized)) return "YEAR";
        throw new BizException("REVENUE_GRANULARITY_INVALID", "granularity 仅支持 MONTH 或 YEAR");
    }

    private BigDecimal calculateRate(BigDecimal current, BigDecimal base) {
        if (base == null || base.compareTo(BigDecimal.ZERO) == 0) return null;
        return current.subtract(base).multiply(BigDecimal.valueOf(100)).divide(base, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal ratio(BigDecimal value, BigDecimal total) {
        if (total == null || total.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return value.multiply(BigDecimal.valueOf(100)).divide(total, 2, RoundingMode.HALF_UP);
    }

    private BigDecimal defaultAmount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private String normalize(String value) {
        if (value == null || value.isBlank()) return null;
        return value.trim().toUpperCase(Locale.ROOT);
    }

    private record Filter(String businessType, Long projectId, String area) {
    }
}
