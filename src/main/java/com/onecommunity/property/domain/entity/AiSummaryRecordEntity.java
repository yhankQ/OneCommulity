package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_ai_summary_record")
public class AiSummaryRecordEntity extends BaseEntity {

    @Column(name = "module_code", nullable = false, length = 64)
    private String moduleCode;

    @Column(name = "module_name", nullable = false, length = 128)
    private String moduleName;

    @Column(name = "provider_code", length = 32)
    private String providerCode;

    @Column(name = "model_name", length = 128)
    private String modelName;

    @Lob
    @Column(name = "prompt_text", columnDefinition = "LONGTEXT")
    private String promptText;

    @Lob
    @Column(name = "summary_markdown", nullable = false, columnDefinition = "LONGTEXT")
    private String summaryMarkdown;

    @Lob
    @Column(name = "filters_json", columnDefinition = "LONGTEXT")
    private String filtersJson;
}
