package com.unibasel.mmir.mysql;

import com.unibasel.mmir.mysql.MySQLConnection;
import com.unibasel.mmir.mysql.MySQLMovieIndexer;
import com.unibasel.mmir.mysql.MySQLMovieSearcher;
import com.unibasel.mmir.model.SearchResult;

public class MySQLSetupTest {
    public static void main(String[] args) {
        try {
            System.out.println("🚀 Testing MySQL Setup...");

            // Test connection
            MySQLConnection connection = MySQLConnection.getInstance();
            connection.getConnection();
            System.out.println("✅ Connection successful");

            // Test indexing with small dataset first
            MySQLMovieIndexer indexer = new MySQLMovieIndexer();
            indexer.buildIndex("data/movie_dataset.jsonl", 100);
            System.out.println("✅ Indexing successful");

            // Test search
            MySQLMovieSearcher searcher = new MySQLMovieSearcher();
            SearchResult result = searcher.search("star wars", null, null, null, 5);
            System.out.println("✅ Search successful - Found " + result.getTotalHits() + " results");

            // Display results
            result.getMovies().forEach(movie ->
                    System.out.println("  - " + movie.getTitle() + " (" + movie.getYear() + ")")
            );

            // Cleanup
            searcher.close();
            connection.closeConnection();

        } catch (Exception e) {
            System.err.println("❌ Setup failed: " + e.getMessage());
            e.printStackTrace();
        }
    }
}