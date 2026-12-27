package tn.esprit.ingestion.repository;
import tn.esprit.ingestion.domain.MonitoredZone;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
public interface MonitoredZoneRepository extends MongoRepository<MonitoredZone,String> {
    List<MonitoredZone> findByActifTrue();
}