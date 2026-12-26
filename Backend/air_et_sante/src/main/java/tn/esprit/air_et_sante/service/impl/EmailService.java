package tn.esprit.air_et_sante.service.impl;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import java.time.format.DateTimeFormatter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;
import tn.esprit.air_et_sante.domain.Alerte;
import tn.esprit.air_et_sante.domain.enums.TypeAlerte;

/** Écrit et envoie les emails d'alerte. */
@Service
@RequiredArgsConstructor
public class EmailService {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy 'à' HH:mm");

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username:}")
    private String expediteur;

    @Value("${air.frontend.url}")
    private String site;

    public void envoyer(Alerte alerte, String jeton) {
        if (expediteur.isBlank()) {
            throw new IllegalStateException("Envoi d'emails non configuré (secrets.properties)");
        }
        boolean debut = alerte.getType() == TypeAlerte.DEBUT;
        String niveau = alerte.getNiveau().libelle();
        String titre = debut ? "Air " + niveau + " à " + alerte.getNomZone()
                : "Retour à la normale à " + alerte.getNomZone();
        String detail = "%s : %s %s, mesuré le %s".formatted(alerte.getPolluant(), alerte.getConcentration(),
                alerte.getUnite(), alerte.getDateMesure().format(DATE));
        String conseil = alerte.getConseil() == null ? "" : alerte.getConseil();
        String lienZone = site + "/app/air/" + alerte.getZoneId();
        String lienArret = site + "/desabonnement?jeton=" + jeton;

        String texte = "%s%n%n%s%n%n%s%n%nVoir la zone : %s%nNe plus m'alerter : %s%n"
                .formatted(titre, detail, conseil, lienZone, lienArret);
        String html = """
                <div style="font-family:sans-serif;color:#1b2640;max-width:520px">
                <h2 style="border-left:6px solid %s;padding-left:12px">%s</h2>
                <p>%s</p><p>%s</p>
                <p><a href="%s">Voir la zone</a></p>
                <p style="font-size:12px;color:#6d7488">Vous recevez ce message car vous avez choisi « M'alerter »
                pour cette zone. <a href="%s">Ne plus m'alerter</a></p></div>
                """.formatted(debut ? "#c8372d" : "#2f8f5b", echapper(titre), echapper(detail), echapper(conseil),
                lienZone, lienArret);
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper aide = new MimeMessageHelper(message, true, "UTF-8");
            aide.setFrom(expediteur, "MeteoSphere");
            aide.setTo(alerte.getEmail());
            aide.setSubject(titre);
            aide.setText(texte, html);
            message.setHeader("List-Unsubscribe", "<" + lienArret + ">");
            mailSender.send(message);
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            throw new IllegalStateException("Email impossible à écrire : " + e.getMessage(), e);
        }
    }

    private static String echapper(String texte) {
        return HtmlUtils.htmlEscape(texte, "UTF-8");
    }
}
