package com.unibasel.mmir.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Arrays;

public class Movie {
    private int index;
    private String imdbId;
    private String title;
    private String overview;
    private String tagline;
    private String cast;
    private String[] genres;
    private int runtime;
    private double rating;
    private int year;

    // Default constructor
    public Movie() {}

    // Parameterized constructor
    public Movie(int index, String imdbId, String title, String overview,
                 String tagline, String cast, String[] genres,
                 int runtime, double rating, int year) {
        this.index = index;
        this.imdbId = imdbId;
        this.title = title;
        this.overview = overview;
        this.tagline = tagline;
        this.cast = cast;
        this.genres = genres;
        this.runtime = runtime;
        this.rating = rating;
        this.year = year;
    }

    // Getters and setters
    public int getIndex() { return index; }
    public void setIndex(int index) { this.index = index; }

    @JsonProperty("imdb_id")
    public String getImdbId() { return imdbId; }
    public void setImdbId(String imdbId) { this.imdbId = imdbId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getOverview() { return overview; }
    public void setOverview(String overview) { this.overview = overview; }

    public String getTagline() { return tagline; }
    public void setTagline(String tagline) { this.tagline = tagline; }

    public String getCast() { return cast; }
    public void setCast(String cast) { this.cast = cast; }

    public String[] getGenres() { return genres; }
    public void setGenres(String[] genres) { this.genres = genres; }

    public int getRuntime() { return runtime; }
    public void setRuntime(int runtime) { this.runtime = runtime; }

    public double getRating() { return rating; }
    public void setRating(double rating) { this.rating = rating; }

    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }

    @Override
    public String toString() {
        return String.format("Movie{title='%s', year=%d, rating=%.1f, genres=%s}",
                title, year, rating, Arrays.toString(genres));
    }
}