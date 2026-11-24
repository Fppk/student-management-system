package edu.student.web.controller;

import edu.student.common.Result;
import edu.student.web.dto.AnalyticsOverview;
import edu.student.web.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsApiController {

    private final AnalyticsService analyticsService;

    public AnalyticsApiController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/overview")
    public Result<AnalyticsOverview> overview() {
        return Result.ok(analyticsService.overview());
    }
}
