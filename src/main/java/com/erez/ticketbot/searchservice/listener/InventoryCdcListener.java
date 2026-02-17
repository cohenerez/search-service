package com.erez.ticketbot.searchservice.listener;
import com.erez.ticketbot.searchservice.entity.EventDocument;
import com.erez.ticketbot.searchservice.service.EventSearchService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Slf4j
public class InventoryCdcListener {

    private final EventSearchService eventSearchService;
    private final ObjectMapper objectMapper;
    private final ConcurrentHashMap<Long, EventDocument.VenueInfo> venueCache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, EventDocument.PerformerInfo> performerCache = new ConcurrentHashMap<>();

    @Autowired
    public InventoryCdcListener(EventSearchService eventSearchService, ObjectMapper objectMapper) {
        this.eventSearchService = eventSearchService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "inventory-cdc.public.event",
            groupId = "search-service-cdc"
    )
    public void handleEventChange(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            if (isDeleted(node)) {
                Long eventId = node.get("id").asLong();
                eventSearchService.deleteEvent(eventId);
                log.info("CDC [event-delete]: Removed event {} from Elasticsearch", eventId);
                return;
            }
            EventDocument eventDocument = mapToEventDocument(node);
            eventSearchService.indexEvent(eventDocument);
            log.info("CDC [event-upsert]: Synced to Elasticsearch - eventId={}, name='{}'", eventDocument.getEventId(), eventDocument.getName());

        } catch (Exception e) {
            log.error("CDC [event]: Failed to process change: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "inventory-cdc.public.venue",
            groupId = "search-service-cdc"
    )
    public void handleVenueChange(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);

            if (isDeleted(node)) {
                Long venueId = node.get("id").asLong();
                venueCache.remove(venueId);
                log.info("CDC [venue-delete]: Removed venue {} from cache", venueId);
                return;
            }
            Long venueId = node.get("id").asLong();
            EventDocument.VenueInfo venueInfo = EventDocument.VenueInfo.builder()
                    .id(venueId)
                    .name(getTextOrNull(node, "name"))
                    .address(getTextOrNull(node, "address"))
                    .city(getTextOrNull(node, "city"))
                    .totalCapacity(getLongOrNull(node, "total_capacity"))
                    .build();

            venueCache.put(venueId, venueInfo);
            log.info("CDC [venue-upsert]: Updated venue cache - venueId={}, name='{}'", venueId, venueInfo.getName());

        } catch (Exception e) {
            log.error("CDC [venue]: Failed to process change: {}", e.getMessage(), e);
        }
    }

    @KafkaListener(
            topics = "inventory-cdc.public.performer",
            groupId = "search-service-cdc"
    )

    public void handlePerformerChange(String message) {
        try {
            JsonNode node = objectMapper.readTree(message);
            if (isDeleted(node)) {
                Long performerId = node.get("id").asLong();
                performerCache.remove(performerId);
                log.info("CDC [performer-delete]: Removed performer {} from cache", performerId);
                return;
            }

            Long performerId = node.get("id").asLong();
            EventDocument.PerformerInfo performerInfo = EventDocument.PerformerInfo.builder()
                    .id(performerId)
                    .name(getTextOrNull(node, "name"))
                    .genre(getTextOrNull(node, "genre"))
                    .build();

            performerCache.put(performerId, performerInfo);
            log.info("CDC [performer-upsert]: Updated performer cache - performerId={}, name='{}'",
                    performerId, performerInfo.getName());

        } catch (Exception e) {
            log.error("CDC [performer]: Failed to process change: {}", e.getMessage(), e);
        }
    }

    private EventDocument mapToEventDocument(JsonNode node) {
        Long venueId = getLongOrNull(node, "venue_id");
        Long performerId = getLongOrNull(node, "performer_id");
        EventDocument.VenueInfo venueInfo = null;

        if (venueId != null) {
            venueInfo = venueCache.getOrDefault(venueId,EventDocument.VenueInfo.builder().id(venueId).build());
        }

        EventDocument.PerformerInfo performerInfo = null;
        if (performerId != null) {
            performerInfo = performerCache.getOrDefault(performerId,EventDocument.PerformerInfo.builder().id(performerId).build());
        }

        BigDecimal ticketPrice = null;
        if (node.has("ticket_price") && !node.get("ticket_price").isNull()) {
            ticketPrice = new BigDecimal(node.get("ticket_price").asText());
        }

        return EventDocument.builder()
                .id(String.valueOf(node.get("id").asLong()))
                .eventId(node.get("id").asLong())
                .name(getTextOrNull(node, "name"))
                .description(getTextOrNull(node, "description"))
                .eventType(getTextOrNull(node, "event_type"))
                .status(getTextOrNull(node, "status"))
                .eventDate(parseTimestamp(node, "event_date"))
                .doorsOpen(parseTimestamp(node, "doors_open"))
                .totalCapacity(getLongOrNull(node, "total_capacity"))
                .leftCapacity(getLongOrNull(node, "left_capacity"))
                .ticketPrice(ticketPrice)
                .venue(venueInfo)
                .performer(performerInfo)
                .createdAt(parseTimestamp(node, "created_at"))
                .updatedAt(parseTimestamp(node, "updated_at"))
                .build();
    }

    private boolean isDeleted(JsonNode node) {
        return node.has("__deleted") && "true".equals(node.get("__deleted").asText());
    }

    private String getTextOrNull(JsonNode node, String field) {
        return node.has(field) && !node.get(field).isNull()
                ? node.get(field).asText() : null;
    }

    private Long getLongOrNull(JsonNode node, String field) {
        return node.has(field) && !node.get(field).isNull()
                ? node.get(field).asLong() : null;
    }

    private  LocalDateTime parseTimestamp(JsonNode node, String field) {
        if (!node.has(field) || node.get(field).isNull()) {
            return null;
        }
        long value = node.get(field).asLong();

        if (value > 1_000_000_000_000_000L) {
            return LocalDateTime.ofInstant( Instant.ofEpochSecond(value / 1_000_000, (value % 1_000_000) * 1000), ZoneId.systemDefault());
        }
        if (value > 1_000_000_000_000L) {
            return LocalDateTime.ofInstant(  Instant.ofEpochMilli(value), ZoneId.systemDefault());
        }

         return LocalDateTime.ofInstant( Instant.ofEpochSecond(value), ZoneId.systemDefault());


    }



}
