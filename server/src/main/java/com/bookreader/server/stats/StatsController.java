package com.bookreader.server.stats;

import java.time.DateTimeException;
import java.time.ZoneId;

import com.bookreader.server.common.ApiException;
import com.bookreader.server.security.AuthUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    /**
     * @param days     length of the period, 1-365 (7 = this week, 30 = this month)
     * @param timezone the phone's time zone, so that "today" matches what the user sees
     */
    @GetMapping
    public StatsResponse stats(@AuthenticationPrincipal AuthUser user,
                               @RequestParam(defaultValue = "7") int days,
                               @RequestParam(defaultValue = "UTC") String timezone) {
        if (days < 1 || days > 365) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "days must be between 1 and 365");
        }
        ZoneId zone;
        try {
            zone = ZoneId.of(timezone);
        } catch (DateTimeException e) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown timezone: " + timezone);
        }
        return statsService.getStats(user.id(), days, zone);
    }
}
