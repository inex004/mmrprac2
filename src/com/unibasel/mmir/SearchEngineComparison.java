package com.unibasel.mmir;

import com.unibasel.mmir.mysql.MySQLMovieIndexer;
import com.unibasel.mmir.mysql.MySQLMovieSearcher;
import com.unibasel.mmir.model.SearchResult;
import com.unibasel.mmir.search.BasicMovieSearcher;
import com.unibasel.mmir.index.MovieIndexer;

public class SearchEngineComparison {
    private static final String INDEX_DIR = "lucene_index";
    private static final String DATA_FILE = "data/movie_dataset.jsonl";
    private static final int MAX_RECORDS = 1000;

    public static void main(String[] args) {
        try {
            System.out.println("🔍 SEARCH ENGINE COMPARISON: MySQL vs Lucene");
            System.out.println("=============================================");

            // Test queries
            String[] testQueries = {"star wars", "action", "love", "christopher nolan"};

            // Initialize both engines
            System.out.println("\n🔄 Initializing search engines...");

            // MySQL Setup
            long mysqlIndexStart = System.currentTimeMillis();
            MySQLMovieIndexer mysqlIndexer = new MySQLMovieIndexer();
            mysqlIndexer.buildIndex(DATA_FILE, MAX_RECORDS);
            long mysqlIndexTime = System.currentTimeMillis() - mysqlIndexStart;
            MySQLMovieSearcher mysqlSearcher = new MySQLMovieSearcher();

            // Lucene Setup
            long luceneIndexStart = System.currentTimeMillis();
            MovieIndexer luceneIndexer = new MovieIndexer(INDEX_DIR);
            luceneIndexer.buildIndex(DATA_FILE, MAX_RECORDS);
            long luceneIndexTime = System.currentTimeMillis() - luceneIndexStart;
            BasicMovieSearcher luceneSearcher = new BasicMovieSearcher(INDEX_DIR);

            System.out.println("\n📊 INDEXING PERFORMANCE:");
            System.out.println("MySQL: " + mysqlIndexTime + "ms");
            System.out.println("Lucene: " + luceneIndexTime + "ms");

            // Run search comparisons
            System.out.println("\n🔍 SEARCH PERFORMANCE COMPARISON:");
            System.out.println("=================================");

            for (String query : testQueries) {
                System.out.println("\nQuery: '" + query + "'");
                System.out.println("-".repeat(50));

                // MySQL Search
                long mysqlSearchStart = System.currentTimeMillis();
                SearchResult mysqlResult = mysqlSearcher.search(query, null, null, null, 10);
                long mysqlSearchTime = System.currentTimeMillis() - mysqlSearchStart;

                // Lucene Search
                long luceneSearchStart = System.currentTimeMillis();
                SearchResult luceneResult = luceneSearcher.search(query, null, null, null, 10);
                long luceneSearchTime = System.currentTimeMillis() - luceneSearchStart;

                // Display results
                System.out.println("🔹 MySQL: " + mysqlResult.getTotalHits() + " results in " + mysqlSearchTime + "ms");
                System.out.println("🔸 Lucene: " + luceneResult.getTotalHits() + " results in " + luceneSearchTime + "ms");

                // Compare top results
                System.out.println("Top 3 Results Comparison:");
                System.out.println("MySQL -> " + getTopTitles(mysqlResult));
                System.out.println("Lucene -> " + getTopTitles(luceneResult));
            }

            // Cleanup
            mysqlSearcher.close();
            luceneSearcher.close();

            System.out.println("\n✅ Comparison completed!");

        } catch (Exception e) {
            System.err.println("Comparison failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static String getTopTitles(SearchResult result) {
        if (result.getMovies().isEmpty()) return "No results";

        StringBuilder sb = new StringBuilder();
        int limit = Math.min(3, result.getMovies().size());
        for (int i = 0; i < limit; i++) {
            if (i > 0) sb.append(", ");
            sb.append(result.getMovies().get(i).getTitle());
        }
        return sb.toString();
    }
}