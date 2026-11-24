package edu.student.web.controller;

import edu.student.common.Result;
import edu.student.web.dto.DashboardStats;
import edu.student.web.service.DashboardService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class DashboardApiController {

    private final DashboardService dashboardService;

    public DashboardApiController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public Result<DashboardStats> overview() {
        return Result.ok(dashboardService.overview());
    }
}
