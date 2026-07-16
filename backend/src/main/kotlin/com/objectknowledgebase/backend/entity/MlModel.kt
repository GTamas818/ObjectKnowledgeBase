package com.objectknowledgebase.backend.entity

import jakarta.persistence.*
import java.time.OffsetDateTime

@Entity
@Table(
    name = "ml_model",
    uniqueConstraints = [
        UniqueConstraint(
            name = "uk_ml_model_name_version",
            columnNames = ["name", "version"]
        )
    ]
)
class MlModel(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long = 0,

    //@OneToMany(mappedBy = "mlModel")
    //val knowledgeObjects: List<KnowledgeObject>,

    @Column(nullable = false, length = 100)
    val name: String,

    @Column(nullable = false, length = 50)
    val version: String,

    @Column(columnDefinition = "TEXT")
    val description: String? = null,

    @Column(nullable = false)
    val createdAt: OffsetDateTime = OffsetDateTime.now()
)