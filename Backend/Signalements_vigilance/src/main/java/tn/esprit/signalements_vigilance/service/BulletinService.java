package tn.esprit.signalements_vigilance.service;

import java.time.temporal.ChronoUnit;
import java.util.Optional;
import tn.esprit.signalements_vigilance.enums.VigilanceLevel;
import tn.esprit.signalements_vigilance.dto.BulletinDto;
import tn.esprit.signalements_vigilance.dto.PageResponse;
import tn.esprit.signalements_vigilance.entity.OfficialBulletin;
import tn.esprit.signalements_vigilance.enums.RiskType;
import tn.esprit.signalements_vigilance.exception.BadRequestException;
import tn.esprit.signalements_vigilance.exception.NotFoundException;
import tn.esprit.signalements_vigilance.repository.OfficialBulletinRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@Transactional
public class BulletinService {

    /** meteorologueId d'un bulletin ecrit par le systeme. */
    static final long AUTOMATIQUE = 0;

    private final OfficialBulletinRepository bulletins;
    private final VigilanceService vigilance;

    public BulletinService(OfficialBulletinRepository bulletins, VigilanceService vigilance) {
        this.bulletins = bulletins;
        this.vigilance = vigilance;
    }

    public BulletinDto.Response create(BulletinDto.Request req) {
        OfficialBulletin b = new OfficialBulletin();
        apply(b, req);
        OfficialBulletin saved = bulletins.saveAndFlush(b);
        vigilance.recompute(saved.getZone(), saved.getTypeRisque());
        return BulletinDto.Response.from(saved);
    }

    @Transactional(readOnly = true)
    public PageResponse<BulletinDto.Response> list(String zone, RiskType type, boolean activeOnly, int page, int size) {
        LocalDateTime at = activeOnly ? LocalDateTime.now() : null;
        var result = bulletins.search(Zones.code(zone), type, at, Pages.of(page, size, Sort.by(Sort.Direction.DESC, "valideDe")));
        return PageResponse.of(result, BulletinDto.Response::from);
    }

    @Transactional(readOnly = true)
    public BulletinDto.Response get(Long id) {
        return BulletinDto.Response.from(find(id));
    }

    public BulletinDto.Response update(Long id, BulletinDto.Request req) {
        OfficialBulletin b = find(id);
        String oldZone = b.getZone();
        RiskType oldType = b.getTypeRisque();
        apply(b, req);
        OfficialBulletin saved = bulletins.saveAndFlush(b);
        vigilance.recompute(saved.getZone(), saved.getTypeRisque());
        if (!oldZone.equals(saved.getZone()) || oldType != saved.getTypeRisque()) {
            vigilance.recompute(oldZone, oldType);
        }
        return BulletinDto.Response.from(saved);
    }

    public void delete(Long id) {
        OfficialBulletin b = find(id);
        String zone = b.getZone();
        RiskType type = b.getTypeRisque();
        bulletins.delete(b);
        bulletins.flush();
        vigilance.recompute(zone, type);
    }

    // ---------- Bulletins automatiques, ecrits a la reception d'un message RabbitMQ ----------

    /** Danger annonce par un autre microservice. Un bulletin automatique deja actif est prolonge, pas repete. */
    public void annoncer(String zone, RiskType type, VigilanceLevel niveau, LocalDateTime fin, String texte) {
        OfficialBulletin b = automatique(zone, type).orElseGet(OfficialBulletin::new);
        if (b.getId() != null && b.getNiveau().compareTo(niveau) > 0) {
            return; // un danger plus grave est deja annonce : il reste jusqu'a sa fin
        }
        if (b.getId() == null) {
            b.setMeteorologueId(AUTOMATIQUE);
            b.setZone(zone);
            b.setTypeRisque(type);
            b.setValideDe(maintenant());
        }
        b.setNiveau(niveau);
        b.setTexte(texte);
        b.setValideJusqua(b.getValideJusqua() != null && b.getValideJusqua().isAfter(fin) ? b.getValideJusqua() : fin);
        bulletins.saveAndFlush(b);
        vigilance.recompute(zone, type);
    }

    /** Le danger est termine. debutTexte evite de terminer l'alerte d'un autre polluant. */
    public void terminer(String zone, RiskType type, String debutTexte) {
        automatique(zone, type).filter(b -> b.getTexte().startsWith(debutTexte)).ifPresent(b -> {
            b.setValideJusqua(maintenant().minusSeconds(1));
            bulletins.saveAndFlush(b);
            vigilance.recompute(zone, type);
        });
    }

    private Optional<OfficialBulletin> automatique(String zone, RiskType type) {
        return bulletins.findActive(zone, type, LocalDateTime.now()).stream()
                .filter(b -> b.getMeteorologueId() == AUTOMATIQUE).findFirst();
    }

    private static LocalDateTime maintenant() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }

    private void apply(OfficialBulletin b, BulletinDto.Request req) {
        if (!req.valideJusqua().isAfter(req.valideDe())) {
            throw new BadRequestException("valideJusqua doit etre posterieure a valideDe");
        }
        b.setMeteorologueId(req.meteorologueId());
        b.setZone(Zones.code(req.zone()));
        b.setTypeRisque(req.typeRisque());
        b.setNiveau(req.niveau());
        b.setTexte(req.texte());
        b.setValideDe(req.valideDe());
        b.setValideJusqua(req.valideJusqua());
    }

    private OfficialBulletin find(Long id) {
        return bulletins.findById(id).orElseThrow(() -> NotFoundException.of("Bulletin", id));
    }
}
