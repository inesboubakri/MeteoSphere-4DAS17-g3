package tn.esprit.ingestion.repository;
import tn.esprit.ingestion.domain.Provider;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
public interface ProviderRepository extends MongoRepository<Provider,String> {
    List<Provider> findByActifTrue();
}