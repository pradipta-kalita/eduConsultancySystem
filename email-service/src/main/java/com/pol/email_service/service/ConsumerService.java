package com.pol.email_service.service;


import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
public class ConsumerService {

    @KafkaListener(topics = "user-registered-topic", groupId = "notification-service")
    public void processRegistrationOtp(Object message) {
        System.out.println("Processing Registration OTP: " + message.toString());
    }

    @KafkaListener(topics = "forgot-password-topic", groupId = "notification-service")
    public void processForgotPasswordOtp(Object message) {
        System.out.println("Processing Forgot Password OTP for: " + message.toString());
    }

//    @KafkaListener(topics = "user-verified", groupId = "notification-service")
//    public void processWelcomeEmail(RegisterEvent message) {
//        System.out.println("Processing Welcome Email for: " + message.getNumber());
//        // Implement logic to send the welcome email
//    }
}
