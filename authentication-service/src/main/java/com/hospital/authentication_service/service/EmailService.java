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
    public void sendVerificationEmail(String toEmail, String username, String otp) {
        String subject = "Hospital System — Your Verification Code";
        String body = buildVerificationEmailBody(username, otp);
        sendHtmlEmail(toEmail, subject, body);
        log.info("OTP verification email dispatched to {}", toEmail);
    }

    @Async
    public void sendPasswordResetEmail(String toEmail, String username, String otp) {
        String subject = "Hospital System — Password Reset Code";
        String body = buildPasswordResetEmailBody(username, otp);
        sendHtmlEmail(toEmail, subject, body);
        log.info("Password reset OTP email dispatched to {}", toEmail);
    }

    // -------------------------------------------------------------------------
    // HTML templates
    // -------------------------------------------------------------------------

    private String buildVerificationEmailBody(String username, String otp) {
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
                                Email Verification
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
                                Use the verification code below to activate your account.
                              </p>
                              <!-- OTP Box -->
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 32px;">
                                <tr>
                                  <td style="border-radius:12px;background:linear-gradient(135deg,#1a73e8,#0d47a1);
                                              padding:24px 48px;text-align:center;">
                                    <p style="margin:0 0 6px;color:rgba(255,255,255,0.8);font-size:13px;
                                               font-weight:500;letter-spacing:1px;text-transform:uppercase;">Your verification code</p>
                                    <span style="font-size:42px;font-weight:800;color:#ffffff;
                                                 letter-spacing:10px;font-family:monospace;">%s</span>
                                  </td>
                                </tr>
                              </table>
                              <p style="margin:0;color:#a0aec0;font-size:12px;
                                         padding-top:24px;border-top:1px solid #e2e8f0;">
                                ⏱ This code expires in <strong>10 minutes</strong>.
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
                """.formatted(username, otp);
    }

    private String buildPasswordResetEmailBody(String username, String otp) {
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
                                Password Reset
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
                                We received a request to reset your password. Use the code below to
                                proceed. If you didn’t make this request, you can safely ignore this email.
                              </p>
                              <!-- OTP Box -->
                              <table cellpadding="0" cellspacing="0" style="margin:0 auto 32px;">
                                <tr>
                                  <td style="border-radius:12px;background:linear-gradient(135deg,#e53e3e,#c53030);
                                              padding:24px 48px;text-align:center;">
                                    <p style="margin:0 0 6px;color:rgba(255,255,255,0.8);font-size:13px;
                                               font-weight:500;letter-spacing:1px;text-transform:uppercase;">Your reset code</p>
                                    <span style="font-size:42px;font-weight:800;color:#ffffff;
                                                 letter-spacing:10px;font-family:monospace;">%s</span>
                                  </td>
                                </tr>
                              </table>
                              <p style="margin:0;color:#a0aec0;font-size:12px;
                                         padding-top:24px;border-top:1px solid #e2e8f0;">
                                ⏱ This code expires in <strong>10 minutes</strong>.
                                For security reasons, this code can only be used once.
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
                """.formatted(username, otp);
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
