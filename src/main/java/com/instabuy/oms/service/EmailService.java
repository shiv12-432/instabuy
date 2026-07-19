package com.instabuy.oms.service;

import com.instabuy.oms.constants.AppConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Handles OTP generation/verification and transactional email delivery (welcome, OTP).
 * OTPs are stored in-memory with a configurable TTL and cleaned up on a fixed schedule.
 * Email bodies are rendered from Thymeleaf templates under templates/email/.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final EmailSender emailSender;
    private final TemplateEngine templateEngine;
    private final Environment environment;

    private static final SecureRandom secureRandom = new SecureRandom();

    private final Map<String, String> otpStore  = new ConcurrentHashMap<>();
    private final Map<String, Long>   otpExpiry = new ConcurrentHashMap<>();

    @Value("${app.otp.validity-ms}")
    private long otpValidityMs;

    @Value("${app.otp.cleanup-delay-ms}")
    private long otpCleanupDelayMs;

    /** Generates a 6-digit OTP, stores it with a configurable expiry, and emails it to the recipient. */
    public void sendOtp(String toEmail, String name, String purpose) {
        String otp = String.format("%06d", secureRandom.nextInt(1000000));
        otpStore.put(toEmail.toLowerCase(), otp);
        otpExpiry.put(toEmail.toLowerCase(), System.currentTimeMillis() + otpValidityMs);

        if (Arrays.asList(environment.getActiveProfiles()).contains("dev")) {
            log.warn("[DEV ONLY] [{}] OTP for {} is: {}", purpose, toEmail, otp);
        }
        log.info("OTP generated for {}", toEmail);

        Context ctx = new Context();
        ctx.setVariable("name",            name.isBlank() ? "there" : name);
        ctx.setVariable("otp",             otp);
        ctx.setVariable("purpose",         purpose);
        ctx.setVariable("validityMinutes", otpValidityMs / 60000);

        String body = templateEngine.process("email/otp-email", ctx);
        emailSender.sendHtml(toEmail, "InstaBuy — Your Verification Code", body);
        log.info("OTP email dispatched for {}", toEmail);
    }

    /** Validates and consumes the OTP; removes it from the store regardless of outcome. */
    public boolean verifyOtp(String email, String otp) {
        String key    = email.toLowerCase();
        String stored = otpStore.get(key);
        Long   expiry = otpExpiry.get(key);
        if (stored != null && stored.equals(otp.trim()) && expiry != null && System.currentTimeMillis() <= expiry) {
            otpStore.remove(key);
            otpExpiry.remove(key);
            log.debug("OTP verified and consumed for {}", email);
            return true;
        }
        log.warn("OTP verification failed for {}", email);
        otpStore.remove(key);
        otpExpiry.remove(key);
        return false;
    }

    /** Checks OTP validity without consuming it (non-destructive read). */
    public boolean isOtpValid(String email, String otp) {
        String key    = email.toLowerCase();
        String stored = otpStore.get(key);
        Long   expiry = otpExpiry.get(key);
        boolean valid = stored != null && stored.equals(otp.trim()) && expiry != null && System.currentTimeMillis() <= expiry;
        log.debug("OTP validity check for {} - result: {}", email, valid);
        return valid;
    }

    /** Sends a branded welcome email to a newly registered user. */
    public void sendWelcome(String toEmail, String name) {
        Context ctx = new Context();
        ctx.setVariable("name", name.isBlank() ? "there" : name);

        String body = templateEngine.process("email/welcome-email", ctx);
        emailSender.sendHtml(toEmail, "Welcome to InstaBuy!", body);
        log.info("Welcome email sent to {}", toEmail);
    }

    /** Removes all expired OTP entries from the in-memory store on a fixed schedule. */
    @Scheduled(fixedDelayString = "${app.otp.cleanup-delay-ms}")
    public void cleanupExpiredOtps() {
        long now = System.currentTimeMillis();
        otpExpiry.entrySet().removeIf(entry -> {
            if (entry.getValue() < now) {
                otpStore.remove(entry.getKey());
                return true;
            }
            return false;
        });
        log.debug("OTP cleanup completed");
    }
}
