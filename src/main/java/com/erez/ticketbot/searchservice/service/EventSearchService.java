package com.erez.ticketbot.searchservice.service;

import com.erez.ticketbot.searchservice.dto.EventSearchResponse;
import com.erez.ticketbot.searchservice.dto.SearchResultPage;
import com.erez.ticketbot.searchservice.entity.EventDocument;
import com.erez.ticketbot.searchservice.repository.EventSearchRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Criteria;
import org.springframework.data.elasticsearch.core.query.CriteriaQuery;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Slf4j
public class EventSearchService {

    private final ElasticsearchOperations elasticsearchOperations;
    private final EventSearchRepository eventSearchRepository;

    @Autowired
    public EventSearchService(ElasticsearchOperations elasticsearchOperations, EventSearchRepository eventSearchRepository) {

        this.elasticsearchOperations = elasticsearchOperations;
        this.eventSearchRepository = eventSearchRepository;
    }


    public SearchResultPage searchEvents(String keyword,LocalDateTime startDate,LocalDateTime endDate,int page,int pageSize) {

        log.info("Searching events - keyword: '{}', start: {}, end: {}, page: {}, size: {}", keyword, startDate, endDate, page, pageSize);
        Criteria criteria = new Criteria();
        if (keyword != null && !keyword.isBlank()) {
            criteria = criteria.and(
                    new Criteria("name").matches(keyword)
                            .or("description").matches(keyword)
                            .or("venue.name").matches(keyword)
                            .or("venue.city").matches(keyword)
                            .or("performer.name").matches(keyword)
                            .or("performer.genre").matches(keyword)
            );
        }

        if (startDate != null && endDate != null) {
            criteria = criteria.and("eventDate").between(startDate, endDate);
        } else if (startDate != null) {
            criteria = criteria.and("eventDate").greaterThanEqual(startDate);
        } else if (endDate != null) {
            criteria = criteria.and("eventDate").lessThanEqual(endDate);
        }

        criteria = criteria.and("leftCapacity").greaterThan(0);
        criteria = criteria.and("status").is("ACTIVE");

        Query searchQuery = new CriteriaQuery(criteria).setPageable(PageRequest.of(page, pageSize));
        SearchHits<EventDocument> searchHits = elasticsearchOperations.search( searchQuery, EventDocument.class);
               List<EventSearchResponse> events = searchHits.getSearchHits().stream()
                .map(SearchHit::getContent)
                .map(this::toResponse)
                .toList();
        long totalHits = searchHits.getTotalHits();
        int totalPages = (int) Math.ceil((double) totalHits / pageSize);
        log.info("Search completed - found {} results (total: {})", events.size(), totalHits);
        return SearchResultPage.builder()
                .events(events)
                .page(page)
                .pageSize(pageSize)
                .totalElements(totalHits)
                .totalPages(totalPages)
                .build();
    }


    public void indexEvent(EventDocument eventDocument) {
        eventSearchRepository.save(eventDocument);
        log.info("Indexed event in Elasticsearch: eventId={}, name='{}'",eventDocument.getEventId(), eventDocument.getName());
    }

    public void deleteEvent(Long eventId) {
        eventSearchRepository.findByEventId(eventId).ifPresent(doc -> {
            eventSearchRepository.delete(doc);
            log.info("Deleted event from Elasticsearch index: eventId={}", eventId);
        });
    }

    private EventSearchResponse toResponse(EventDocument doc) {
        EventSearchResponse.VenueInfo venueInfo = null;
        if (doc.getVenue() != null) {
            venueInfo = EventSearchResponse.VenueInfo.builder()
                    .id(doc.getVenue().getId())
                    .name(doc.getVenue().getName())
                    .address(doc.getVenue().getAddress())
                    .city(doc.getVenue().getCity())
                    .totalCapacity(doc.getVenue().getTotalCapacity())
                    .build();
        }

        EventSearchResponse.PerformerInfo performerInfo = null;
        if (doc.getPerformer() != null) {
            performerInfo = EventSearchResponse.PerformerInfo.builder()
                    .id(doc.getPerformer().getId())
                    .name(doc.getPerformer().getName())
                    .genre(doc.getPerformer().getGenre())
                    .build();
        }

        return EventSearchResponse.builder()
                .eventId(doc.getEventId())
                .name(doc.getName())
                .description(doc.getDescription())
                .eventType(doc.getEventType())
                .status(doc.getStatus())
                .eventDate(doc.getEventDate())
                .doorsOpen(doc.getDoorsOpen())
                .totalCapacity(doc.getTotalCapacity())
                .leftCapacity(doc.getLeftCapacity())
                .ticketPrice(doc.getTicketPrice())
                .venue(venueInfo)
                .performer(performerInfo)
                .build();
    }
}