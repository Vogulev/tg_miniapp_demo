package ru.vogulev.tg_miniapp_demo.dto.telegram;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class TelegramWebhookUpdate {
    
    @JsonProperty("update_id")
    private Long updateId;
    
    private TelegramMessage message;
    
    @JsonProperty("pre_checkout_query")
    private PreCheckoutQuery preCheckoutQuery;
    
    @Data
    public static class TelegramMessage {
        @JsonProperty("message_id")
        private Long messageId;
        
        private TelegramUser from;
        
        @JsonProperty("successful_payment")
        private SuccessfulPayment successfulPayment;
    }
    
    @Data
    public static class TelegramUser {
        private Long id;
        
        @JsonProperty("is_bot")
        private Boolean isBot;
        
        @JsonProperty("first_name")
        private String firstName;
        
        @JsonProperty("last_name")
        private String lastName;
        
        private String username;
        
        @JsonProperty("language_code")
        private String languageCode;
    }
    
    @Data
    public static class PreCheckoutQuery {
        private String id;
        private TelegramUser from;
        private String currency;
        
        @JsonProperty("total_amount")
        private Integer totalAmount;
        
        @JsonProperty("invoice_payload")
        private String invoicePayload;
    }
    
    @Data
    public static class SuccessfulPayment {
        private String currency;
        
        @JsonProperty("total_amount")
        private Integer totalAmount;
        
        @JsonProperty("invoice_payload")
        private String invoicePayload;
        
        @JsonProperty("telegram_payment_charge_id")
        private String telegramPaymentChargeId;
        
        @JsonProperty("provider_payment_charge_id")
        private String providerPaymentChargeId;
    }
}