package com.unibasel.mmir.mysql;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.unibasel.mmir.model.Movie;

import java.io.BufferedReader;
import java.io.FileReader;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class MySQLMovieIndexer {
    private final MySQLConnection dbConnection;
    private final ObjectMapper objectMapper;

    public MySQLMovieIndexer() {
        this.dbConnection = MySQLConnection.getInstance();
        this.objectMapper = new ObjectMapper();
    }

    public void buildIndex(String dataFile, int maxRecords) throws Exception {
        System.out.println("Building MySQL index...");

        // Clear existing data
        clearExistingData();

        List<Movie> movies = readMoviesFromFile(dataFile, maxRecords);
        insertMoviesIntoDatabase(movies);

        System.out.println("✅ Successfully indexed " + movies.size() + " movies in MySQL");
    }

    private void clearExistingData() throws SQLException {
        String sql = "TRUNCATE TABLE movies";
        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            stmt.executeUpdate();
        }
    }

    private List<Movie> readMoviesFromFile(String dataFile, int maxRecords) throws Exception {
        List<Movie> movies = new ArrayList<>();
        int count = 0;

        try (BufferedReader reader = new BufferedReader(new FileReader(dataFile))) {
            String line;
            while ((line = reader.readLine()) != null && count < maxRecords) {
                JsonNode jsonNode = objectMapper.readTree(line);
                Movie movie = parseMovieFromJson(jsonNode);
                if (movie != null) {
                    movies.add(movie);
                    count++;
                }

                if (count % 100 == 0) {
                    System.out.println("Processed " + count + " movies...");
                }
            }
        }

        return movies;
    }

    private Movie parseMovieFromJson(JsonNode jsonNode) {
        try {
            Movie movie = new Movie();

            movie.setTitle(jsonNode.path("title").asText(""));
            movie.setOverview(jsonNode.path("overview").asText(""));

            // correct year field
            movie.setYear(jsonNode.path("year").asInt(0));

            movie.setRuntime(jsonNode.path("runtime").asInt(0));

            // correct rating field
            movie.setRating(jsonNode.path("rating").asDouble(0.0));

            // genres is a list of strings
            if (jsonNode.has("genres") && jsonNode.get("genres").isArray()) {
                List<String> genres = new ArrayList<>();
                for (JsonNode genre : jsonNode.get("genres")) {
                    genres.add(genre.asText());
                }
                movie.setGenres(genres.toArray(new String[0]));
            }

            return movie;

        } catch (Exception e) {
            System.err.println("Error parsing movie JSON: " + e.getMessage());
            return null;
        }
    }


    private int extractYearFromDate(String date) {
        if (date == null || date.length() < 4) return 0;
        try {
            return Integer.parseInt(date.substring(0, 4));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void insertMoviesIntoDatabase(List<Movie> movies) throws SQLException {
        String sql = "INSERT INTO movies (title, overview, release_year, runtime, rating, genres) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection conn = dbConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            int batchSize = 100;
            int count = 0;

            for (Movie movie : movies) {
                stmt.setString(1, movie.getTitle());
                stmt.setString(2, movie.getOverview());
                stmt.setInt(3, movie.getYear());
                stmt.setInt(4, movie.getRuntime());
                stmt.setDouble(5, movie.getRating());

                // Convert genres list to JSON string for MySQL JSON type
                // Fixed: Use length check instead of isEmpty() for array
                if (movie.getGenres() != null && movie.getGenres().length > 0) {
                    String genresJson = objectMapper.writeValueAsString(movie.getGenres());
                    stmt.setString(6, genresJson);
                } else {
                    stmt.setString(6, "[]");
                }

                stmt.addBatch();
                count++;

                if (count % batchSize == 0) {
                    stmt.executeBatch();
                    System.out.println("Inserted " + count + " movies...");
                }
            }

            // Execute remaining batch
            stmt.executeBatch();
        } catch (Exception e) {
            System.err.println("Error inserting movies: " + e.getMessage());
            throw new SQLException(e);
        }
    }

    public void close() {
        dbConnection.closeConnection();
    }
}