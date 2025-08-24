package ru.vogulev.tg_miniapp_demo.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import ru.vogulev.tg_miniapp_demo.entity.Donation;

import java.util.List;

@Repository
public interface DonationRepository extends JpaRepository<Donation, Long> {
    
    List<Donation> findByTelegramUserIdOrderByCreatedAtDesc(Long telegramUserId);
    
    List<Donation> findByStatusOrderByCreatedAtDesc(Donation.DonationStatus status);
    
    @Query("SELECT SUM(d.amount) FROM Donation d WHERE d.status = :status AND d.currency = :currency")
    Long getTotalAmountByStatusAndCurrency(@Param("status") Donation.DonationStatus status, 
                                                 @Param("currency") String currency);
    
    @Query("SELECT COUNT(d) FROM Donation d WHERE d.status = :status")
    Long countByStatus(@Param("status") Donation.DonationStatus status);
}