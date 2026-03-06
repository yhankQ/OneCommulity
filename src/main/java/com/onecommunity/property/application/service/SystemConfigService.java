package com.onecommunity.property.application.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.onecommunity.property.common.BizException;
import com.onecommunity.property.domain.entity.SystemConfigEntity;
import com.onecommunity.property.domain.entity.SystemConfigHistoryEntity;
import com.onecommunity.property.repository.SystemConfigHistoryRepository;
import com.onecommunity.property.repository.SystemConfigRepository;
import jakarta.annotation.PostConstruct;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SystemConfigService {

    private final SystemConfigRepository systemConfigRepository;
    private final SystemConfigHistoryRepository systemConfigHistoryRepository;
    private final ObjectMapper objectMapper;
    private final Map<String, SystemConfigEntity> configCache = new ConcurrentHashMap<>();

    public SystemConfigService(
        SystemConfigRepository systemConfigRepository,
        SystemConfigHistoryRepository systemConfigHistoryRepository,
        ObjectMapper objectMapper
    ) {
        this.systemConfigRepository = systemConfigRepository;
        this.systemConfigHistoryRepository = systemConfigHistoryRepository;
        this.objectMapper = objectMapper;
    }

    @PostConstruct
    public void init() {
        refreshCache();
    }

    public List<Map<String, Object>> groups() {
        Map<String, Integer> groupCount = new LinkedHashMap<>();
        for (SystemConfigEntity item : configCache.values()) {
            groupCount.put(item.getConfigGroup(), groupCount.getOrDefault(item.getConfigGroup(), 0) + 1);
        }
        return groupCount.entrySet().stream().map(entry -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("group", entry.getKey());
            row.put("count", entry.getValue());
            return row;
        }).toList();
    }

    public List<SystemConfigEntity> listItems(String group) {
        if (group == null || group.isBlank()) {
            return systemConfigRepository.findAll().stream()
                .sorted((a, b) -> {
                    int cmp = safe(a.getConfigGroup()).compareTo(safe(b.getConfigGroup()));
                    return cmp != 0 ? cmp : safe(a.getConfigKey()).compareTo(safe(b.getConfigKey()));
                })
                .toList();
        }
        return systemConfigRepository.findByConfigGroupOrderByConfigKeyAsc(group.trim().toUpperCase());
    }

    public List<SystemConfigHistoryEntity> listHistory(String configKey) {
        if (configKey == null || configKey.isBlank()) {
            return List.of();
        }
        return systemConfigHistoryRepository.findTop20ByConfigKeyOrderByVersionNoDesc(configKey.trim());
    }

    @Transactional
    public List<SystemConfigEntity> saveItems(List<Map<String, Object>> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }
        List<SystemConfigEntity> saved = new ArrayList<>();
        for (Map<String, Object> item : items) {
            String key = valueAsString(item.get("configKey"));
            if (key == null || key.isBlank()) {
                throw new BizException("SYSTEM_CONFIG_KEY_REQUIRED", "configKey 不能为空");
            }
            String normalizedKey = key.trim();
            SystemConfigEntity entity = systemConfigRepository.findByConfigKey(normalizedKey).orElseGet(SystemConfigEntity::new);
            boolean isNew = entity.getId() == null;
            if (!isNew) {
                saveHistory(entity);
            }
            entity.setConfigKey(normalizedKey);
            entity.setConfigGroup(upperOrDefault(valueAsString(item.get("configGroup")), "DEFAULT"));
            entity.setValueType(upperOrDefault(valueAsString(item.get("valueType")), "STRING"));
            entity.setValueJson(valueAsString(item.get("valueJson")));
            Object enabled = item.get("enabled");
            if (enabled != null) {
                entity.setEnabled(Boolean.parseBoolean(String.valueOf(enabled)));
            }
            entity.setRemark(valueAsString(item.get("remark")));
            entity.setVersionNo(isNew ? 1L : entity.getVersionNo() + 1);
            entity.setUpdatedAt(Instant.now());
            SystemConfigEntity stored = systemConfigRepository.save(entity);
            saveHistory(stored);
            saved.add(stored);
        }
        refreshCache();
        return saved;
    }

    @Transactional
    public void publish() {
        refreshCache();
    }

    @Transactional
    public SystemConfigEntity rollback(String configKey, long targetVersion) {
        if (configKey == null || configKey.isBlank()) {
            throw new BizException("SYSTEM_CONFIG_KEY_REQUIRED", "configKey 不能为空");
        }
        if (targetVersion <= 0) {
            throw new BizException("SYSTEM_CONFIG_VERSION_REQUIRED", "versionNo 不能为空");
        }
        String key = configKey.trim();
        SystemConfigHistoryEntity snapshot = systemConfigHistoryRepository.findByConfigKeyAndVersionNo(key, targetVersion)
            .orElseThrow(() -> new BizException("SYSTEM_CONFIG_HISTORY_NOT_FOUND", "未找到目标版本"));

        SystemConfigEntity current = systemConfigRepository.findByConfigKey(key).orElseGet(SystemConfigEntity::new);
        if (current.getId() != null) {
            saveHistory(current);
        }
        long nextVersion = current.getId() == null ? snapshot.getVersionNo() : Math.max(current.getVersionNo() + 1, snapshot.getVersionNo() + 1);
        current.setConfigKey(snapshot.getConfigKey());
        current.setConfigGroup(snapshot.getConfigGroup());
        current.setValueType(snapshot.getValueType());
        current.setValueJson(snapshot.getValueJson());
        current.setEnabled(snapshot.isEnabled());
        current.setRemark(snapshot.getRemark());
        current.setVersionNo(nextVersion);
        current.setUpdatedAt(Instant.now());
        SystemConfigEntity saved = systemConfigRepository.save(current);
        saveHistory(saved);
        refreshCache();
        return saved;
    }

    public void refreshCache() {
        Map<String, SystemConfigEntity> next = new ConcurrentHashMap<>();
        for (SystemConfigEntity item : systemConfigRepository.findAll()) {
            next.put(item.getConfigKey(), item);
        }
        configCache.clear();
        configCache.putAll(next);
    }

    public String getString(String key, String defaultValue) {
        SystemConfigEntity entity = configCache.get(key);
        if (entity == null || !entity.isEnabled()) {
            return defaultValue;
        }
        String raw = entity.getValueJson();
        return raw == null || raw.isBlank() ? defaultValue : raw.trim();
    }

    public long getLong(String key, long defaultValue) {
        String raw = getString(key, null);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return Long.parseLong(raw);
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    public List<String> getStringList(String key, List<String> defaultValue) {
        String raw = getString(key, null);
        if (raw == null || raw.isBlank()) {
            return defaultValue;
        }
        try {
            return objectMapper.readValue(raw, new TypeReference<List<String>>() {
            });
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    public Map<String, Object> getSnapshot() {
        Map<String, Object> map = new LinkedHashMap<>();
        for (SystemConfigEntity item : configCache.values()) {
            if (!item.isEnabled()) continue;
            map.put(item.getConfigKey(), item.getValueJson());
        }
        return map;
    }

    private void saveHistory(SystemConfigEntity entity) {
        if (entity == null || entity.getConfigKey() == null || entity.getConfigKey().isBlank()) {
            return;
        }
        SystemConfigHistoryEntity history = new SystemConfigHistoryEntity();
        history.setConfigKey(entity.getConfigKey());
        history.setConfigGroup(entity.getConfigGroup());
        history.setValueType(entity.getValueType());
        history.setValueJson(entity.getValueJson());
        history.setEnabled(entity.isEnabled());
        history.setVersionNo(entity.getVersionNo());
        history.setRemark(entity.getRemark());
        history.setCreatedAt(Instant.now());
        history.setUpdatedAt(Instant.now());
        systemConfigHistoryRepository.save(history);
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private String upperOrDefault(String value, String defaultValue) {
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        return value.trim().toUpperCase();
    }
}
