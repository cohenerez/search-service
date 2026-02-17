package com.erez.ticketbot.searchservice.controller;

import com.erez.ticketbot.searchservice.dto.SearchResultPage;
import com.erez.ticketbot.searchservice.service.EventSearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Event Search", description = "Search events powered by Elasticsearch with Debezium CDC")
public class SearchController {

    private final EventSearchService eventSearchService;

    @Autowired
    public SearchController(EventSearchService eventSearchService) {
        this.eventSearchService = eventSearchService;
    }

    @GetMapping("/events/search")
    @Operation(
            summary = "Search events",
            description = "Search events by keyword with optional date range filtering. " +
                    "Data is synced from PostgreSQL inventory_db via Debezium CDC through Kafka."
    )
    public ResponseEntity<SearchResultPage> searchEvents(
            @Parameter(description = "Search keyword - matches event name, description, venue, and performer")
            @RequestParam(required = false) String keyword,

            @Parameter(description = "Start date filter (ISO format: yyyy-MM-dd'T'HH:mm:ss)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,

            @Parameter(description = "End date filter (ISO format: yyyy-MM-dd'T'HH:mm:ss)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end,

            @Parameter(description = "Page size (default: 10)")
            @RequestParam(defaultValue = "10") int pageSize,

            @Parameter(description = "Page number, zero-based (default: 0)")
            @RequestParam(defaultValue = "0") int page
    ) {
        SearchResultPage result = eventSearchService.searchEvents(keyword, start, end, page, pageSize);
        return ResponseEntity.ok(result);
    }
}