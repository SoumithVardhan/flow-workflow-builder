package com.flow.execution.model;

import com.flow.common.converter.JsonToMapConverter;
import com.flow.node.model.Node;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "node_logs")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class NodeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "run_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private WorkflowRun run;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "node_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Node node;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RunStatus status;

    @Convert(converter = JsonToMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> inputData;

    @Convert(converter = JsonToMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> outputData;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    private LocalDateTime startedAt;

    private LocalDateTime endedAt;

    private Long durationMs;

    @Builder.Default
    private Integer retryCount = 0;
}
