package com.pol.user_service.service;

import com.pol.user_service.auth.dto.AuthResponseDTO;
import com.pol.user_service.auth.dto.EmailRequestDTO;
import com.pol.user_service.auth.dto.VerifyOtpDTO;
import com.pol.user_service.auth.model.ForgotPassword;
import com.pol.user_service.auth.model.User;
import com.pol.user_service.auth.repository.ForgotPasswordRepository;
import com.pol.user_service.auth.repository.UserRepository;
import com.pol.user_service.auth.service.AuthService;
import com.pol.user_service.auth.service.JwtService;
import com.pol.user_service.auth.service.RefreshTokenService;
import com.pol.user_service.config.KafkaConfig;
import com.pol.user_service.constants.KafkaTopics;
import com.pol.user_service.exception.customExceptions.InvalidOTPException;
import com.pol.user_service.exception.customExceptions.OTPExpiredException;
import com.pol.user_service.exception.customExceptions.TooManyAttemptsException;
import com.pol.user_service.exception.customExceptions.UserNotFoundException;
import com.pol.user_service.schema.avro.ForgotPasswordEvent;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Date;
import java.util.Random;

@Service
public class EmailService {
    private final UserRepository userRepository;
    private final ForgotPasswordRepository forgotPasswordRepository;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    private static final Logger logger = LoggerFactory.getLogger(EmailService.class);
    private final KafkaTemplate<String,Object> kafkaTemplate;

    @Value("${jwt.expiration}")
    private long jwtExpiration;

    public EmailService(UserRepository userRepository,
                        ForgotPasswordRepository forgotPasswordRepository,
                        JwtService jwtService,
                        RefreshTokenService refreshTokenService,
                        KafkaTemplate<String, Object> kafkaTemplate) {
        this.userRepository = userRepository;
        this.forgotPasswordRepository = forgotPasswordRepository;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Value("${jwt.forgot-expiration}")
    private long forgotPasswordExpiration;


    public String verifyEmailAndSendOTP(EmailRequestDTO emailRequestDTO) {
        User user = userRepository.findByEmail(emailRequestDTO.getEmail()).orElseThrow(()->
                new UserNotFoundException("User not found with email address : "+
                        emailRequestDTO.getEmail()));

        Integer otp = otpGenerator();
        ForgotPassword forgotPasswordObj = ForgotPassword.builder()
                .otp(otp)
                .expirationTime(new Date((System.currentTimeMillis()+forgotPasswordExpiration)))
                .user(user)
                .build();
        forgotPasswordRepository.save(forgotPasswordObj);

        ForgotPasswordEvent newForgotPasswordEvent = new ForgotPasswordEvent();
        newForgotPasswordEvent.setEmail(user.getEmail());
        newForgotPasswordEvent.setOtp(otp.toString());
        newForgotPasswordEvent.setName(user.getFirstName()+" "+user.getLastName());
        try {
            kafkaTemplate.send(KafkaTopics.ForgotPasswordTopic, newForgotPasswordEvent);
        } catch (Exception kafkaException) {
            logger.error("Failed to publish forgot password event to Kafka", kafkaException);
        }
        return "Email sent for verification";
    }


    @Transactional
    public AuthResponseDTO verifyOTP(VerifyOtpDTO verifyOtpDTO,HttpServletResponse response) {
        User user = userRepository.findByEmail(verifyOtpDTO.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User not found with email address: " + verifyOtpDTO.getEmail()));

        ForgotPassword forgotPasswordObj = user.getForgotPassword();
        if (forgotPasswordObj == null) {
            throw new InvalidOTPException("The provided OTP or email is incorrect or you haven't requested for an OTP yet. Please check your details and try again.");
        }

        if (forgotPasswordObj.getExpirationTime().before(Date.from(Instant.now()))) {
            forgotPasswordRepository.deleteById(forgotPasswordObj.getId());
            throw new OTPExpiredException("OTP has expired. Please request a new one.");
        }

        if (forgotPasswordObj.getAttempts() >= 3) {
            forgotPasswordRepository.deleteById(forgotPasswordObj.getId());
            throw new TooManyAttemptsException("Too many attempts. Please request a new OTP.");
        }

        if (!forgotPasswordObj.getOtp().equals(verifyOtpDTO.getOtp())) {
            forgotPasswordObj.setAttempts(forgotPasswordObj.getAttempts() + 1);
            forgotPasswordRepository.save(forgotPasswordObj);
            throw new InvalidOTPException("Invalid OTP for email: " + verifyOtpDTO.getEmail());
        }

        user.setForgotPassword(null);
        userRepository.save(user);

        var accessToken = jwtService.generateToken(user);
        var refreshToken = refreshTokenService.createRefreshToken(user.getEmail());

        addAccessTokenToCookie(response,accessToken);
        return AuthResponseDTO.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken.getRefreshToken())
                .build();
    }

    private void addAccessTokenToCookie(HttpServletResponse response, String accessToken) {
        int cookieExpiryTimeInSeconds = (int) (jwtExpiration/1000);
        Cookie cookie = new Cookie("accessToken", accessToken);
        cookie.setHttpOnly(true); // Make the cookie HttpOnly
//        cookie.setSecure(true); // Ensure the cookie is sent over HTTPS
        cookie.setPath("/"); // Cookie available for the entire domain
        cookie.setMaxAge(cookieExpiryTimeInSeconds); // Expiration time in seconds (1 hour)
//        cookie.setDomain("yourdomain.com"); // Adjust domain if needed
        response.addCookie(cookie); // Add the cookie to the response
    }


    private Integer otpGenerator(){
        Random random = new Random();
        return random.nextInt(100_000,999_999);
    }
}
