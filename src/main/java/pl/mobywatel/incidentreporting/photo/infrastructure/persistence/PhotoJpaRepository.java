package pl.mobywatel.incidentreporting.photo.infrastructure.persistence;

import pl.mobywatel.incidentreporting.shared.domain.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

interface PhotoJpaRepository extends JpaRepository<PhotoEntity, String> {

    String UPDATE_SUGGESTION = """
            update PhotoEntity p
               set p.suggestedCategory = :category,
                   p.suggestionConfidence = :confidence,
                   p.suggestionSummary = :summary
             where p.id = :id
            """;

    @Modifying
    @Query(UPDATE_SUGGESTION)
    void updateSuggestion(String id, Category category, double confidence, String summary);
}