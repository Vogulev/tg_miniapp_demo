package ru.vogulev.tg_miniapp_demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vogulev.tg_miniapp_demo.entity.Donation;
import ru.vogulev.tg_miniapp_demo.repository.DonationRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class DonationService {

    private final DonationRepository donationRepository;

    public Donation createDonation(Long telegramUserId, String username, String firstName, 
                                 String lastName, Long amount, String currency, String message) {
        Donation donation = new Donation();
        donation.setTelegramUserId(telegramUserId);
        donation.setUsername(username);
        donation.setFirstName(firstName);
        donation.setLastName(lastName);
        donation.setAmount(amount);
        donation.setCurrency(currency);
        donation.setMessage(message);
        donation.setStatus(Donation.DonationStatus.PENDING);

        Donation saved = donationRepository.save(donation);
        log.info("Created donation with ID: {} for user: {} amount: {} {}", 
                saved.getId(), telegramUserId, amount, currency);
        
        return saved;
    }

    public Optional<Donation> completeDonation(Long donationId, String telegramPaymentChargeId, 
                                              String providerPaymentChargeId) {
        Optional<Donation> donationOpt = donationRepository.findById(donationId);
        
        if (donationOpt.isPresent()) {
            Donation donation = donationOpt.get();
            donation.setStatus(Donation.DonationStatus.COMPLETED);
            donation.setTelegramPaymentChargeId(telegramPaymentChargeId);
            donation.setProviderPaymentChargeId(providerPaymentChargeId);
            donation.setCompletedAt(LocalDateTime.now());
            
            Donation saved = donationRepository.save(donation);
            log.info("Completed donation with ID: {} for user: {}", 
                    saved.getId(), saved.getTelegramUserId());
            
            return Optional.of(saved);
        }
        
        return Optional.empty();
    }

    public Optional<Donation> failDonation(Long donationId, String reason) {
        Optional<Donation> donationOpt = donationRepository.findById(donationId);
        
        if (donationOpt.isPresent()) {
            Donation donation = donationOpt.get();
            donation.setStatus(Donation.DonationStatus.FAILED);
            
            Donation saved = donationRepository.save(donation);
            log.warn("Failed donation with ID: {} for user: {}, reason: {}", 
                    saved.getId(), saved.getTelegramUserId(), reason);
            
            return Optional.of(saved);
        }
        
        return Optional.empty();
    }

    public List<Donation> getUserDonations(Long telegramUserId) {
        return donationRepository.findByTelegramUserIdOrderByCreatedAtDesc(telegramUserId);
    }

    public List<Donation> getAllDonations() {
        return donationRepository.findAll();
    }

    public DonationStats getDonationStats() {
        Long totalRub = donationRepository.getTotalAmountByStatusAndCurrency(
                Donation.DonationStatus.COMPLETED, "RUB");
        Long totalUsd = donationRepository.getTotalAmountByStatusAndCurrency(
                Donation.DonationStatus.COMPLETED, "USD");
        
        Long completedCount = donationRepository.countByStatus(Donation.DonationStatus.COMPLETED);
        Long pendingCount = donationRepository.countByStatus(Donation.DonationStatus.PENDING);
        Long failedCount = donationRepository.countByStatus(Donation.DonationStatus.FAILED);
        
        return new DonationStats(
                totalRub != null ? totalRub : 0L,
                totalUsd != null ? totalUsd : 0L,
                completedCount != null ? completedCount : 0L,
                pendingCount != null ? pendingCount : 0L,
                failedCount != null ? failedCount : 0L
        );
    }

    public record DonationStats(
            Long totalRub,
            Long totalUsd,
            Long completedCount,
            Long pendingCount,
            Long failedCount
    ) {}
}