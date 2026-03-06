package com.onecommunity.property.application.service;

import com.onecommunity.property.domain.entity.RevenueContractEntity;
import com.onecommunity.property.domain.entity.UserEntity;
import com.onecommunity.property.domain.entity.VehicleEntity;
import com.onecommunity.property.domain.entity.WorkOrderEntity;
import com.onecommunity.property.repository.RevenueContractRepository;
import com.onecommunity.property.repository.UserRepository;
import com.onecommunity.property.repository.VehicleRepository;
import com.onecommunity.property.repository.WorkOrderRepository;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class AdminGlobalSearchService {

    private final WorkOrderRepository workOrderRepository;
    private final VehicleRepository vehicleRepository;
    private final RevenueContractRepository revenueContractRepository;
    private final UserRepository userRepository;

    public AdminGlobalSearchService(
        WorkOrderRepository workOrderRepository,
        VehicleRepository vehicleRepository,
        RevenueContractRepository revenueContractRepository,
        UserRepository userRepository
    ) {
        this.workOrderRepository = workOrderRepository;
        this.vehicleRepository = vehicleRepository;
        this.revenueContractRepository = revenueContractRepository;
        this.userRepository = userRepository;
    }

    public Map<String, Object> search(String keyword, Integer limit) {
        String q = keyword == null ? "" : keyword.trim();
        int safeLimit = Math.min(Math.max(limit == null ? 5 : limit, 1), 20);
        if (q.isBlank()) {
            return Map.of("groups", List.of(), "items", List.of(), "keyword", "");
        }

        List<Map<String, Object>> all = new ArrayList<>();
        all.addAll(searchWorkOrders(q, safeLimit));
        all.addAll(searchVehicles(q, safeLimit));
        all.addAll(searchContracts(q, safeLimit));
        all.addAll(searchOwners(q, safeLimit));
        all.addAll(searchStaff(q, safeLimit));

        Map<String, List<Map<String, Object>>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : all) {
            String type = String.valueOf(row.get("type"));
            grouped.computeIfAbsent(type, k -> new ArrayList<>()).add(row);
        }

        List<Map<String, Object>> groups = grouped.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("type", entry.getKey());
            row.put("count", entry.getValue().size());
            row.put("items", entry.getValue());
            return row;
        }).toList();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("keyword", q);
        result.put("groups", groups);
        result.put("items", all);
        return result;
    }

    private List<Map<String, Object>> searchWorkOrders(String keyword, int limit) {
        Specification<WorkOrderEntity> spec = (root, query, cb) -> {
            String like = "%" + keyword.toUpperCase(Locale.ROOT) + "%";
            return cb.like(cb.upper(root.get("code")), like);
        };
        return workOrderRepository.findAll(spec, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(item -> itemRow("WORK_ORDER", item.getId(), item.getCode(), "状态：" + item.getStatus(), "workorder", item.getId()))
            .toList();
    }

    private List<Map<String, Object>> searchVehicles(String keyword, int limit) {
        Specification<VehicleEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            predicates.add(cb.like(cb.upper(root.get("plateNo")), "%" + keyword.toUpperCase(Locale.ROOT) + "%"));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return vehicleRepository.findAll(spec, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(item -> itemRow("VEHICLE", item.getId(), item.getPlateNo(), "状态：" + item.getStatus(), "vehicle", item.getId()))
            .toList();
    }

    private List<Map<String, Object>> searchContracts(String keyword, int limit) {
        Specification<RevenueContractEntity> spec = (root, query, cb) -> {
            String like = "%" + keyword.toUpperCase(Locale.ROOT) + "%";
            return cb.like(cb.upper(root.get("contractNo")), like);
        };
        return revenueContractRepository.findAll(spec, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(item -> itemRow("CONTRACT", item.getId(), item.getContractNo(), item.getPartyName(), "revenue-ops", item.getId()))
            .toList();
    }

    private List<Map<String, Object>> searchOwners(String keyword, int limit) {
        Specification<UserEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            predicates.add(cb.equal(root.get("role"), "OWNER"));
            String like = "%" + keyword + "%";
            predicates.add(cb.or(cb.like(root.get("name"), like), cb.like(root.get("mobile"), like)));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return userRepository.findAll(spec, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(item -> itemRow("OWNER", item.getId(), item.getName(), item.getMobile(), "owner", item.getId()))
            .toList();
    }

    private List<Map<String, Object>> searchStaff(String keyword, int limit) {
        Set<String> roles = Set.of("STAFF", "MANAGER", "ADMIN");
        Specification<UserEntity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.isFalse(root.get("deleted")));
            predicates.add(root.get("role").in(roles));
            String like = "%" + keyword + "%";
            predicates.add(cb.or(cb.like(root.get("name"), like), cb.like(root.get("mobile"), like)));
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return userRepository.findAll(spec, PageRequest.of(0, limit, Sort.by(Sort.Direction.DESC, "createdAt")))
            .stream()
            .map(item -> itemRow("STAFF", item.getId(), item.getName(), item.getMobile(), "staff", item.getId()))
            .toList();
    }

    private Map<String, Object> itemRow(String type, Long id, String title, String subtitle, String pageKey, Long targetId) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("type", type);
        row.put("id", id);
        row.put("title", title);
        row.put("subtitle", subtitle);
        row.put("pageKey", pageKey);
        row.put("targetId", targetId);
        return row;
    }
}
