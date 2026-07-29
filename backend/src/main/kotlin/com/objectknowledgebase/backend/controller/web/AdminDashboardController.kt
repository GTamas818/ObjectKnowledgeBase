package com.objectknowledgebase.backend.controller.web

import com.objectknowledgebase.backend.dto.response.DashboardResponse
import com.objectknowledgebase.backend.service.DashboardService
import com.objectknowledgebase.backend.service.DocumentService
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/admin/dashboard")
class AdminDashboardController(
    private val service: DashboardService
) {

    @GetMapping
    fun getDashboard(): ResponseEntity<DashboardResponse> {
        return ResponseEntity.ok(service.getDashboard())
    }
}