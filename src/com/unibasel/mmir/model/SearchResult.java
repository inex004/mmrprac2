package com.unibasel.mmir.model;

import java.util.List;

public class SearchResult {
    private List<Movie> movies;
    private long totalHits;
    private int currentPage;
    private int totalPages;
    private String searchType;

    public SearchResult(List<Movie> movies, long totalHits) {
        this(movies, totalHits, 1, 1, "basic");
    }

    public SearchResult(List<Movie> movies, long totalHits, int currentPage, int totalPages, String searchType) {
        this.movies = movies;
        this.totalHits = totalHits;
        this.currentPage = currentPage;
        this.totalPages = totalPages;
        this.searchType = searchType;
    }

    // Getters and setters
    public List<Movie> getMovies() { return movies; }
    public void setMovies(List<Movie> movies) { this.movies = movies; }

    public long getTotalHits() { return totalHits; }
    public void setTotalHits(long totalHits) { this.totalHits = totalHits; }

    public int getCurrentPage() { return currentPage; }
    public void setCurrentPage(int currentPage) { this.currentPage = currentPage; }

    public int getTotalPages() { return totalPages; }
    public void setTotalPages(int totalPages) { this.totalPages = totalPages; }

    public String getSearchType() { return searchType; }
    public void setSearchType(String searchType) { this.searchType = searchType; }
}