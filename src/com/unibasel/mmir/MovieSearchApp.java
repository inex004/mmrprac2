package com.unibasel.mmir;

import com.unibasel.mmir.index.MovieIndexer;
import com.unibasel.mmir.model.Movie;
import com.unibasel.mmir.model.SearchResult;
import com.unibasel.mmir.search.BasicMovieSearcher;
import com.unibasel.mmir.search.EnhancedMovieSearcher;
import org.apache.commons.cli.*;

import java.util.*;

public class MovieSearchApp {
    private static final String INDEX_DIR = "lucene_index";
    private static final String DATA_FILE = "data/movie_dataset.jsonl";
    public static final int DEFAULT_MAX_RECORDS = 1000;

    private MovieIndexer indexer;
    private BasicMovieSearcher basicSearcher;
    private EnhancedMovieSearcher enhancedSearcher;

    public void runInteractiveMode() {
        System.out.println("🎬 MMIR Movie Search Engine - University of Basel");
        System.out.println("=================================================");

        // Use try-with-resources for automatic Scanner management
        try (Scanner scanner = new Scanner(System.in)) {
            boolean running = true;

            // Initialize index
            initializeIndex(DEFAULT_MAX_RECORDS);

            while (running) {
                printMainMenu();
                String choice = scanner.nextLine().trim();

                switch (choice) {
                    case "1":
                        basicSearch(scanner);
                        break;
                    case "2":
                        enhancedSearch(scanner);
                        break;
                    case "3":
                        rebuildIndex(scanner);
                        break;
                    case "4":
                        running = false;
                        System.out.println("Goodbye! 👋");
                        break;
                    default:
                        System.out.println("Invalid option. Please try again.");
                }
            }
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            closeResources();
            // Scanner is automatically closed by try-with-resources
        }
    }

    public void runCommandLineMode(String[] args) {
        Options options = createCommandLineOptions();
        CommandLineParser parser = new DefaultParser();

        try {
            CommandLine cmd = parser.parse(options, args);

            if (cmd.hasOption("index")) {
                int maxRecords = cmd.hasOption("maxRecords") ?
                        Integer.parseInt(cmd.getOptionValue("maxRecords")) : DEFAULT_MAX_RECORDS;
                buildIndex(maxRecords);
            }

            if (cmd.hasOption("search")) {
                String query = cmd.getOptionValue("search");
                Integer minYear = cmd.hasOption("minYear") ?
                        Integer.parseInt(cmd.getOptionValue("minYear")) : null;
                Integer maxYear = cmd.hasOption("maxYear") ?
                        Integer.parseInt(cmd.getOptionValue("maxYear")) : null;
                Double minRating = cmd.hasOption("minRating") ?
                        Double.parseDouble(cmd.getOptionValue("minRating")) : null;

                performBasicSearch(query, minYear, maxYear, minRating, 10);
            }

            if (cmd.hasOption("fuzzy")) {
                String query = cmd.getOptionValue("fuzzy");
                performFuzzySearch(query, 0.8f, 10);
            }

        } catch (ParseException e) {
            System.err.println("Error parsing command line: " + e.getMessage());
            printHelp(options);
        } catch (Exception e) {
            System.err.println("Error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            closeResources();
        }
    }

    private Options createCommandLineOptions() {
        Options options = new Options();

        options.addOption("h", "help", false, "Show help");
        options.addOption("i", "index", false, "Build index");
        options.addOption("m", "maxRecords", true, "Maximum records to index");
        options.addOption("s", "search", true, "Search query");
        options.addOption("y1", "minYear", true, "Minimum year filter");
        options.addOption("y2", "maxYear", true, "Maximum year filter");
        options.addOption("r", "minRating", true, "Minimum rating filter");
        options.addOption("f", "fuzzy", true, "Fuzzy search query");

        return options;
    }

    private void printHelp(Options options) {
        HelpFormatter formatter = new HelpFormatter();
        formatter.printHelp("MovieSearchApp", options);
    }

    private void printMainMenu() {
        System.out.println("\n=== MAIN MENU ===");
        System.out.println("1. 🔍 Basic Search");
        System.out.println("2. 🚀 Enhanced Search");
        System.out.println("3. 🔄 Rebuild Index");
        System.out.println("4. ❌ Exit");
        System.out.print("Choose option (1-4): ");
    }

    private void initializeIndex(int maxRecords) throws Exception {
        System.out.println("Initializing search engine...");
        this.indexer = new MovieIndexer(INDEX_DIR);
        buildIndex(maxRecords);

        this.basicSearcher = new BasicMovieSearcher(INDEX_DIR);
        this.enhancedSearcher = new EnhancedMovieSearcher(INDEX_DIR);
    }

    private void buildIndex(int maxRecords) throws Exception {
        indexer.buildIndex(DATA_FILE, maxRecords);
    }

    private void rebuildIndex(Scanner scanner) throws Exception {
        System.out.print("Enter maximum records to index (default 1000): ");
        String input = scanner.nextLine().trim();
        int maxRecords = input.isEmpty() ? DEFAULT_MAX_RECORDS : Integer.parseInt(input);

        buildIndex(maxRecords);

        // Reinitialize searchers
        if (basicSearcher != null) basicSearcher.close();
        if (enhancedSearcher != null) enhancedSearcher.close();

        basicSearcher = new BasicMovieSearcher(INDEX_DIR);
        enhancedSearcher = new EnhancedMovieSearcher(INDEX_DIR);

        System.out.println("✅ Index rebuilt successfully!");
    }

    private void basicSearch(Scanner scanner) throws Exception {
        System.out.println("\n=== BASIC SEARCH ===");
        System.out.print("Enter search query: ");
        String query = scanner.nextLine().trim();

        if (query.isEmpty()) {
            System.out.println("Query cannot be empty!");
            return;
        }

        System.out.print("Minimum year (optional): ");
        String minYearStr = scanner.nextLine().trim();
        Integer minYear = minYearStr.isEmpty() ? null : Integer.parseInt(minYearStr);

        System.out.print("Maximum year (optional): ");
        String maxYearStr = scanner.nextLine().trim();
        Integer maxYear = maxYearStr.isEmpty() ? null : Integer.parseInt(maxYearStr);

        System.out.print("Minimum rating (optional): ");
        String minRatingStr = scanner.nextLine().trim();
        Double minRating = minRatingStr.isEmpty() ? null : Double.parseDouble(minRatingStr);

        performBasicSearch(query, minYear, maxYear, minRating, 10);
    }

    private void performBasicSearch(String query, Integer minYear, Integer maxYear,
                                    Double minRating, int maxResults) throws Exception {
        SearchResult result = basicSearcher.search(query, minYear, maxYear, minRating, maxResults);
        displayResults(result);
    }

    private void enhancedSearch(Scanner scanner) throws Exception {
        System.out.println("\n=== ENHANCED SEARCH ===");
        System.out.println("1. Fuzzy Search");
        System.out.println("2. Spell-Checked Search");
        System.out.println("3. Faceted Search");
        System.out.println("4. Paginated Search");
        System.out.print("Choose option (1-4): ");

        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                fuzzySearch(scanner);
                break;
            case "2":
                spellCheckedSearch(scanner);
                break;
            case "3":
                facetedSearch(scanner);
                break;
            case "4":
                paginatedSearch(scanner);
                break;
            default:
                System.out.println("Invalid option.");
        }
    }

    private void fuzzySearch(Scanner scanner) throws Exception {
        System.out.print("Enter search query (use ? for fuzzy terms): ");
        String query = scanner.nextLine().trim();

        System.out.print("Fuzziness level (0.1-1.0, default 0.8): ");
        String fuzzinessStr = scanner.nextLine().trim();
        float fuzziness = fuzzinessStr.isEmpty() ? 0.8f : Float.parseFloat(fuzzinessStr);

        performFuzzySearch(query, fuzziness, 10);
    }

    private void performFuzzySearch(String query, float fuzziness, int maxResults) throws Exception {
        SearchResult result = enhancedSearcher.fuzzySearch(query, fuzziness, maxResults);
        displayResults(result);
    }

    private void spellCheckedSearch(Scanner scanner) throws Exception {
        System.out.print("Enter search query: ");
        String query = scanner.nextLine().trim();

        String correctedQuery = enhancedSearcher.checkSpelling(query);
        if (!correctedQuery.equals(query)) {
            System.out.print("Use corrected query '" + correctedQuery + "'? (y/n): ");
            String useCorrected = scanner.nextLine().trim();
            if (useCorrected.equalsIgnoreCase("y")) {
                query = correctedQuery;
            }
        }

        performBasicSearch(query, null, null, null, 10);
    }

    private void facetedSearch(Scanner scanner) throws Exception {
        System.out.println("\nAvailable facets:");
        Map<String, List<String>> facets = enhancedSearcher.getAvailableFacets();
        for (Map.Entry<String, List<String>> facet : facets.entrySet()) {
            System.out.println("  " + facet.getKey() + ": " + String.join(", ", facet.getValue()));
        }

        Map<String, String> activeFacets = new HashMap<>();

        System.out.print("Enter facet type (decade/genre/min_rating): ");
        String facetType = scanner.nextLine().trim();
        System.out.print("Enter facet value: ");
        String facetValue = scanner.nextLine().trim();

        activeFacets.put(facetType, facetValue);

        System.out.print("Enter search query (optional): ");
        String query = scanner.nextLine().trim();
        if (query.isEmpty()) {
            query = "*"; // Match all
        }

        SearchResult result = enhancedSearcher.facetedSearch(query, activeFacets, 20);
        displayResults(result);

        System.out.print("\nRefine search with another facet? (y/n): ");
        String refine = scanner.nextLine().trim();
        if (refine.equalsIgnoreCase("y")) {
            facetedSearch(scanner);
        }
    }

    private void paginatedSearch(Scanner scanner) throws Exception {
        System.out.print("Enter search query: ");
        String query = scanner.nextLine().trim();

        int currentPage = 1;
        boolean browsing = true;

        while (browsing) {
            SearchResult result = enhancedSearcher.searchWithPagination(
                    query, currentPage, 10, null, null, null);

            displayPagedResults(result);

            System.out.print("Options: (n)ext, (p)revious, (q)uit: ");
            String option = scanner.nextLine().trim().toLowerCase();

            switch (option) {
                case "n":
                    if (currentPage < result.getTotalPages()) {
                        currentPage++;
                    } else {
                        System.out.println("Already on last page!");
                    }
                    break;
                case "p":
                    if (currentPage > 1) {
                        currentPage--;
                    } else {
                        System.out.println("Already on first page!");
                    }
                    break;
                case "q":
                    browsing = false;
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
    }

    private void displayResults(SearchResult result) {
        System.out.println("\n🎯 Found " + result.getTotalHits() + " results:");
        System.out.println("=========================================");

        if (result.getMovies().isEmpty()) {
            System.out.println("No movies found. Try a different search term.");
            return;
        }

        int rank = 1;
        for (Movie movie : result.getMovies()) {
            System.out.println(rank + ". " + movie.getTitle() + " (" + movie.getYear() + ")");
            System.out.println("   Rating: " + movie.getRating() + " | Runtime: " + movie.getRuntime() + " min");
            System.out.println("   Genres: " + String.join(", ", movie.getGenres()));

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

    private void displayPagedResults(SearchResult result) {
        System.out.println("\n📄 Page " + result.getCurrentPage() + " of " + result.getTotalPages() +
                " | Total results: " + result.getTotalHits());
        System.out.println("=========================================");

        if (result.getMovies().isEmpty()) {
            System.out.println("No movies found on this page.");
            return;
        }

        // Remove redundant startRank variable
        int rank = (result.getCurrentPage() - 1) * 10 + 1;
        for (Movie movie : result.getMovies()) {
            System.out.println(rank + ". " + movie.getTitle() + " (" + movie.getYear() + ")");
            System.out.println("   Rating: " + movie.getRating() + " | Genres: " +
                    String.join(", ", movie.getGenres()));
            System.out.println("-----------------------------------------");
            rank++;
        }

        if (result.getCurrentPage() < result.getTotalPages()) {
            System.out.println("➡️  Type 'n' for next page");
        }
        if (result.getCurrentPage() > 1) {
            System.out.println("⬅️  Type 'p' for previous page");  // Fixed typo
        }
    }

    private void closeResources() {
        try {
            if (basicSearcher != null) basicSearcher.close();
            if (enhancedSearcher != null) enhancedSearcher.close();
        } catch (Exception e) {
            System.err.println("Error closing resources: " + e.getMessage());
        }
    }
}