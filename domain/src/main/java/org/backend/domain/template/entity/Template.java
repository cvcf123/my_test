package org.backend.domain.template.entity;

import org.backend.domain.common.entity.BaseEntity;
import org.backend.domain.message.type.ChannelType;

import jakarta.persistence.*;
import lombok.*;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@AllArgsConstructor
@Builder
@Entity
@Table(name = "template")
public class Template extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "template_id")
    private Long id;

    // 프론트 목록의 Name
    @Column(nullable = false, length = 255, name = "name")
    private String name;

    // 프론트 목록의 Channel
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20, name = "channel_type")
    private ChannelType channelType;

    // 미리보기 subject
    @Column(length = 255, name = "subject_template")
    private String subjectTemplate;

    // 미리보기 body
    @Lob
    @Column(nullable = false, name = "body_template")
    private String bodyTemplate;

    // 변수 화이트리스트(JSON)
    @Lob
    @Column(name = "allowed_variables_json")
    private String allowedVariablesJson;

    // 프론트에 v1/v2 표시용
    @Column(nullable = false, name = "version")
    private int version;

    public static Template create(String name,
                                  ChannelType channelType,
                                  String subjectTemplate,
                                  String bodyTemplate,
                                  String allowedVariablesJson) {
        return Template.builder()
                .name(name)
                .channelType(channelType)
                .subjectTemplate(subjectTemplate)
                .bodyTemplate(bodyTemplate)
                .allowedVariablesJson(allowedVariablesJson)
                .version(1)
                .build();
    }

    public void update(String name,
                       String subjectTemplate,
                       String bodyTemplate,
                       String allowedVariablesJson) {

        if (name != null) this.name = name;
        if (subjectTemplate != null) this.subjectTemplate = subjectTemplate;
        if (bodyTemplate != null) this.bodyTemplate = bodyTemplate;

        // ✅ [추가] null이면 유지, 값 들어오면 교체
        if (allowedVariablesJson != null) this.allowedVariablesJson = allowedVariablesJson;

        // ✅ [추가] 수정 시 버전 증가
        this.version += 1;
    }
}