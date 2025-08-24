package ru.vogulev.tg_miniapp_demo.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;
import ru.vogulev.tg_miniapp_demo.dto.telegram.CreateInvoiceLinkRequest;

import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class TelegramBotService {

    @Value("${telegram.bot.token}")
    private String botToken;

    private final WebClient.Builder webClientBuilder;
    private final ObjectMapper objectMapper;

    private WebClient getTelegramClient() {
        return webClientBuilder
                .baseUrl("https://api.telegram.org/bot" + botToken)
                .build();
    }

    /**
     * Создает ссылку на invoice для оплаты в Telegram Stars
     */
    public Mono<String> createInvoiceLink(String title, String description, 
                                         Integer amountStars, String payload) {
        
        CreateInvoiceLinkRequest request = CreateInvoiceLinkRequest.builder()
                .title(title)
                .description(description)
                .payload(payload)
                .providerToken("") // Пустой для Telegram Stars
                .currency("XTR") // Telegram Stars currency code
                .prices(List.of(
                    CreateInvoiceLinkRequest.LabeledPrice.builder()
                        .label("Поддержка проекта")
                        .amount(amountStars) // В звездах, не в копейках!
                        .build()
                ))
                // Убираем фото пока
                .build();

        log.info("Creating invoice link for {} stars with payload: {}", amountStars, payload);

        log.info("Sending createInvoiceLink request: {}", request);
        
        return getTelegramClient()
                .post()
                .uri("/createInvoiceLink")
                .bodyValue(request)
                .retrieve()
                .onStatus(status -> status.is4xxClientError() || status.is5xxServerError(), clientResponse -> {
                    return clientResponse.bodyToMono(String.class)
                            .map(errorBody -> {
                                log.error("Telegram API error response: {}", errorBody);
                                return new RuntimeException("Telegram API error: " + errorBody);
                            });
                })
                .bodyToMono(Map.class)
                .map(response -> {
                    log.info("Telegram API response: {}", response);
                    if ((Boolean) response.get("ok")) {
                        String invoiceLink = (String) response.get("result");
                        log.info("Successfully created invoice link: {}", invoiceLink);
                        return invoiceLink;
                    } else {
                        log.error("Failed to create invoice link: {}", response);
                        throw new RuntimeException("Failed to create invoice: " + response.get("description"));
                    }
                })
                .doOnError(error -> log.error("Error creating invoice link", error));
    }

    /**
     * Подтверждает pre-checkout query
     */
    public Mono<Boolean> answerPreCheckoutQuery(String preCheckoutQueryId, boolean ok, String errorMessage) {
        Map<String, Object> params = Map.of(
            "pre_checkout_query_id", preCheckoutQueryId,
            "ok", ok,
            "error_message", errorMessage != null ? errorMessage : ""
        );

        log.info("Answering pre-checkout query: {} with result: {}", preCheckoutQueryId, ok);

        return getTelegramClient()
                .post()
                .uri("/answerPreCheckoutQuery")
                .bodyValue(params)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    boolean success = (Boolean) response.get("ok");
                    if (success) {
                        log.info("Successfully answered pre-checkout query");
                    } else {
                        log.error("Failed to answer pre-checkout query: {}", response);
                    }
                    return success;
                })
                .doOnError(error -> log.error("Error answering pre-checkout query", error));
    }

    /**
     * Отправляет сообщение пользователю
     */
    public Mono<Boolean> sendMessage(Long chatId, String text) {
        Map<String, Object> params = Map.of(
            "chat_id", chatId,
            "text", text,
            "parse_mode", "HTML"
        );

        log.info("Sending message to chat {}: {}", chatId, text);

        return getTelegramClient()
                .post()
                .uri("/sendMessage")
                .bodyValue(params)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    boolean success = (Boolean) response.get("ok");
                    if (success) {
                        log.info("Successfully sent message to chat {}", chatId);
                    } else {
                        log.error("Failed to send message: {}", response);
                    }
                    return success;
                })
                .doOnError(error -> log.error("Error sending message", error));
    }

    /**
     * Устанавливает webhook для бота
     */
    public Mono<Boolean> setWebhook(String webhookUrl) {
        Map<String, Object> params = Map.of(
            "url", webhookUrl,
            "allowed_updates", List.of("message", "pre_checkout_query")
        );

        log.info("Setting webhook to: {}", webhookUrl);

        return getTelegramClient()
                .post()
                .uri("/setWebhook")
                .bodyValue(params)
                .retrieve()
                .bodyToMono(Map.class)
                .map(response -> {
                    boolean success = (Boolean) response.get("ok");
                    if (success) {
                        log.info("Successfully set webhook to: {}", webhookUrl);
                    } else {
                        log.error("Failed to set webhook: {}", response);
                    }
                    return success;
                })
                .doOnError(error -> log.error("Error setting webhook", error));
    }
}