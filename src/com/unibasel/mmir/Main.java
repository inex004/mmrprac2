package com.unibasel.mmir;

import com.unibasel.mmir.mysql.MySQLMovieIndexer;
import com.unibasel.mmir.mysql.MySQLMovieSearcher;
import com.unibasel.mmir.model.SearchResult;

import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("🎬 MMIR Movie Search Engine - University of Basel");
        System.out.println("=================================================");
        System.out.println("Choose Search Engine:");
        System.out.println("1. Lucene (Default)");
        System.out.println("2. MySQL");
        System.out.print("Choose option (1-2): ");

        String choice = scanner.nextLine().trim();

        if ("2".equals(choice)) {
            runMySQLDemo();
        } else {
            // Run your existing Lucene-based application
            MovieSearchApp app = new MovieSearchApp();
            if (args.length == 0) {
                app.runInteractiveMode();
            } else {
                app.runCommandLineMode(args);
            }
        }

        scanner.close();
    }

    private static void runMySQLDemo() {
        try {
            System.out.println("\n🚀 Starting MySQL Demo...");

            // Initialize MySQL
            MySQLMovieIndexer indexer = new MySQLMovieIndexer();
            indexer.buildIndex("data/movie_dataset.jsonl", 1000);
            MySQLMovieSearcher searcher = new MySQLMovieSearcher();

            Scanner scanner = new Scanner(System.in);
            boolean running = true;

            while (running) {
                System.out.println("\n=== MySQL SEARCH ===");
                System.out.print("Enter search query (or 'quit' to exit): ");
                String query = scanner.nextLine().trim();

                if ("quit".equalsIgnoreCase(query)) {
                    running = false;
                    continue;
                }

                SearchResult result = searcher.search(query, null, null, null, 10);
                displayResults(result);
            }

            searcher.close();
            scanner.close();

        } catch (Exception e) {
            System.err.println("MySQL demo failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void displayResults(SearchResult result) {
        System.out.println("\n🎯 Found " + result.getTotalHits() + " results:");
        System.out.println("=========================================");

        if (result.getMovies().isEmpty()) {
            System.out.println("No movies found. Try a different search term.");
            return;
        }

        int rank = 1;
        for (var movie : result.getMovies()) {
            System.out.println(rank + ". " + movie.getTitle() + " (" + movie.getYear() + ")");
            System.out.println("   Rating: " + movie.getRating() + " | Runtime: " + movie.getRuntime() + " min");

            if (movie.getGenres() != null && movie.getGenres().length > 0) {
                System.out.println("   Genres: " + String.join(", ", movie.getGenres()));
            }

            if (movie.getOverview() != null && !movie.getOverview().isEmpty()) {
                String overview = movie.getOverview();
                if (overview.length() > 100) {
                    overview = overview.substring(0, 100) + "...";
                }
                System.out.println("   Overview: " + overview);
            }

            System.out.println("-----------------------------------------");
            rank++;
        }
    }
}