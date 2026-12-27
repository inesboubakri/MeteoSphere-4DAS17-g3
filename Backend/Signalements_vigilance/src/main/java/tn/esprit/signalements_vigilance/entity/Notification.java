package tn.esprit.signalements_vigilance.entity;

import jakarta.persistence.*;
import tn.esprit.signalements_vigilance.enums.NotificationChannel;
import tn.esprit.signalements_vigilance.enums.RiskType;

import java.time.LocalDateTime;

/** Notification affichee dans la cloche du site. */
@Entity
@Table(name = "notifications", indexes = @Index(name = "idx_notifications_user", columnList = "user_id"))
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "envoye_le", nullable = false)
    private LocalDateTime envoyeLe;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private NotificationChannel canal;

    @Column(nullable = false, length = 50)
    private String zone;

    /** null : l'evenement ne concerne pas un risque precis (demande d'aide) */
    @Enumerated(EnumType.STRING)
    @Column(name = "type_risque", length = 30)
    private RiskType typeRisque;

    @Column(nullable = false)
    private String titre;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(nullable = false)
    private boolean lue;

    protected Notification() {}

    public Notification(Long userId, NotificationChannel canal, String zone, RiskType typeRisque, String titre, String message) {
        this.envoyeLe = LocalDateTime.now();
        this.userId = userId;
        this.canal = canal;
        this.zone = zone;
        this.typeRisque = typeRisque;
        this.titre = titre;
        this.message = message;
    }

    public Long getId() { return id; }
    public LocalDateTime getEnvoyeLe() { return envoyeLe; }
    public Long getUserId() { return userId; }
    public NotificationChannel getCanal() { return canal; }
    public String getZone() { return zone; }
    public RiskType getTypeRisque() { return typeRisque; }
    public String getTitre() { return titre; }
    public String getMessage() { return message; }
    public boolean isLue() { return lue; }
}
