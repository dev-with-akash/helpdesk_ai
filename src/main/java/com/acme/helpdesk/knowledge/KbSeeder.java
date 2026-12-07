package com.acme.helpdesk.knowledge;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.stereotype.Component;

/**
 * Loads src/main/resources/kb-seed/*.md into the vector store on first start.
 * Skipped if the vector collection already has data. Disable with helpdesk.kb.seed-on-startup=false.
 * Never blocks startup: if Ollama is not ready it logs a warning and carries on.
 */
@Component
@ConditionalOnProperty(name = "helpdesk.kb.seed-on-startup", havingValue = "true")
public class KbSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(KbSeeder.class);

    private final KnowledgeIngestionService ingestion;
    private final MongoTemplate mongo;
    private final String collection;

    public KbSeeder(KnowledgeIngestionService ingestion, MongoTemplate mongo,
                    @Value("${spring.ai.vectorstore.mongodb.collection-name:vector_store}") String collection) {
        this.ingestion = ingestion;
        this.mongo = mongo;
        this.collection = collection;
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            if (mongo.collectionExists(collection) && mongo.getCollection(collection).countDocuments() > 0) {
                log.info("KB already seeded ({} has data) - skipping", collection);
                return;
            }
            Resource[] files = new PathMatchingResourcePatternResolver().getResources("classpath:kb-seed/*.md");
            int chunks = 0;
            for (Resource file : files) {
                String text = new String(file.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
                String filename = file.getFilename() == null ? "article.md" : file.getFilename();
                String base = filename.replaceFirst("\\.md$", "");
                String category = base.contains("-")
                        ? base.substring(0, base.indexOf('-')).toUpperCase(Locale.ROOT)
                        : "GENERAL";
                chunks += ingestion.ingest(titleOf(text, base), text, category);
            }
            log.info("KB seeded: {} articles, {} chunks", files.length, chunks);
        } catch (IOException | RuntimeException e) {
            log.warn("KB seeding skipped ({}). Is Ollama running with the embedding model pulled? "
                    + "You can seed later via POST /api/kb.", e.getMessage());
        }
    }

    private static String titleOf(String markdown, String fallback) {
        for (String line : markdown.split("\\R")) {
            if (line.startsWith("# ")) {
                return line.substring(2).trim();
            }
        }
        return fallback;
    }
}
