package ru.vogulev.tg_miniapp_demo.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.vogulev.tg_miniapp_demo.dto.telegram.TelegramWebhookUpdate;
import ru.vogulev.tg_miniapp_demo.entity.Donation;
import ru.vogulev.tg_miniapp_demo.repository.DonationRepository;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class TelegramPaymentService {

    private final DonationRepository donationRepository;

    /**
     * Валидирует pre-checkout query
     */
    public boolean validatePreCheckout(TelegramWebhookUpdate.PreCheckoutQuery preCheckout) {
        try {
            // Проверяем валюту
            if (!"XTR".equals(preCheckout.getCurrency())) {
                log.warn("Invalid currency: {}", preCheckout.getCurrency());
                return false;
            }

            // Проверяем, что сумма больше нуля
            if (preCheckout.getTotalAmount() <= 0) {
                log.warn("Invalid amount: {}", preCheckout.getTotalAmount());
                return false;
            }

            // Извлекаем ID доната из payload
            Long donationId = extractDonationIdFromPayload(preCheckout.getInvoicePayload());
            if (donationId == null) {
                log.warn("Could not extract donation ID from payload: {}", preCheckout.getInvoicePayload());
                return false;
            }

            // Проверяем, что донат существует и имеет статус PENDING
            Optional<Donation> donationOpt = donationRepository.findById(donationId);
            if (donationOpt.isEmpty()) {
                log.warn("Donation not found: {}", donationId);
                return false;
            }

            Donation donation = donationOpt.get();
            if (donation.getStatus() != Donation.DonationStatus.PENDING) {
                log.warn("Donation {} is not in PENDING status: {}", donationId, donation.getStatus());
                return false;
            }

            // Проверяем, что сумма соответствует
            if (!donation.getAmount().equals(Long.valueOf(preCheckout.getTotalAmount()))) {
                log.warn("Amount mismatch. Expected: {}, got: {}", donation.getAmount(), preCheckout.getTotalAmount());
                return false;
            }

            // Проверяем пользователя
            if (!donation.getTelegramUserId().equals(preCheckout.getFrom().getId())) {
                log.warn("User ID mismatch. Expected: {}, got: {}", 
                    donation.getTelegramUserId(), preCheckout.getFrom().getId());
                return false;
            }

            log.info("Pre-checkout validation passed for donation: {}", donationId);
            return true;
        } catch (Exception e) {
            log.error("Error validating pre-checkout", e);
            return false;
        }
    }

    /**
     * Извлекает ID доната из payload
     */
    public Long extractDonationIdFromPayload(String payload) {
        try {
            if (payload != null && payload.startsWith("donation_")) {
                String idStr = payload.substring("donation_".length());
                return Long.parseLong(idStr);
            }
        } catch (NumberFormatException e) {
            log.error("Invalid donation ID in payload: {}", payload, e);
        }
        return null;
    }

    /**
     * Создает payload для invoice
     */
    public String createDonationPayload(Long donationId) {
        return "donation_" + donationId;
    }
}