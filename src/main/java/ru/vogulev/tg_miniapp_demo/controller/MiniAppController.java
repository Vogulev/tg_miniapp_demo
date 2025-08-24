package ru.vogulev.tg_miniapp_demo.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import ru.vogulev.tg_miniapp_demo.entity.Donation;
import ru.vogulev.tg_miniapp_demo.service.DonationService;
import ru.vogulev.tg_miniapp_demo.service.TelegramBotService;
import ru.vogulev.tg_miniapp_demo.service.TelegramPaymentService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class MiniAppController {

    private final DonationService donationService;
    private final TelegramBotService telegramBotService;
    private final TelegramPaymentService telegramPaymentService;

    @GetMapping("/")
    public String index(Model model) {
        return "index";
    }

    @PostMapping("/api/user-data")
    @ResponseBody
    public String saveUserData(@RequestParam String userData) {
        // Здесь можно сохранить данные пользователя
        System.out.println("Received user data: " + userData);
        return "Data saved successfully";
    }

    @GetMapping("/api/user-info")
    @ResponseBody
    public String getUserInfo() {
        return "{\"message\": \"Hello from Mini App!\", \"timestamp\": " + System.currentTimeMillis() + "}";
    }

    @PostMapping("/api/donations/create")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> createDonation(
            @RequestParam Long telegramUserId,
            @RequestParam String username,
            @RequestParam String firstName,
            @RequestParam(required = false) String lastName,
            @RequestParam Long amount,
            @RequestParam String currency,
            @RequestParam(required = false) String message) {
        
        try {
            // Создаем запись о донате в базе
            Donation donation = donationService.createDonation(
                telegramUserId, username, firstName, lastName, amount, currency, message);
            
            // Создаем invoice link для Telegram Stars
            String payload = telegramPaymentService.createDonationPayload(donation.getId());
            String title = "Поддержка проекта";
            String description = message != null && !message.trim().isEmpty() 
                ? message 
                : "Спасибо за поддержку нашего проекта!";
            
            try {
                String invoiceLink = telegramBotService.createInvoiceLink(
                    title, description, amount.intValue(), payload
                ).block(); // Блокируем для синхронного ответа
                
                Map<String, Object> response = new HashMap<>();
                response.put("success", true);
                response.put("donationId", donation.getId());
                response.put("invoiceLink", invoiceLink);
                response.put("amount", amount);
                response.put("currency", currency);
                return ResponseEntity.ok(response);
            } catch (Exception invoiceError) {
                Map<String, Object> errorResponse = new HashMap<>();
                errorResponse.put("success", false);
                errorResponse.put("error", "Failed to create invoice: " + invoiceError.getMessage());
                return ResponseEntity.badRequest().body(errorResponse);
            }
            
        } catch (Exception e) {
            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("success", false);
            errorResponse.put("error", e.getMessage());
            return ResponseEntity.badRequest().body(errorResponse);
        }
    }

    @PostMapping("/api/donations/{id}/complete")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> completeDonation(
            @PathVariable Long id,
            @RequestParam String telegramPaymentChargeId,
            @RequestParam String providerPaymentChargeId) {
        
        var donation = donationService.completeDonation(id, telegramPaymentChargeId, providerPaymentChargeId);
        
        Map<String, Object> response = new HashMap<>();
        if (donation.isPresent()) {
            response.put("success", true);
            response.put("donation", donation.get());
            return ResponseEntity.ok(response);
        } else {
            response.put("success", false);
            response.put("error", "Donation not found");
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/api/donations/user/{telegramUserId}")
    @ResponseBody
    public ResponseEntity<List<Donation>> getUserDonations(@PathVariable Long telegramUserId) {
        List<Donation> donations = donationService.getUserDonations(telegramUserId);
        return ResponseEntity.ok(donations);
    }

    @GetMapping("/api/donations/stats")
    @ResponseBody
    public ResponseEntity<DonationService.DonationStats> getDonationStats() {
        DonationService.DonationStats stats = donationService.getDonationStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/api/donations")
    @ResponseBody
    public ResponseEntity<List<Donation>> getAllDonations() {
        List<Donation> donations = donationService.getAllDonations();
        return ResponseEntity.ok(donations);
    }
}