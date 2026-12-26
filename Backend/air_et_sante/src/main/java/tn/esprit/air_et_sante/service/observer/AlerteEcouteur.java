package tn.esprit.air_et_sante.service.observer;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;
import tn.esprit.air_et_sante.producer.AlerteProducer;
import tn.esprit.air_et_sante.service.IAlerteService;

/** Réagit après l'enregistrement en base : jamais d'email pour une mesure finalement annulée. */
@Component
@Slf4j
public class AlerteEcouteur {

    private final IAlerteService alerteService;
    private final AlerteProducer alerteProducer;
    private final TransactionTemplate nouvelleTransaction;

    public AlerteEcouteur(IAlerteService alerteService, AlerteProducer alerteProducer,
                          PlatformTransactionManager transactionManager) {
        this.alerteService = alerteService;
        this.alerteProducer = alerteProducer;
        this.nouvelleTransaction = new TransactionTemplate(transactionManager);
        // La transaction qui a enregistré les mesures est déjà terminée
        this.nouvelleTransaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    @TransactionalEventListener
    public void verifier(RelevesModifies evenement) {
        try {
            nouvelleTransaction.executeWithoutResult(statut -> alerteService.verifier());
        } catch (RuntimeException e) {
            // Les mesures sont déjà enregistrées : une erreur ici ne doit pas les faire passer pour perdues
            log.warn("Verification des alertes impossible : {}", e.getMessage());
        }
    }

    @TransactionalEventListener
    public void publier(AlerteCreee evenement) {
        alerteProducer.envoyer(evenement.alerteId());
    }
}
