package com.hospital.authentication_service.service;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromAddress;

    @Value("${application.base-url}")
    private String baseUrl;

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    @Async
    public void sendVerificationEmail(String toEmail, String username, String token) {
        String verifyUrl = baseUrl + "/auth/verify?token=" + token;
        String subject = "Hospital System — Verify Your Email Address";
        String body = buildVerificationEmailBody(username, verifyUrl);
        sendHtmlEmail(toEmail, subject, body);
        log.info("Verification email dispatched to {}", toEmail);
    }

    @Async
    public void sendPasswordResetEmail(String toEmail, String username, String token) {
        String resetUrl = baseUrl + "/auth/reset-password?token=" + token;
        String subject = "Hospital System — Password Reset Request";
        String body = buildPasswordResetEmailBody(username, resetUrl);
        sendHtmlEmail(toEmail, subject, body);
        log.info("Password reset email dispatched to {}", toEmail);
    }

    // -------------------------------------------------------------------------
    // HTML templates
    // -------------------------------------------------------------------------

    private String buildVerificationEmailBody(String username, String verifyUrl) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8"/>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
                  <title>Verify Your Email</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f0f4f8;font-family:'Segoe UI',Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background-color:#f0f4f8;padding:40px 0;">
                    <tr>
                      <td align="center">
                        <table width="600" cellpadding="0" cellspacing="0"
                               style="background-color:#ffffff;border-radius:12px;overflow:hidden;
                                      box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                          <!-- Header -->
                          <tr>
                            <td style="background:linear-gradient(135deg,#1a73e8 0%%,#0d47a1 100%%);
                                        padding:36px 40px;text-align:center;">
                              <h1 style="margin:0;color:#ffffff;font-size:26px;font-weight:700;
                                         letter-spacing:-0.5px;">🏥 Hospital Management System</h1>
                              <p style="margin:8px 0 0;color:rgba(255,255,255,0.85);font-size:14px;">
                                Authentication Service
                              </p>
                            </td>
                          </tr>
                          <!-- Body -->
                          <tr>
                            <td style="padding:40px 40px 32px;">
                              <h2 style="margin:0 0 16px;color:#1a1a2e;font-size:22px;font-weight:600;">
                                Welcome, %s!
                              </h2>
                              <p style="margin:0 0 24px;color:#4a5568;font-size:15px;line-height:1.6;">
                                Thank you for registering with the Hospital Management System.
                                Please verify your email address to activate your account and gain access.
                              </p>
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 32px;">
                                <tr>
                                  <td style="border-radius:8px;background:linear-gradient(135deg,#1a73e8,#0d47a1);">
                                    <a href="%s"
                                       style="display:inline-block;padding:14px 36px;
                                              color:#ffffff;text-decoration:none;
                                              font-size:15px;font-weight:600;border-radius:8px;">
                                      ✓ Verify My Email
                                    </a>
                                  </td>
                                </tr>
                              </table>
                              <p style="margin:0 0 8px;color:#718096;font-size:13px;">
                                Or copy and paste this link into your browser:
                              </p>
                              <p style="margin:0 0 24px;font-size:12px;color:#1a73e8;word-break:break-all;">
                                %s
                              </p>
                              <p style="margin:0;color:#a0aec0;font-size:12px;
                                         padding-top:24px;border-top:1px solid #e2e8f0;">
                                ⏱ This link expires in <strong>24 hours</strong>.
                                If you did not create an account, you can safely ignore this email.
                              </p>
                            </td>
                          </tr>
                          <!-- Footer -->
                          <tr>
                            <td style="background-color:#f7fafc;padding:20px 40px;text-align:center;
                                        border-top:1px solid #e2e8f0;">
                              <p style="margin:0;color:#a0aec0;font-size:12px;">
                                © 2025 Hospital Management System. All rights reserved.
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(username, verifyUrl, verifyUrl);
    }

    private String buildPasswordResetEmailBody(String username, String resetUrl) {
        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                  <meta charset="UTF-8"/>
                  <meta name="viewport" content="width=device-width, initial-scale=1.0"/>
                  <title>Reset Your Password</title>
                </head>
                <body style="margin:0;padding:0;background-color:#f0f4f8;font-family:'Segoe UI',Arial,sans-serif;">
                  <table width="100%%" cellpadding="0" cellspacing="0" style="background-color:#f0f4f8;padding:40px 0;">
                    <tr>
                      <td align="center">
                        <table width="600" cellpadding="0" cellspacing="0"
                               style="background-color:#ffffff;border-radius:12px;overflow:hidden;
                                      box-shadow:0 4px 24px rgba(0,0,0,0.08);">
                          <!-- Header -->
                          <tr>
                            <td style="background:linear-gradient(135deg,#e53e3e 0%%,#c53030 100%%);
                                        padding:36px 40px;text-align:center;">
                              <h1 style="margin:0;color:#ffffff;font-size:26px;font-weight:700;
                                         letter-spacing:-0.5px;">🏥 Hospital Management System</h1>
                              <p style="margin:8px 0 0;color:rgba(255,255,255,0.85);font-size:14px;">
                                Password Reset Request
                              </p>
                            </td>
                          </tr>
                          <!-- Body -->
                          <tr>
                            <td style="padding:40px 40px 32px;">
                              <h2 style="margin:0 0 16px;color:#1a1a2e;font-size:22px;font-weight:600;">
                                Hello, %s
                              </h2>
                              <p style="margin:0 0 24px;color:#4a5568;font-size:15px;line-height:1.6;">
                                We received a request to reset your password. Click the button below
                                to choose a new password. If you didn't make this request, please
                                ignore this email — your password will remain unchanged.
                              </p>
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 32px;">
                                <tr>
                                  <td style="border-radius:8px;background:linear-gradient(135deg,#e53e3e,#c53030);">
                                    <a href="%s"
                                       style="display:inline-block;padding:14px 36px;
                                              color:#ffffff;text-decoration:none;
                                              font-size:15px;font-weight:600;border-radius:8px;">
                                      🔒 Reset My Password
                                    </a>
                                  </td>
                                </tr>
                              </table>
                              <p style="margin:0 0 8px;color:#718096;font-size:13px;">
                                Or copy and paste this link into your browser:
                              </p>
                              <p style="margin:0 0 24px;font-size:12px;color:#e53e3e;word-break:break-all;">
                                %s
                              </p>
                              <p style="margin:0;color:#a0aec0;font-size:12px;
                                         padding-top:24px;border-top:1px solid #e2e8f0;">
                                ⏱ This link expires in <strong>24 hours</strong>.
                                For security reasons, this link can only be used once.
                              </p>
                            </td>
                          </tr>
                          <!-- Footer -->
                          <tr>
                            <td style="background-color:#f7fafc;padding:20px 40px;text-align:center;
                                        border-top:1px solid #e2e8f0;">
                              <p style="margin:0;color:#a0aec0;font-size:12px;">
                                © 2025 Hospital Management System. All rights reserved.
                              </p>
                            </td>
                          </tr>
                        </table>
                      </td>
                    </tr>
                  </table>
                </body>
                </html>
                """.formatted(username, resetUrl, resetUrl);
    }

    // -------------------------------------------------------------------------
    // Transport
    // -------------------------------------------------------------------------

    private void sendHtmlEmail(String to, String subject, String htmlBody) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(fromAddress);
            helper.setTo(to);
            helper.setSubject(subject);
            helper.setText(htmlBody, true);
            mailSender.send(message);
        } catch (MessagingException ex) {
            log.error("Failed to send email to {}: {}", to, ex.getMessage(), ex);
            throw new RuntimeException("Email sending failed", ex);
        }
    }
}
