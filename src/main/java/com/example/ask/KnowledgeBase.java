package com.example.ask;

import jakarta.annotation.PostConstruct;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Loads .md/.txt files, splits them into chunks and finds the most relevant ones
 * using simple TF-IDF keyword scoring. Later, replace search() with embeddings + a vector DB.
 */
@Service
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);
    private static final int CHUNK_SIZE = 500; // characters
    private static final Set<String> STOPWORDS = Set.of(
            "the", "and", "for", "with", "that", "this", "what", "how", "are", "is", "can",
            "you", "does", "from", "into", "when", "which", "use", "used", "about");

    public record Hit(String source, String text, double score) {}

    private record Chunk(String source, String text, Map<String, Integer> tf, int length) {}

    private final List<Chunk> chunks = new ArrayList<>();
    private final Map<String, Integer> docFreq = new HashMap<>();
    private final String notesDir;

    public KnowledgeBase(@Value("${rag.notes-dir}") String notesDir) {
        this.notesDir = notesDir;
    }

    @PostConstruct
    void load() throws IOException {
        Path dir = Path.of(notesDir);
        if (!Files.isDirectory(dir)) {
            log.warn("Notes folder '{}' not found, knowledge base is empty", dir.toAbsolutePath());
            return;
        }
        try (Stream<Path> files = Files.walk(dir)) {
            for (Path file : files.filter(f -> f.toString().toLowerCase().matches(".*\\.(md|txt|pdf)$")).toList()) {
                String content = readFile(file);
                if (content.isBlank()) {
                    log.warn("No text found in '{}' (scanned PDF? it needs OCR)", file.getFileName());
                    continue;
                }
                for (String text : split(content)) {
                    addChunk(file.getFileName().toString(), text);
                }
            }
        }
        log.info("Knowledge base ready: {} chunks from '{}'", chunks.size(), dir);
    }

    private String readFile(Path file) throws IOException {
        if (file.toString().toLowerCase().endsWith(".pdf")) {
            try (PDDocument doc = Loader.loadPDF(file.toFile())) {
                return new PDFTextStripper().getText(doc);
            } catch (IOException e) {
                log.warn("Could not read PDF '{}': {}", file.getFileName(), e.getMessage());
                return "";
            }
        }
        return Files.readString(file);
    }

    /**
     * Split into paragraphs, break any long paragraph into sentences
     * (PDF text often has no blank lines), then merge up to ~CHUNK_SIZE characters.
     */
    private List<String> split(String content) {
        List<String> units = new ArrayList<>();
        for (String para : content.replace("\r", "").split("\\n\\s*\\n")) {
            String p = para.trim();
            if (p.isEmpty()) continue;
            if (p.length() <= CHUNK_SIZE) {
                units.add(p);
            } else {
                units.addAll(Arrays.asList(p.split("(?<=[.!?])\\s+")));
            }
        }
        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        for (String unit : units) {
            if (current.length() + unit.length() > CHUNK_SIZE && current.length() > 0) {
                result.add(current.toString().trim());
                current.setLength(0);
            }
            current.append(unit).append("\n\n");
        }
        if (current.length() > 0) result.add(current.toString().trim());
        return result;
    }

    private void addChunk(String source, String text) {
        List<String> tokens = tokenize(text);
        Map<String, Integer> tf = new HashMap<>();
        for (String t : tokens) tf.merge(t, 1, Integer::sum);
        tf.keySet().forEach(t -> docFreq.merge(t, 1, Integer::sum));
        chunks.add(new Chunk(source, text, tf, Math.max(tokens.size(), 1)));
    }

    public List<Hit> search(String query, int topK) {
        List<String> queryTokens = tokenize(query);
        int n = chunks.size();
        List<Hit> hits = new ArrayList<>();
        for (Chunk c : chunks) {
            double score = 0;
            for (String t : queryTokens) {
                int tf = c.tf().getOrDefault(t, 0);
                if (tf == 0) continue;
                double idf = Math.log(1.0 + (double) n / docFreq.getOrDefault(t, 1));
                score += tf * idf;
            }
            if (score > 0) hits.add(new Hit(c.source(), c.text(), score / Math.sqrt(c.length())));
        }
        hits.sort(Comparator.comparingDouble(Hit::score).reversed());
        return hits.subList(0, Math.min(topK, hits.size()));
    }

    private List<String> tokenize(String text) {
        return Arrays.stream(text.toLowerCase().split("[^a-z0-9]+"))
                .filter(w -> w.length() > 2 && !STOPWORDS.contains(w))
                .toList();
    }
}
