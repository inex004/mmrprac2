package com.unibasel.mmir.search;

import com.unibasel.mmir.model.Movie;
import com.unibasel.mmir.model.SearchResult;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.DirectoryReader;
import org.apache.lucene.index.IndexReader;
import org.apache.lucene.queryparser.classic.MultiFieldQueryParser;
import org.apache.lucene.queryparser.classic.QueryParser;
import org.apache.lucene.search.*;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class BasicMovieSearcher {
    private final String indexDir;
    private final Analyzer analyzer;
    protected IndexReader reader;           // Changed to protected
    protected IndexSearcher searcher;       // Changed to protected
    protected MultiFieldQueryParser queryParser; // Changed to protected

    public BasicMovieSearcher(String indexDir) throws Exception {
        this.indexDir = indexDir;
        this.analyzer = new StandardAnalyzer();
        initializeSearcher();
    }

    private void initializeSearcher() throws Exception {
        Directory directory = FSDirectory.open(Paths.get(indexDir));
        this.reader = DirectoryReader.open(directory);
        this.searcher = new IndexSearcher(reader);

        // Set up field boosting (title and cast are more important)
        Map<String, Float> boosts = new HashMap<>();
        boosts.put("title", 3.0f);
        boosts.put("cast", 2.0f);
        boosts.put("tagline", 1.5f);
        boosts.put("overview", 1.0f);

        String[] searchFields = {"title", "overview", "cast", "tagline"};
        this.queryParser = new MultiFieldQueryParser(searchFields, analyzer, boosts);
    }

    public SearchResult search(String queryStr, Integer minYear, Integer maxYear,
                               Double minRating, int maxResults) throws Exception {
        // Escape special characters in query
        String escapedQuery = QueryParser.escape(queryStr);
        Query query = queryParser.parse(escapedQuery);

        // Build boolean query with filters
        BooleanQuery.Builder booleanBuilder = new BooleanQuery.Builder();
        booleanBuilder.add(query, BooleanClause.Occur.MUST);

        // Apply year filter if specified
        if (minYear != null || maxYear != null) {
            int min = minYear != null ? minYear : 1900;
            int max = maxYear != null ? maxYear : 2100;
            Query yearQuery = TermRangeQuery.newStringRange("year",
                    String.valueOf(min), String.valueOf(max), true, true);
            booleanBuilder.add(yearQuery, BooleanClause.Occur.FILTER);
        }

        // Apply rating filter if specified
        if (minRating != null) {
            Query ratingQuery = TermRangeQuery.newStringRange("rating",
                    String.valueOf(minRating), "10.0", true, true);
            booleanBuilder.add(ratingQuery, BooleanClause.Occur.FILTER);
        }

        BooleanQuery finalQuery = booleanBuilder.build();
        TopDocs topDocs = searcher.search(finalQuery, maxResults);

        List<Movie> movies = new ArrayList<>();
        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document doc = searcher.storedFields().document(scoreDoc.doc);
            Movie movie = documentToMovie(doc, scoreDoc.score);
            movies.add(movie);
        }

        return new SearchResult(movies, topDocs.totalHits.value);
    }

    protected Movie documentToMovie(Document doc, float score) { // Changed to protected
        Movie movie = new Movie();
        movie.setIndex(Integer.parseInt(doc.get("index")));
        movie.setImdbId(doc.get("imdb_id"));
        movie.setTitle(doc.get("title"));
        movie.setOverview(doc.get("overview"));
        movie.setTagline(doc.get("tagline"));
        movie.setCast(doc.get("cast"));
        movie.setYear(Integer.parseInt(doc.get("year")));
        movie.setRating(Double.parseDouble(doc.get("rating")));
        movie.setRuntime(Integer.parseInt(doc.get("runtime")));

        // Extract genres
        String[] genreFields = doc.getValues("genre");
        movie.setGenres(genreFields);

        return movie;
    }

    public void close() throws Exception {
        if (reader != null) {
            reader.close();
        }
        if (analyzer != null) {
            analyzer.close();
        }
    }
}