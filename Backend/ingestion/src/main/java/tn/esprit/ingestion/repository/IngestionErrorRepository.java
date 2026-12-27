package tn.esprit.ingestion.repository;
import tn.esprit.ingestion.domain.IngestionError;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
public interface IngestionErrorRepository extends MongoRepository<IngestionError,String> {
    List<IngestionError> findByIdJobOrderByDateErreurDesc(String idJob);
    List<IngestionError> findByTraiteFalseOrderByDateErreurDesc();
    long deleteByIdJob(String idJob);
}