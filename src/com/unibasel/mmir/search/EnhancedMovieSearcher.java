package com.unibasel.mmir.search;

import com.unibasel.mmir.model.Movie;
import com.unibasel.mmir.model.SearchResult;
import org.apache.lucene.document.Document;
import org.apache.lucene.index.Term;
import org.apache.lucene.search.*;
import org.apache.lucene.search.spell.SpellChecker;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.nio.file.Paths;
import java.util.*;

public class EnhancedMovieSearcher extends BasicMovieSearcher {
    private SpellChecker spellChecker;
    private Map<String, List<String>> availableFacets;

    public EnhancedMovieSearcher(String indexDir) throws Exception {
        super(indexDir);
        initializeSpellChecker();
        initializeFacets();
    }

    private void initializeSpellChecker() {
        try {
            Directory spellIndexDir = FSDirectory.open(Paths.get("spell_index"));
            this.spellChecker = new SpellChecker(spellIndexDir);
            System.out.println("Spell checker initialized (simplified implementation)");
        } catch (Exception e) {
            System.out.println("Spell checker initialization skipped: " + e.getMessage());
        }
    }

    private void initializeFacets() {
        this.availableFacets = new HashMap<>();

        availableFacets.put("decade", Arrays.asList("1990s", "2000s", "2010s", "2020s"));
        availableFacets.put("genre", Arrays.asList(
                "Action", "Adventure", "Animation", "Comedy", "Crime",
                "Drama", "Fantasy", "Horror", "Romance", "Sci-Fi"
        ));
        availableFacets.put("min_rating", Arrays.asList("7.0", "7.5", "8.0", "8.5", "9.0"));
    }

    // Fuzzy search
    public SearchResult fuzzySearch(String queryStr, float fuzziness, int maxResults) throws Exception {
        String[] terms = queryStr.split("\\s+");
        BooleanQuery.Builder booleanBuilder = new BooleanQuery.Builder();

        for (String term : terms) {
            if (term.endsWith("?")) {
                String fuzzyTerm = term.substring(0, term.length() - 1);
                FuzzyQuery fuzzyQuery = new FuzzyQuery(new Term("title", fuzzyTerm),
                        (int)((1 - fuzziness) * 2));
                booleanBuilder.add(fuzzyQuery, BooleanClause.Occur.SHOULD);
            } else {
                TermQuery termQuery = new TermQuery(new Term("title", term));
                booleanBuilder.add(termQuery, BooleanClause.Occur.SHOULD);
            }
        }

        // Now we can access searcher directly since it's protected
        TopDocs topDocs = searcher.search(booleanBuilder.build(), maxResults);
        List<Movie> movies = convertTopDocsToMovies(topDocs);

        return new SearchResult(movies, topDocs.totalHits.value, 1, 1, "fuzzy");
    }

    // Automated query expansion
    public SearchResult searchWithExpansion(String queryStr, int minResults, int maxResults) throws Exception {
        SearchResult initialResult = search(queryStr, null, null, null, maxResults);

        if (initialResult.getTotalHits() < minResults) {
            System.out.println("Too few results (" + initialResult.getTotalHits() +
                    "). Expanding search with fuzzy matching...");
            return fuzzySearch(queryStr, 0.7f, maxResults);
        }

        return initialResult;
    }

    // Spell checking
    public String checkSpelling(String query) {
        // Simplified spell check - in real implementation, use the spell checker
        System.out.println("Spell check feature: This is a simplified implementation");
        return query;
    }

    // Faceted search
    public SearchResult facetedSearch(String queryStr, Map<String, String> activeFacets,
                                      int maxResults) throws Exception {
        // Now we can access queryParser directly since it's protected
        Query query = queryParser.parse(queryStr);
        BooleanQuery.Builder booleanBuilder = new BooleanQuery.Builder();
        booleanBuilder.add(query, BooleanClause.Occur.MUST);

        for (Map.Entry<String, String> facet : activeFacets.entrySet()) {
            switch (facet.getKey()) {
                case "decade":
                    addDecadeFilter(booleanBuilder, facet.getValue());
                    break;
                case "genre":
                    addGenreFilter(booleanBuilder, facet.getValue());
                    break;
                case "min_rating":
                    addRatingFilter(booleanBuilder, facet.getValue());
                    break;
            }
        }

        TopDocs topDocs = searcher.search(booleanBuilder.build(), maxResults);
        List<Movie> movies = convertTopDocsToMovies(topDocs);

        return new SearchResult(movies, topDocs.totalHits.value, 1, 1, "faceted");
    }

    // Pagination
    public SearchResult searchWithPagination(String queryStr, int page, int pageSize,
                                             Integer minYear, Integer maxYear, Double minRating) throws Exception {
        int start = (page - 1) * pageSize;
        Query query = queryParser.parse(queryStr);

        BooleanQuery.Builder booleanBuilder = new BooleanQuery.Builder();
        booleanBuilder.add(query, BooleanClause.Occur.MUST);

        // Add filters using TermRangeQuery
        if (minYear != null || maxYear != null) {
            int min = minYear != null ? minYear : 1900;
            int max = maxYear != null ? maxYear : 2100;
            Query yearQuery = TermRangeQuery.newStringRange("year",
                    String.valueOf(min), String.valueOf(max), true, true);
            booleanBuilder.add(yearQuery, BooleanClause.Occur.FILTER);
        }

        if (minRating != null) {
            Query ratingQuery = TermRangeQuery.newStringRange("rating",
                    String.valueOf(minRating), "10.0", true, true);
            booleanBuilder.add(ratingQuery, BooleanClause.Occur.FILTER);
        }

        TopDocs topDocs = searcher.search(booleanBuilder.build(), start + pageSize);

        // Extract only the current page results
        List<Movie> pageResults = new ArrayList<>();
        int end = Math.min(start + pageSize, topDocs.scoreDocs.length);
        for (int i = start; i < end; i++) {
            Document doc = searcher.storedFields().document(topDocs.scoreDocs[i].doc);
            pageResults.add(documentToMovie(doc, topDocs.scoreDocs[i].score));
        }

        int totalPages = (int) Math.ceil((double) topDocs.totalHits.value / pageSize);
        return new SearchResult(pageResults, topDocs.totalHits.value, page, totalPages, "paged");
    }

    private void addDecadeFilter(BooleanQuery.Builder builder, String decade) {
        int startYear, endYear;
        switch (decade) {
            case "1990s": startYear = 1990; endYear = 1999; break;
            case "2000s": startYear = 2000; endYear = 2009; break;
            case "2010s": startYear = 2010; endYear = 2019; break;
            case "2020s": startYear = 2020; endYear = 2029; break;
            default: return;
        }
        Query decadeQuery = TermRangeQuery.newStringRange("year",
                String.valueOf(startYear), String.valueOf(endYear), true, true);
        builder.add(decadeQuery, BooleanClause.Occur.FILTER);
    }

    private void addGenreFilter(BooleanQuery.Builder builder, String genre) {
        Query genreQuery = new TermQuery(new Term("genre", genre));
        builder.add(genreQuery, BooleanClause.Occur.FILTER);
    }

    private void addRatingFilter(BooleanQuery.Builder builder, String minRatingStr) {
        double minRating = Double.parseDouble(minRatingStr);
        Query ratingQuery = TermRangeQuery.newStringRange("rating",
                String.valueOf(minRating), "10.0", true, true);
        builder.add(ratingQuery, BooleanClause.Occur.FILTER);
    }

    private List<Movie> convertTopDocsToMovies(TopDocs topDocs) throws Exception {
        List<Movie> movies = new ArrayList<>();
        for (ScoreDoc scoreDoc : topDocs.scoreDocs) {
            Document doc = searcher.storedFields().document(scoreDoc.doc);
            movies.add(documentToMovie(doc, scoreDoc.score));
        }
        return movies;
    }

    public Map<String, List<String>> getAvailableFacets() {
        return availableFacets;
    }

    @Override
    public void close() throws Exception {
        super.close();
        if (spellChecker != null) {
            spellChecker.close();
        }
    }
}