package com.objectknowledgebase.backend.entity

import jakarta.persistence.*
import java.time.OffsetDateTime

@Entity
@Table(
    name = "knowledge_object",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_model_label",
            columnNames = ["ml_model_id", "ml_label"]
        )
    ]
)
class KnowledgeObject(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ml_model_id", nullable = false)
    var mlModel: MlModel,

    @Column(name = "ml_label", nullable = false, length = 255)
    var mlLabel: String,

    @Column(name = "display_name", nullable = false, length = 255)
    var displayName: String,

    @Column(columnDefinition = "TEXT")
    var description: String? = null,

    @Column(nullable = false)
    val createdAt: OffsetDateTime = OffsetDateTime.now(),

    @Column(nullable = false)
    val updatedAt: OffsetDateTime = OffsetDateTime.now()
)