package com.flow.node.model;

import com.flow.common.converter.JsonToMapConverter;
import com.flow.workflow.model.Workflow;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "nodes")
@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(of = "id")
public class Node {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workflow_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private Workflow workflow;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private NodeType type;

    @Convert(converter = JsonToMapConverter.class)
    @Column(columnDefinition = "text")
    private Map<String, Object> config;

    @Column(nullable = false)
    private Integer position;

    private UUID nextNodeId;

    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
}
