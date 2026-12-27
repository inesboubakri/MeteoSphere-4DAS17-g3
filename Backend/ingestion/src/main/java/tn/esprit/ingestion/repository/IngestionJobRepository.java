package tn.esprit.ingestion.repository;
import tn.esprit.ingestion.domain.IngestionJob;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;
public interface IngestionJobRepository extends MongoRepository<IngestionJob,String> {
    List<IngestionJob> findByIdProviderOrderByDateDebutDesc(String idProvider);
    Optional<IngestionJob> findTopByIdProviderOrderByDateDebutDesc(String idProvider);
}