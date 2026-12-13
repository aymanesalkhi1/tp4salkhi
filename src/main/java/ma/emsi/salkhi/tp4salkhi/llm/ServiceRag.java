package ma.emsi.salkhi.tp4salkhi.llm;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.parser.apache.tika.ApacheTikaDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.google.genai.GoogleGenAiChatModel;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.router.LanguageModelQueryRouter;
import dev.langchain4j.rag.query.router.QueryRouter;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

import java.io.InputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Indexe les deux PDF une seule fois pour toute l'application.
 * Reformule la question, puis choisit le cours qui correspond.
 */
@ApplicationScoped
public class ServiceRag {

    private ChatModel model;
    private RetrievalAugmentor augmentor;

    @PostConstruct
    void initialiser() {
        String cle = System.getenv("GEMINI_KEY");
        this.model = GoogleGenAiChatModel.builder()
                .apiKey(cle)
                .modelName("gemini-3.5-flash-lite")
                .temperature(0.3)
                .logRequests(true)
                .logResponses(true)
                .build();

        EmbeddingModel embeddingModel = new AllMiniLmL6V2EmbeddingModel();
        Map<ContentRetriever, String> descriptions = new HashMap<>();
        descriptions.put(
                creerRetriever("rag.pdf", embeddingModel),
                "Cours sur le fine-tuning des modèles de langage et le RAG");
        descriptions.put(
                creerRetriever("jsf.pdf", embeddingModel),
                "Cours sur JSF, Jakarta Faces : pages, backing beans, cycle de vie et navigation");

        QueryRouter queryRouter = new LanguageModelQueryRouter(model, descriptions);
        this.augmentor = DefaultRetrievalAugmentor.builder()
                .queryTransformer(new CompressingQueryTransformer(model))
                .queryRouter(queryRouter)
                .build();
    }

    public ChatModel getModel() {
        return model;
    }

    public RetrievalAugmentor getAugmentor() {
        return augmentor;
    }

    private static ContentRetriever creerRetriever(String ressource, EmbeddingModel embeddingModel) {
        DocumentParser parser = new ApacheTikaDocumentParser();
        try (InputStream flux = ServiceRag.class.getClassLoader().getResourceAsStream(ressource)) {
            if (flux == null) {
                throw new IllegalStateException("Document introuvable dans les ressources : " + ressource);
            }
            Document document = parser.parse(flux);
            DocumentSplitter splitter = DocumentSplitters.recursive(300, 30);
            List<TextSegment> segments = splitter.split(document);

            Response<List<Embedding>> reponse = embeddingModel.embedAll(segments);
            EmbeddingStore<TextSegment> embeddingStore = new InMemoryEmbeddingStore<>();
            embeddingStore.addAll(reponse.content(), segments);

            return EmbeddingStoreContentRetriever.builder()
                    .embeddingStore(embeddingStore)
                    .embeddingModel(embeddingModel)
                    .maxResults(4)
                    .minScore(0.3)
                    .build();
        } catch (Exception e) {
            throw new IllegalStateException("Indexation impossible pour " + ressource, e);
        }
    }
}