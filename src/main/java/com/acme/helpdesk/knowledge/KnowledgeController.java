package com.acme.helpdesk.knowledge;

import java.util.List;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;

/** ADMIN only (enforced in SecurityConfig). */
@RestController
@RequestMapping("/api/kb")
public class KnowledgeController {

    public record KbArticle(@NotBlank String title, @NotBlank String content, String category) {
    }

    public record KbHit(String title, String category, String snippet) {
    }

    private final KnowledgeIngestionService ingestion;
    private final VectorStore vectorStore;

    public KnowledgeController(KnowledgeIngestionService ingestion, VectorStore vectorStore) {
        this.ingestion = ingestion;
        this.vectorStore = vectorStore;
    }

    @PostMapping
    public Map<String, Integer> add(@Valid @RequestBody KbArticle a) {
        String category = (a.category() == null || a.category().isBlank()) ? "GENERAL" : a.category().toUpperCase();
        return Map.of("chunks", ingestion.ingest(a.title(), a.content(), category));
    }

    /** Handy for tuning retrieval quality: shows exactly what the RAG step would find. */
    @GetMapping("/search")
    public List<KbHit> search(@RequestParam String q, @RequestParam(defaultValue = "4") int topK) {
        List<Document> hits = vectorStore.similaritySearch(
                SearchRequest.builder().query(q).topK(Math.min(topK, 10)).build());
        return hits.stream()
                .map(d -> new KbHit(
                        String.valueOf(d.getMetadata().get("title")),
                        String.valueOf(d.getMetadata().get("category")),
                        abbreviate(d.getText(), 200)))
                .toList();
    }

    private static String abbreviate(String s, int max) {
        if (s == null) {
            return "";
        }
        return s.length() <= max ? s : s.substring(0, max) + "...";
    }
}
