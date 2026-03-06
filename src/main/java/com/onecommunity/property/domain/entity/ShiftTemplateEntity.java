package com.onecommunity.property.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "oc_shift_template")
public class ShiftTemplateEntity extends BaseEntity {

    @Column(name = "template_name", nullable = false, length = 64)
    private String templateName;

    @Column(name = "description_text", length = 256)
    private String descriptionText;

    @Column(name = "content_json", nullable = false, columnDefinition = "json")
    private String contentJson;

    @Column(name = "enabled", nullable = false)
    private boolean enabled = true;
}
