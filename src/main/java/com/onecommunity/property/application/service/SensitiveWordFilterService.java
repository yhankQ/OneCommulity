package com.onecommunity.property.application.service;

import com.onecommunity.property.domain.entity.FilterHitLogEntity;
import com.onecommunity.property.domain.entity.SensitiveWordEntity;
import com.onecommunity.property.repository.FilterHitLogRepository;
import com.onecommunity.property.repository.SensitiveWordRepository;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import org.springframework.stereotype.Service;

@Service
public class SensitiveWordFilterService {

    private final SensitiveWordRepository sensitiveWordRepository;
    private final FilterHitLogRepository filterHitLogRepository;

    public SensitiveWordFilterService(SensitiveWordRepository sensitiveWordRepository,
        FilterHitLogRepository filterHitLogRepository) {
        this.sensitiveWordRepository = sensitiveWordRepository;
        this.filterHitLogRepository = filterHitLogRepository;
    }

    public FilterResult filter(String source, Long messageId) {
        String output = source;
        boolean blocked = false;
        List<SensitiveWordEntity> words = sensitiveWordRepository.findByEnabledTrue();
        for (SensitiveWordEntity word : words) {
            if (output.contains(word.getWord())) {
                FilterHitLogEntity hit = new FilterHitLogEntity();
                hit.setMessageId(messageId == null ? 0L : messageId);
                hit.setHitWord(word.getWord());
                filterHitLogRepository.save(hit);
                output = output.replace(word.getWord(), "***");
                if ("HIGH".equalsIgnoreCase(word.getLevel())) {
                    blocked = true;
                }
            }
        }
        return new FilterResult(output, blocked);
    }

    @Data
    @AllArgsConstructor
    public static class FilterResult {
        private String filteredContent;
        private boolean blocked;
    }
}
