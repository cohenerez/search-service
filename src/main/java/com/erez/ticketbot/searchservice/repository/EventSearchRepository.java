package com.erez.ticketbot.searchservice.repository;

import com.erez.ticketbot.searchservice.entity.EventDocument;
import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface EventSearchRepository extends ElasticsearchRepository<EventDocument, String> {

    Optional<EventDocument> findByEventId(Long eventId);

    void deleteByEventId(Long eventId);
}