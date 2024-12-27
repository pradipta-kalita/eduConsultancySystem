package com.pol.user_service.service;

import com.pol.user_service.auth.dto.AuthResponseDTO;
import com.pol.user_service.auth.dto.EmailRequestDTO;
import com.pol.user_service.auth.dto.VerifyOtpDTO;
import com.pol.user_service.auth.model.ForgotPassword;
import com.pol.user_service.auth.model.User;
import com.pol.user_service.auth.model.UserRole;
import com.pol.user_service.auth.repository.ForgotPasswordRepository;
import com.pol.user_service.auth.repository.UserRepository;
import com.pol.user_service.auth.service.GenerateCookies;
import com.pol.user_service.auth.service.JwtService;
import com.pol.user_service.auth.service.RefreshTokenService;
import com.pol.user_service.constants.KafkaTopics;
import com.pol.user_service.exception.customExceptions.InvalidOTPException;
import com.pol.user_service.exception.customExceptions.OTPExpiredException;
import com.pol.user_service.exception.customExceptions.TooManyAttemptsException;
import com.pol.user_service.exception.customExceptions.UserNotFoundException;
import com.pol.user_service.schema.avro.ForgotPasswordEvent;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final UserRepository userRepository;
    private final ForgotPasswordRepository forgotPasswordRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final GenerateCookies generateCookies;

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private final KafkaTemplate<String, Object> kafkaTemplate;

    @Value("${jwt.forgot-expiration}")
    private long forgotPasswordExpiration;

    public String verifyEmailAndSendOTP(EmailRequestDTO emailRequestDTO) {
        User user = userRepository.findByEmail(emailRequestDTO.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User not found with email address: " + emailRequestDTO.getEmail()));

        Integer otp = otpGenerator();
        ForgotPassword forgotPasswordObj = ForgotPassword.builder()
                .otp(otp)
                .expirationTime(new Date(System.currentTimeMillis() + forgotPasswordExpiration))
                .user(user)
                .attempts(0) // Ensure attempts are initialized to 0
                .build();
        forgotPasswordRepository.save(forgotPasswordObj);

        ForgotPasswordEvent forgotPasswordEvent = new ForgotPasswordEvent();
        forgotPasswordEvent.setEmail(user.getEmail());
        forgotPasswordEvent.setOtp(otp.toString());
        forgotPasswordEvent.setName(user.getFirstName() + " " + user.getLastName());

        try {
            kafkaTemplate.send(KafkaTopics.ForgotPasswordTopic, forgotPasswordEvent);
        } catch (Exception kafkaException) {
            logger.error("Failed to publish forgot password event to Kafka", kafkaException);
        }
        return "Email sent for verification";
    }

    @Transactional
    public AuthResponseDTO verifyOTP(VerifyOtpDTO verifyOtpDTO, HttpServletResponse response) {
        User user = userRepository.findByEmail(verifyOtpDTO.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User not found with email address: " + verifyOtpDTO.getEmail()));

        UUID forgotPasswordId = user.getForgotPassword().getId();
        ForgotPassword forgotPasswordObj = forgotPasswordRepository.findById(forgotPasswordId).orElseThrow(()->
                new OTPExpiredException("OTP expired. request a new one."));
        if (forgotPasswordObj == null) {
            throw new InvalidOTPException("No OTP request found for the provided email.");
        }

        if (forgotPasswordObj.getExpirationTime().before(Date.from(Instant.now()))) {
            logger.warn("OTP expired for email: {}", verifyOtpDTO.getEmail());
            user.setForgotPassword(null); // Remove the OTP association
            userRepository.save(user);
            throw new OTPExpiredException("OTP has expired. Please request a new one.");
        }


        if (!forgotPasswordObj.getOtp().equals(verifyOtpDTO.getOtp())) {
            System.out.println(forgotPasswordObj.getAttempts()+" TOTAL ATTEMPTS BEFORE");
            forgotPasswordObj.setAttempts(forgotPasswordObj.getAttempts() + 1);
            ForgotPassword newForgotPasswordObj = forgotPasswordRepository.save(forgotPasswordObj);
            userRepository.save(user);
            System.out.println(newForgotPasswordObj.getAttempts()+" TOTAL ATTEMPTS AFTER");
//            if (newForgotPasswordObj.getAttempts() >= 3) {
//                logger.warn("Too many OTP attempts for email: {}", verifyOtpDTO.getEmail());
//                user.setForgotPassword(null); // Remove the OTP association
//                userRepository.save(user);
//                throw new TooManyAttemptsException("Too many attempts. Please request a new OTP.");
//            }
            logger.warn("Invalid OTP attempt for email: {}", verifyOtpDTO.getEmail());
            throw new InvalidOTPException("Invalid OTP for email: " + verifyOtpDTO.getEmail());
        }

        // OTP is valid
        System.out.println("THIS IS GETTING EXECUTED");
        user.setForgotPassword(null); // Remove OTP after successful verification
        userRepository.save(user);

        String accessToken = jwtService.generateToken(user);
        var refreshToken = refreshTokenService.createRefreshToken(user.getEmail());

        generateCookies.addRefreshTokenToCookie(response, refreshToken.getRefreshToken());
        Set<UserRole> roles = user.getRoles();
        String roleName = roles.iterator().next().getRoleName();

        return AuthResponseDTO.builder()
                .accessToken(accessToken)
                .role(roleName)
                .username(user.getActualUsername())
                .build();
    }

    private Integer otpGenerator() {
        Random random = new Random();
        return random.nextInt(900_000) + 100_000; // Generate 6-digit OTP
    }
}
