package ru.vogulev.tg_miniapp_demo.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.vogulev.tg_miniapp_demo.dto.telegram.TelegramWebhookUpdate;
import ru.vogulev.tg_miniapp_demo.service.DonationService;
import ru.vogulev.tg_miniapp_demo.service.TelegramBotService;
import ru.vogulev.tg_miniapp_demo.service.TelegramPaymentService;

@RestController
@RequestMapping("/webhook")
@RequiredArgsConstructor
@Slf4j
public class TelegramWebhookController {

    private final TelegramPaymentService telegramPaymentService;
    private final TelegramBotService telegramBotService;
    private final DonationService donationService;

    /**
     * Webhook для получения обновлений от Telegram
     */
    @PostMapping("/telegram")
    public ResponseEntity<String> handleTelegramWebhook(@RequestBody TelegramWebhookUpdate update) {
        log.info("Received Telegram webhook update: {}", update.getUpdateId());
        
        try {
            // Обработка pre-checkout query (проверка перед оплатой)
            if (update.getPreCheckoutQuery() != null) {
                handlePreCheckoutQuery(update.getPreCheckoutQuery());
            }
            
            // Обработка successful payment (успешная оплата)
            if (update.getMessage() != null && update.getMessage().getSuccessfulPayment() != null) {
                handleSuccessfulPayment(update.getMessage());
            }
            
            return ResponseEntity.ok("OK");
        } catch (Exception e) {
            log.error("Error processing webhook update: {}", update.getUpdateId(), e);
            return ResponseEntity.ok("ERROR"); // Возвращаем OK, чтобы Telegram не повторял запрос
        }
    }

    /**
     * Обрабатывает запрос предварительной проверки платежа
     */
    private void handlePreCheckoutQuery(TelegramWebhookUpdate.PreCheckoutQuery preCheckout) {
        log.info("Processing pre-checkout query: {} for user: {} amount: {} {}", 
                preCheckout.getId(), 
                preCheckout.getFrom().getId(),
                preCheckout.getTotalAmount(),
                preCheckout.getCurrency());

        try {
            // Валидируем платеж
            boolean isValid = telegramPaymentService.validatePreCheckout(preCheckout);
            
            if (isValid) {
                // Подтверждаем платеж
                telegramBotService.answerPreCheckoutQuery(preCheckout.getId(), true, null)
                    .subscribe(
                        success -> log.info("Pre-checkout query answered successfully: {}", success),
                        error -> log.error("Failed to answer pre-checkout query", error)
                    );
            } else {
                // Отклоняем платеж
                telegramBotService.answerPreCheckoutQuery(preCheckout.getId(), false, "Платеж не прошел валидацию")
                    .subscribe(
                        success -> log.info("Pre-checkout query rejected: {}", success),
                        error -> log.error("Failed to reject pre-checkout query", error)
                    );
            }
        } catch (Exception e) {
            log.error("Error processing pre-checkout query", e);
            // В случае ошибки отклоняем платеж
            telegramBotService.answerPreCheckoutQuery(preCheckout.getId(), false, "Внутренняя ошибка")
                .subscribe();
        }
    }

    /**
     * Обрабатывает успешный платеж
     */
    private void handleSuccessfulPayment(TelegramWebhookUpdate.TelegramMessage message) {
        var payment = message.getSuccessfulPayment();
        var user = message.getFrom();
        
        log.info("Processing successful payment: {} stars from user: {}", 
                payment.getTotalAmount(), user.getId());

        try {
            // Извлекаем ID доната из payload
            Long donationId = telegramPaymentService.extractDonationIdFromPayload(payment.getInvoicePayload());
            
            if (donationId != null) {
                // Завершаем донат в базе данных
                var donation = donationService.completeDonation(
                    donationId, 
                    payment.getTelegramPaymentChargeId(), 
                    payment.getProviderPaymentChargeId()
                );
                
                if (donation.isPresent()) {
                    log.info("Successfully completed donation: {}", donationId);
                    
                    // Отправляем благодарственное сообщение
                    String thankYouMessage = String.format(
                        "🌟 Спасибо за поддержку!\n\n" +
                        "Ваш донат на %d звезд принят!\n" +
                        "ID транзакции: %s",
                        payment.getTotalAmount(),
                        payment.getTelegramPaymentChargeId()
                    );
                    
                    telegramBotService.sendMessage(user.getId(), thankYouMessage)
                        .subscribe(
                            success -> log.info("Thank you message sent: {}", success),
                            error -> log.error("Failed to send thank you message", error)
                        );
                } else {
                    log.error("Failed to complete donation: {}", donationId);
                }
            } else {
                log.error("Could not extract donation ID from payload: {}", payment.getInvoicePayload());
            }
        } catch (Exception e) {
            log.error("Error processing successful payment", e);
        }
    }

    /**
     * Endpoint для установки webhook (для администрации)
     */
    @PostMapping("/setup")
    public ResponseEntity<String> setupWebhook(@RequestParam String webhookUrl) {
        log.info("Setting up webhook: {}", webhookUrl);
        
        telegramBotService.setWebhook(webhookUrl + "/webhook/telegram")
            .subscribe(
                success -> log.info("Webhook setup result: {}", success),
                error -> log.error("Failed to setup webhook", error)
            );
        
        return ResponseEntity.ok("Webhook setup initiated");
    }
}