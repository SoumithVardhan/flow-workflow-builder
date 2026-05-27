package com.flow.trigger.model;

import com.flow.workflow.model.Workflow;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "triggers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Trigger {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false, unique = true)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Workflow workflow;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TriggerType type;

    private String webhookSecret;

    private String cronExpression;

    private String quartzJobKey;

    @Builder.Default
    private boolean active = false;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
