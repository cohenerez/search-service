package com.erez.ticketbot.searchservice.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EventSearchResponse {

    private Long eventId;
    private String name;
    private String description;
    private String eventType;
    private String status;
    private LocalDateTime eventDate;
    private LocalDateTime doorsOpen;
    private Long totalCapacity;
    private Long leftCapacity;
    private BigDecimal ticketPrice;
    private VenueInfo venue;
    private PerformerInfo performer;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class VenueInfo {
        private Long id;
        private String name;
        private String address;
        private String city;
        private Long totalCapacity;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PerformerInfo {
        private Long id;
        private String name;
        private String genre;
    }
}