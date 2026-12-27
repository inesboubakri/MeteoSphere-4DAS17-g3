package tn.esprit.signalements_vigilance.repository;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.esprit.signalements_vigilance.entity.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    @Query("select n from Notification n where (:userId is null or n.userId = :userId) order by n.id desc")
    List<Notification> recentes(@Param("userId") Long userId, Pageable pageable);

    @Modifying
    @Query("update Notification n set n.lue = true where n.userId = :userId and n.lue = false")
    void marquerLues(@Param("userId") Long userId);
}
