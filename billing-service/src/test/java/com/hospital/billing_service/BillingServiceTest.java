package com.hospital.billing_service;

import com.hospital.billing_service.domain.entity.Invoice;
import com.hospital.billing_service.domain.enums.InvoiceStatus;
import com.hospital.billing_service.dto.request.GenerateInvoiceRequest;
import com.hospital.billing_service.dto.response.InvoiceResponse;
import com.hospital.billing_service.exception.BusinessRuleException;
import com.hospital.billing_service.exception.ResourceNotFoundException;
import com.hospital.billing_service.repository.InvoiceRepository;
import com.hospital.billing_service.repository.PaymentRepository;
import com.hospital.billing_service.service.ai.GroqAiService;
import com.hospital.billing_service.service.impl.BillingServiceImpl;
import com.hospital.billing_service.service.impl.PdfService;
import com.hospital.billing_service.service.payment.FlutterwaveService;
import com.hospital.billing_service.service.payment.PayazaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BillingServiceTest {

    @Mock InvoiceRepository invoiceRepository;
    @Mock PaymentRepository paymentRepository;
    @Mock FlutterwaveService flutterwaveService;
    @Mock PayazaService payazaService;
    @Mock GroqAiService groqAiService;
    @Mock PdfService pdfService;

    @InjectMocks BillingServiceImpl billingService;

    private GenerateInvoiceRequest generateRequest;
    private Invoice sampleInvoice;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(billingService, "vatPercentage", 7.5);
        ReflectionTestUtils.setField(billingService, "currency", "NGN");

        UUID appointmentId = UUID.randomUUID();
        UUID patientId = UUID.randomUUID();
        UUID doctorId = UUID.randomUUID();

        generateRequest = new GenerateInvoiceRequest();
        generateRequest.setAppointmentId(appointmentId);
        generateRequest.setPatientId(patientId);
        generateRequest.setPatientName("Chidi Nwosu");
        generateRequest.setPatientEmail("chidi@email.com");
        generateRequest.setDoctorId(doctorId);
        generateRequest.setDoctorName("Dr. Amaka Obi");
        generateRequest.setDoctorSpecialty("CARDIOLOGY");
        generateRequest.setAppointmentDate("2026-08-15");
        generateRequest.setConsultationFee(15000.0);

        sampleInvoice = Invoice.builder()
                .id(UUID.randomUUID())
                .invoiceNumber("INV-2026-0001")
                .appointmentId(appointmentId)
                .patientId(patientId)
                .patientName("Chidi Nwosu")
                .patientEmail("chidi@email.com")
                .doctorId(doctorId)
                .doctorName("Dr. Amaka Obi")
                .doctorSpecialty("CARDIOLOGY")
                .appointmentDate("2026-08-15")
                .consultationFee(15000.0)
                .vatAmount(1125.0)
                .totalAmount(16125.0)
                .amountPaid(0.0)
                .additionalCharges(0.0)
                .discountAmount(0.0)
                .insuranceCoverageAmount(0.0)
                .currency("NGN")
                .status(InvoiceStatus.ISSUED)
                .build();
    }

    @Test
    @DisplayName("Should generate invoice with correct VAT calculation")
    void shouldGenerateInvoiceWithVat() {
        when(invoiceRepository.existsByAppointmentId(any())).thenReturn(false);
        when(invoiceRepository.findLatestInvoiceNumbers(any())).thenReturn(List.of());
        when(invoiceRepository.save(any(Invoice.class))).thenReturn(sampleInvoice);

        InvoiceResponse response = billingService.generateInvoice(generateRequest);

        assertThat(response).isNotNull();
        assertThat(response.getConsultationFee()).isEqualTo(15000.0);
        assertThat(response.getVatAmount()).isEqualTo(1125.0); // 7.5% of 15000
        assertThat(response.getTotalAmount()).isEqualTo(16125.0);
    }

    @Test
    @DisplayName("Should return existing invoice if already generated (idempotent)")
    void shouldBeIdempotent() {
        when(invoiceRepository.existsByAppointmentId(generateRequest.getAppointmentId())).thenReturn(true);
        when(invoiceRepository.findByAppointmentId(generateRequest.getAppointmentId()))
                .thenReturn(Optional.of(sampleInvoice));

        billingService.generateInvoice(generateRequest);

        verify(invoiceRepository, never()).save(any());
    }

    @Test
    @DisplayName("Should throw ResourceNotFoundException for unknown invoice")
    void shouldThrowForUnknownInvoice() {
        UUID unknownId = UUID.randomUUID();
        when(invoiceRepository.findById(unknownId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> billingService.getInvoiceById(unknownId))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("Should throw BusinessRuleException when paying an already paid invoice")
    void shouldThrowWhenInvoiceAlreadyPaid() {
        sampleInvoice.setStatus(InvoiceStatus.PAID);
        when(invoiceRepository.findById(sampleInvoice.getId())).thenReturn(Optional.of(sampleInvoice));

        assertThatThrownBy(() -> billingService.initiateFlutterwavePayment(sampleInvoice.getId()))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("already paid");
    }

    @Test
    @DisplayName("Should waive invoice correctly")
    void shouldWaiveInvoice() {
        when(invoiceRepository.findById(sampleInvoice.getId())).thenReturn(Optional.of(sampleInvoice));
        when(invoiceRepository.save(any())).thenReturn(sampleInvoice);

        billingService.waiverInvoice(sampleInvoice.getId(), "Financial hardship");

        assertThat(sampleInvoice.getStatus()).isEqualTo(InvoiceStatus.WAIVED);
        assertThat(sampleInvoice.getWaiverReason()).isEqualTo("Financial hardship");
    }

    @Test
    @DisplayName("Should apply discount and recalculate total")
    void shouldApplyDiscount() {
        when(invoiceRepository.findById(sampleInvoice.getId())).thenReturn(Optional.of(sampleInvoice));
        when(invoiceRepository.save(any())).thenReturn(sampleInvoice);

        billingService.applyDiscount(sampleInvoice.getId(), 2000.0, "Staff discount");

        assertThat(sampleInvoice.getDiscountAmount()).isEqualTo(2000.0);
        assertThat(sampleInvoice.getTotalAmount()).isLessThan(16125.0);
    }
}
