package com.unibasel.mmir.mysql;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unibasel.mmir.model.Movie;
import com.unibasel.mmir.model.SearchResult;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class MySQLMovieSearcher {
    private final MySQLConnection dbConnection;
    private final ObjectMapper objectMapper;

    public MySQLMovieSearcher() {
        this.dbConnection = MySQLConnection.getInstance();
        this.objectMapper = new ObjectMapper();
    }

    public SearchResult search(String query, Integer minYear, Integer maxYear,
                               Double minRating, int maxResults) throws SQLException {

        StringBuilder sql = new StringBuilder();
        List<Object> parameters = new ArrayList<>();

        // MySQL full-text search using MATCH AGAINST
        sql.append("SELECT *, MATCH(title, overview) AGAINST(? IN NATURAL LANGUAGE MODE) as relevance ");
        sql.append("FROM movies ");
        sql.append("WHERE MATCH(title, overview) AGAINST(? IN NATURAL LANGUAGE MODE) ");

        parameters.add(query);
        parameters.add(query);

        // Add filters
        if (minYear != null) {
            sql.append("AND release_year >= ? ");
            parameters.add(minYear);
        }

        if (maxYear != null) {
            sql.append("AND release_year <= ? ");
            parameters.add(maxYear);
        }

        if (minRating != null) {
            sql.append("AND rating >= ? ");
            parameters.add(minRating);
        }

        sql.append("ORDER BY relevance DESC, rating DESC ");
        sql.append("LIMIT ?");
        parameters.add(maxResults);

        List<Movie> movies = new ArrayList<>();
        int totalHits; // Removed redundant initializer

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            // Set parameters
            for (int i = 0; i < parameters.size(); i++) {
                stmt.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    movies.add(mapResultSetToMovie(rs));
                }
            }

            // Get total count for the search
            totalHits = getTotalCount(query, minYear, maxYear, minRating);
        } catch (Exception e) {
            System.err.println("Search error: " + e.getMessage());
            throw new SQLException(e);
        }

        // Fixed SearchResult constructor call
        return new SearchResult(movies, totalHits);
    }

    private int getTotalCount(String query, Integer minYear, Integer maxYear, Double minRating) throws SQLException {
        StringBuilder sql = new StringBuilder();
        List<Object> parameters = new ArrayList<>();

        sql.append("SELECT COUNT(*) FROM movies ");
        sql.append("WHERE MATCH(title, overview) AGAINST(? IN NATURAL LANGUAGE MODE) ");
        parameters.add(query);

        if (minYear != null) {
            sql.append("AND release_year >= ? ");
            parameters.add(minYear);
        }

        if (maxYear != null) {
            sql.append("AND release_year <= ? ");
            parameters.add(maxYear);
        }

        if (minRating != null) {
            sql.append("AND rating >= ? ");
            parameters.add(minRating);
        }

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql.toString())) {

            for (int i = 0; i < parameters.size(); i++) {
                stmt.setObject(i + 1, parameters.get(i));
            }

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }

        return 0;
    }

    private Movie mapResultSetToMovie(ResultSet rs) throws SQLException {
        try {
            Movie movie = new Movie();
            movie.setTitle(rs.getString("title"));
            movie.setOverview(rs.getString("overview"));
            movie.setYear(rs.getInt("release_year"));
            movie.setRuntime(rs.getInt("runtime"));
            movie.setRating(rs.getDouble("rating"));

            // Parse genres from JSON
            String genresJson = rs.getString("genres");
            if (genresJson != null && !genresJson.isEmpty()) {
                List<String> genres = objectMapper.readValue(genresJson, new TypeReference<>() {}); // Fixed diamond operator
                // Convert List<String> to String[] for Movie.setGenres()
                movie.setGenres(genres.toArray(new String[0]));
            }

            return movie;
        } catch (Exception e) {
            System.err.println("Error mapping result set: " + e.getMessage());
            throw new SQLException(e);
        }
    }

    public void close() {
        dbConnection.closeConnection();
    }
}