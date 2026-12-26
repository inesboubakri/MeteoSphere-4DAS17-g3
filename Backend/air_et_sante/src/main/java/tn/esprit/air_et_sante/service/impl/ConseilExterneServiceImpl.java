package tn.esprit.air_et_sante.service.impl;

import feign.FeignException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import tn.esprit.air_et_sante.config.UtilisateurCourant;
import tn.esprit.air_et_sante.domain.ConseilExterne;
import tn.esprit.air_et_sante.domain.enums.ProfilSante;
import tn.esprit.air_et_sante.domain.enums.SituationSante;
import tn.esprit.air_et_sante.domain.enums.StatutConseil;
import tn.esprit.air_et_sante.exception.ResourceNotFoundException;
import tn.esprit.air_et_sante.feignClient.CdcClient;
import tn.esprit.air_et_sante.feignClient.MyHealthfinderClient;
import tn.esprit.air_et_sante.feignClient.TraductionClient;
import tn.esprit.air_et_sante.repository.IConseilExterneRepository;
import tn.esprit.air_et_sante.repository.ISensitivityCacheRepository;
import tn.esprit.air_et_sante.service.IConseilExterneService;
import tn.esprit.air_et_sante.web.dto.CdcResponse;
import tn.esprit.air_et_sante.web.dto.ConseilExterneDTO;
import tn.esprit.air_et_sante.web.dto.MyHealthfinderResponse;
import tn.esprit.air_et_sante.web.dto.TraductionResponse;
import tn.esprit.air_et_sante.web.mapper.ConseilExterneMapper;

// Pas de transaction sur la classe : l'import attend trois API externes
@Service
@RequiredArgsConstructor
@Slf4j
public class ConseilExterneServiceImpl implements IConseilExterneService {

    private static final String CDC = "CDC";
    private static final String MYHEALTHFINDER = "MyHealthfinder";
    private static final int CONSEILS_PAR_FICHE = 6;
    private static final int LONGUEUR_MIN = 25;
    private static final int LONGUEUR_MAX = 230;

    /** Fiche à lire pour un profil ou une situation. */
    private record Fiche(ProfilSante profil, SituationSante situation, String source, String id) {
    }

    private record Page(String html, String url) {
    }

    private static final List<Fiche> FICHES = List.of(
            new Fiche(ProfilSante.ASTHMATIQUE, null, CDC, "242394"),             // Controlling Asthma
            new Fiche(ProfilSante.ENFANT, null, CDC, "125866"),                  // Asthma and Secondhand Smoke
            new Fiche(ProfilSante.SPORTIF, null, MYHEALTHFINDER, "30547"),       // Get Active
            new Fiche(ProfilSante.PERSONNE_AGEE, null, MYHEALTHFINDER, "30616"), // Stay Active as You Get Older
            new Fiche(null, SituationSante.FEMME_ENCEINTE, MYHEALTHFINDER, "30617"), // Stay Active During Pregnancy
            new Fiche(null, SituationSante.MALADIE_CARDIAQUE, MYHEALTHFINDER, "25"), // Keep Your Heart Healthy
            new Fiche(null, SituationSante.TRAVAIL_DEHORS, MYHEALTHFINDER, "30532")); // Prevent Skin Cancer

    // Un conseil commence par un verbe à l'impératif ; le reste de la page explique la maladie
    private static final Pattern IMPERATIF = Pattern.compile(
            "^(Avoid|Try|Talk|Check|Get|Make|Choose|Use|Limit|Ask|Keep|Stay|Wear|Do not|Don['’]t|Always|Never|Be|Eat|Drink|Take|Quit"
                    + "|Follow|Wash|Vacuum|Manage|Watch|Protect|Reduce|Encourage|Go|Plan|Know|Pay|Set|Walk|Clean|Remove|Start|Aim|Run)\\b.*[.!]$");
    // Phrases qui n'ont de sens que sur le site d'origine
    private static final Pattern HORS_SUJET = Pattern.compile(
            "\\b(this|these|here|tool|video|website|online|insurance|facts|1-800|accessed|updated)\\b", Pattern.CASE_INSENSITIVE);
    // À prendre d'abord : ce qui parle de l'air
    private static final Pattern AIR = Pattern.compile(
            "\\b(air|smok\\w*|outside|outdoors?|breath\\w*|triggers?|humidity|mold|sun|shade)\\b", Pattern.CASE_INSENSITIVE);

    private final IConseilExterneRepository conseilRepository;
    private final ISensitivityCacheRepository sensitivityCacheRepository;
    private final ConseilExterneMapper conseilMapper;
    private final UtilisateurCourant utilisateurCourant;
    private final CdcClient cdcClient;
    private final MyHealthfinderClient myHealthfinderClient;
    private final TraductionClient traductionClient;

    // ===================== Import =====================

    @Override
    public int importer() {
        int total = 0;
        int pannes = 0;
        for (Fiche fiche : FICHES) {
            try {
                total += importer(fiche);
            } catch (RuntimeException e) { // API en panne ou page dont la forme a changé : on passe à la suivante
                pannes++;
                log.warn("[CONSEILS] {} {} : {}", fiche.source(), fiche.id(), e.getMessage());
            }
        }
        if (pannes == FICHES.size()) {
            throw new IllegalStateException("Aucune API de conseils ne répond");
        }
        return total;
    }

    private int importer(Fiche fiche) {
        Page page = lire(fiche);
        int total = 0;
        for (String phrase : extraireConseils(page.html())) {
            if (conseilRepository.existsByProfilAndSituationAndTexteOriginal(fiche.profil(), fiche.situation(), phrase)) {
                continue;
            }
            Optional<String> traduction = traduire(phrase);
            if (traduction.isPresent()) {
                conseilRepository.save(new ConseilExterne(null, fiche.profil(), fiche.situation(), phrase, traduction.get(),
                        fiche.source(), page.url(), StatutConseil.A_VERIFIER, LocalDateTime.now(ZoneId.systemDefault())));
                total++;
            }
        }
        return total;
    }

    private Page lire(Fiche fiche) {
        if (CDC.equals(fiche.source())) {
            CdcResponse.Fiche reponse = cdcClient.lireFiche(fiche.id()).results();
            return new Page(reponse.content(), reponse.sourceUrl());
        }
        MyHealthfinderResponse.Fiche reponse = myHealthfinderClient.lireFiche(fiche.id()).result().resources().fiches().get(0);
        return new Page(reponse.sections().liste().stream().map(MyHealthfinderResponse.Section::contenu)
                .collect(Collectors.joining("\n")), reponse.url());
    }

    /** Garde les phrases courtes qui donnent un conseil, celles sur l'air en premier. */
    static List<String> extraireConseils(String html) {
        String texte = html == null ? "" : html.replaceAll("\\s+", " ")
                .replaceAll("</?(p|li|ul|ol|br|div|h\\d|td|tr)\\b[^>]*>", "\n").replaceAll("<[^>]+>", "");
        return Arrays.stream(HtmlUtils.htmlUnescape(texte).split("\n|(?<=[.!?])\\s+(?=[A-Z])"))
                .map(String::trim)
                .filter(p -> p.length() >= LONGUEUR_MIN && p.length() <= LONGUEUR_MAX)
                .filter(p -> IMPERATIF.matcher(p).matches() && !HORS_SUJET.matcher(p).find())
                .distinct()
                .sorted(Comparator.comparing(p -> !AIR.matcher(p).find()))
                .limit(CONSEILS_PAR_FICHE)
                .toList();
    }

    /** Vide si la traduction ne répond pas ou si la limite du jour est atteinte : la phrase sera reprise au prochain import. */
    private Optional<String> traduire(String phrase) {
        try {
            TraductionResponse reponse = traductionClient.traduire(phrase);
            if (!"200".equals(reponse.responseStatus()) || Boolean.TRUE.equals(reponse.quotaFinished())) {
                log.warn("[CONSEILS] Traduction refusee : statut {}", reponse.responseStatus());
                return Optional.empty();
            }
            return Optional.ofNullable(reponse.responseData().translatedText()).map(HtmlUtils::htmlUnescape)
                    .map(String::trim).filter(t -> t.length() >= 10 && t.length() <= 400);
        } catch (FeignException e) {
            log.warn("[CONSEILS] Traduction impossible : {}", e.getMessage());
            return Optional.empty();
        }
    }

    // ===================== Administration =====================

    @Override
    public List<ConseilExterneDTO> findAll() {
        return conseilRepository.findAllByOrderByIdConseil().stream().map(conseilMapper::toDto).toList();
    }

    @Override
    public ConseilExterneDTO findById(Long id) {
        return conseilMapper.toDto(getConseil(id));
    }

    @Override
    public ConseilExterneDTO update(Long id, ConseilExterneDTO dto) {
        ConseilExterne conseil = getConseil(id);
        conseil.setTexte(dto.getTexte().trim());
        conseil.setStatut(dto.getStatut());
        return conseilMapper.toDto(conseilRepository.save(conseil));
    }

    @Override
    public void masquer(Long id) {
        ConseilExterne conseil = getConseil(id);
        conseil.setStatut(StatutConseil.MASQUE);
        conseilRepository.save(conseil);
    }

    private ConseilExterne getConseil(Long id) {
        return conseilRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("ConseilExterne", id));
    }

    // ===================== Utilisateur =====================

    @Override
    public List<ConseilExterneDTO> pourMoi() {
        return utilisateurCourant.id().flatMap(sensitivityCacheRepository::findByUserId)
                .map(p -> conseilRepository.pourPersonne(p.getProfil(), new ArrayList<>(p.getSituations()), StatutConseil.MASQUE))
                .orElse(List.of()).stream().map(conseilMapper::toDto).toList();
    }
}
