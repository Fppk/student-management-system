package edu.student.web.controller;

import edu.student.common.BizException;
import edu.student.common.Result;
import edu.student.web.dto.WarningOverview;
import edu.student.web.service.WarningService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/warnings")
public class WarningApiController {

    private final WarningService warningService;

    public WarningApiController(WarningService warningService) {
        this.warningService = warningService;
    }

    @GetMapping("/overview")
    public Result<WarningOverview> overview(@RequestParam(defaultValue = "2") int minFails) {
        if (minFails < 1) {
            throw new BizException(400, "预警挂科门数阈值至少为 1");
        }
        return Result.ok(warningService.overview(minFails));
    }
}
