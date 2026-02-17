package com.erez.ticketbot.searchservice.dto;



import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResultPage {

    private List<EventSearchResponse> events;
    private int page;
    private int pageSize;
    private long totalElements;
    private int totalPages;
}