package ru.vogulev.tg_miniapp_demo.dto.telegram;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Builder;
import lombok.Data;

import java.util.List;

@Data
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CreateInvoiceLinkRequest {
    
    private String title;
    private String description;
    private String payload;
    
    @JsonProperty("provider_token")
    private String providerToken;
    
    private String currency;
    
    private List<LabeledPrice> prices;
    
    @JsonProperty("max_tip_amount")
    private Integer maxTipAmount;
    
    @JsonProperty("suggested_tip_amounts")
    private List<Integer> suggestedTipAmounts;
    
    @JsonProperty("photo_url")
    private String photoUrl;
    
    @JsonProperty("photo_size")
    private Integer photoSize;
    
    @JsonProperty("photo_width")
    private Integer photoWidth;
    
    @JsonProperty("photo_height")
    private Integer photoHeight;
    
    @JsonProperty("need_name")
    private Boolean needName;
    
    @JsonProperty("need_phone_number")
    private Boolean needPhoneNumber;
    
    @JsonProperty("need_email")
    private Boolean needEmail;
    
    @JsonProperty("need_shipping_address")
    private Boolean needShippingAddress;
    
    @JsonProperty("send_phone_number_to_provider")
    private Boolean sendPhoneNumberToProvider;
    
    @JsonProperty("send_email_to_provider")
    private Boolean sendEmailToProvider;
    
    @JsonProperty("is_flexible")
    private Boolean isFlexible;
    
    @Data
    @Builder
    public static class LabeledPrice {
        private String label;
        private Integer amount;
    }
}