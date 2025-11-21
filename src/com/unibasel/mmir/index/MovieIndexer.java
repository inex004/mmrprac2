package com.unibasel.mmir.index;

import com.unibasel.mmir.model.Movie;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.lucene.analysis.Analyzer;
import org.apache.lucene.analysis.standard.StandardAnalyzer;
import org.apache.lucene.document.*;
import org.apache.lucene.index.IndexWriter;
import org.apache.lucene.index.IndexWriterConfig;
import org.apache.lucene.store.Directory;
import org.apache.lucene.store.FSDirectory;

import java.io.BufferedReader;
import java.io.FileReader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class MovieIndexer {
    private final String indexDir;
    private final Analyzer analyzer;

    public MovieIndexer(String indexDir) {
        this.indexDir = indexDir;
        this.analyzer = new StandardAnalyzer();
    }

    public int buildIndex(String jsonlFilePath, int maxRecords) throws Exception {
        System.out.println("Building Lucene index...");

        Path path = Paths.get(indexDir);
        Directory directory = FSDirectory.open(path);
        IndexWriterConfig config = new IndexWriterConfig(analyzer);
        config.setOpenMode(IndexWriterConfig.OpenMode.CREATE);

        IndexWriter writer = new IndexWriter(directory, config);

        List<Movie> movies = readMoviesFromJsonl(jsonlFilePath, maxRecords);
        int indexedCount = 0;

        for (Movie movie : movies) {
            Document doc = createDocument(movie);
            writer.addDocument(doc);
            indexedCount++;
        }

        writer.commit();
        writer.close();
        directory.close();
        analyzer.close();

        System.out.println("Successfully indexed " + indexedCount + " movies");
        return indexedCount;
    }

    private List<Movie> readMoviesFromJsonl(String filePath, int maxRecords) throws Exception {
        List<Movie> movies = new ArrayList<>();
        ObjectMapper mapper = new ObjectMapper();

        try (BufferedReader reader = new BufferedReader(new FileReader(filePath))) {
            String line;
            int count = 0;
            while ((line = reader.readLine()) != null && count < maxRecords) {
                Movie movie = mapper.readValue(line, Movie.class);
                movies.add(movie);
                count++;
            }
        }

        return movies;
    }

    private Document createDocument(Movie movie) {
        Document doc = new Document();

        // Text fields
        doc.add(new TextField("title", movie.getTitle(), Field.Store.YES));
        doc.add(new TextField("overview", movie.getOverview(), Field.Store.YES));

        if (movie.getTagline() != null && !movie.getTagline().isEmpty()) {
            doc.add(new TextField("tagline", movie.getTagline(), Field.Store.YES));
        }

        if (movie.getCast() != null && !movie.getCast().isEmpty()) {
            doc.add(new TextField("cast", movie.getCast(), Field.Store.YES));
        }

        // Genres as multiple string fields
        if (movie.getGenres() != null) {
            for (String genre : movie.getGenres()) {
                doc.add(new StringField("genre", genre, Field.Store.YES));
            }
        }

        // Numeric fields as StringField for compatibility
        doc.add(new StringField("year", String.valueOf(movie.getYear()), Field.Store.YES));
        doc.add(new StringField("rating", String.valueOf(movie.getRating()), Field.Store.YES));
        doc.add(new StringField("runtime", String.valueOf(movie.getRuntime()), Field.Store.YES));

        // Metadata fields
        doc.add(new StringField("imdb_id", movie.getImdbId(), Field.Store.YES));
        doc.add(new StringField("index", String.valueOf(movie.getIndex()), Field.Store.YES));

        return doc;
    }
}