package tn.esprit.ingestion.repository;
import tn.esprit.ingestion.domain.RawObservation;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
public interface RawObservationRepository extends MongoRepository<RawObservation,String> {
    List<RawObservation> findByIdJobOrderByDateReceptionDesc(String idJob);
    List<RawObservation> findByZoneIdOrderByDateReceptionDesc(String zoneId);
    List<RawObservation> findTop100ByOrderByDateReceptionDesc();
    List<RawObservation> findTop500ByOrderByDateReceptionDesc();
    long deleteByIdJob(String idJob);
    long deleteByZoneId(String zoneId);
}