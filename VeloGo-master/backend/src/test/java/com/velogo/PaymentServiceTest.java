package com.velogo;

import com.velogo.domain.Payment;
import com.velogo.domain.Ride;
import com.velogo.domain.User;
import com.velogo.domain.enums.PaymentMethod;
import com.velogo.domain.enums.PaymentStatus;
import com.velogo.dto.PaymentDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.repository.PaymentRepository;
import com.velogo.repository.RideRepository;
import com.velogo.service.NotificationService;
import com.velogo.service.PaymentService;
import com.velogo.websocket.RideEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private RideRepository rideRepository;
    @Mock
    private NotificationService notificationService;
    @Mock
    private RideEventPublisher eventPublisher;

    private PaymentService paymentService;

    @BeforeEach
    void setUp() {
        paymentService = new PaymentService(paymentRepository, rideRepository, notificationService, eventPublisher);
        ReflectionTestUtils.setField(paymentService, "razorpayKeyId", "rzp_test_123");
        ReflectionTestUtils.setField(paymentService, "razorpayKeySecret", "secret_key");
        ReflectionTestUtils.setField(paymentService, "simulateMode", false);
    }

    @Test
    void createPaymentOrderRejectsAlreadyCompletedPayment() {
        User customer = User.builder().id("cust-1").fullName("Asha").build();
        Ride ride = Ride.builder().id("ride-1").customer(customer).finalFare(new BigDecimal("150.00")).build();
        Payment completed = Payment.builder().id("pay-1").ride(ride).customer(customer).status(PaymentStatus.SUCCESS).build();

        when(rideRepository.findById("ride-1")).thenReturn(Optional.of(ride));
        when(paymentRepository.findByRideId("ride-1")).thenReturn(Optional.of(completed));

        PaymentDtos.CreatePaymentOrderRequest req =
                new PaymentDtos.CreatePaymentOrderRequest("ride-1", PaymentMethod.RAZORPAY, "idem-1");

        assertThrows(BadRequestException.class, () -> paymentService.createPaymentOrder(customer, req));
    }

    @Test
    void verifyPaymentRejectsSimulatedSuccessWhenSimulateModeIsDisabled() {
        User customer = User.builder().id("cust-1").fullName("Asha").build();
        Ride ride = Ride.builder().id("ride-1").customer(customer).build();
        Payment pending = Payment.builder()
                .id("pay-1")
                .ride(ride)
                .customer(customer)
                .method(PaymentMethod.RAZORPAY)
                .status(PaymentStatus.PENDING)
                .razorpayOrderId("order_1")
                .build();

        when(paymentRepository.findById("pay-1")).thenReturn(Optional.of(pending));

        PaymentDtos.VerifyPaymentRequest req =
                new PaymentDtos.VerifyPaymentRequest("pay-1", "order_1", "pay_123", "invalid_sig", true);

        assertThrows(BadRequestException.class, () -> paymentService.verifyPayment(customer, req));
        assertThrows(BadRequestException.class, () -> paymentService.verifyPayment(customer, req));
        assertEquals(PaymentStatus.FAILED, pending.getStatus());
    }

    @Test
    void createPaymentOrderRejectsZeroFarePromotionalRideWithoutCallingGateway() {
        User customer = User.builder().id("cust-1").fullName("Asha").build();
        Ride freeRide = Ride.builder().id("ride-free-1").customer(customer).estimatedFare(BigDecimal.ZERO).finalFare(BigDecimal.ZERO).build();

        when(rideRepository.findById("ride-free-1")).thenReturn(Optional.of(freeRide));

        PaymentDtos.CreatePaymentOrderRequest req =
                new PaymentDtos.CreatePaymentOrderRequest("ride-free-1", PaymentMethod.RAZORPAY, "idem-free");

        assertThrows(BadRequestException.class, () -> paymentService.createPaymentOrder(customer, req));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void createPaymentOrderRejectsPromoFreeMethodForPositiveFareRide() {
        User customer = User.builder().id("cust-1").fullName("Asha").build();
        Ride paidRide = Ride.builder().id("ride-paid-1").customer(customer).finalFare(new BigDecimal("60.38")).build();

        when(rideRepository.findById("ride-paid-1")).thenReturn(Optional.of(paidRide));

        PaymentDtos.CreatePaymentOrderRequest req =
                new PaymentDtos.CreatePaymentOrderRequest("ride-paid-1", PaymentMethod.PROMO_FREE, "idem-bad");

        assertThrows(BadRequestException.class, () -> paymentService.createPaymentOrder(customer, req));
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void verifyPaymentRejectsZeroAmountEvenWhenSimulateModeIsEnabled() {
        ReflectionTestUtils.setField(paymentService, "simulateMode", true);
        User customer = User.builder().id("cust-1").fullName("Asha").build();
        Ride ride = Ride.builder().id("ride-zero-1").customer(customer).finalFare(BigDecimal.ZERO).build();
        Payment pendingZero = Payment.builder()
                .id("pay-zero-1")
                .ride(ride)
                .customer(customer)
                .amount(BigDecimal.ZERO)
                .method(PaymentMethod.RAZORPAY)
                .status(PaymentStatus.PENDING)
                .build();

        when(paymentRepository.findById("pay-zero-1")).thenReturn(Optional.of(pendingZero));

        PaymentDtos.VerifyPaymentRequest req =
                new PaymentDtos.VerifyPaymentRequest("pay-zero-1", "order_1", "pay_123", "sig", true);

        assertThrows(BadRequestException.class, () -> paymentService.verifyPayment(customer, req));
        assertEquals(PaymentStatus.PENDING, pendingZero.getStatus());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void positivePaymentOrderAndLiveHmacVerificationFlowRemainsUnchanged() throws Exception {
        User customer = User.builder().id("cust-1").fullName("Asha").email("a@b.com").phone("9876543210").build();
        Ride ride = Ride.builder()
                .id("ride-pos-1")
                .customer(customer)
                .pickupAddress("MG Road")
                .destAddress("Indiranagar")
                .distanceKm(new BigDecimal("5.00"))
                .durationMinutes(15)
                .finalFare(new BigDecimal("60.38"))
                .discountAmount(new BigDecimal("40.00"))
                .taxAmount(new BigDecimal("2.88"))
                .build();
        Payment pending = Payment.builder()
                .id("pay-pos-1")
                .ride(ride)
                .customer(customer)
                .amount(new BigDecimal("60.38"))
                .method(PaymentMethod.RAZORPAY)
                .status(PaymentStatus.PENDING)
                .build();

        when(rideRepository.findById("ride-pos-1")).thenReturn(Optional.of(ride));
        when(paymentRepository.findByRideId("ride-pos-1")).thenReturn(Optional.of(pending));
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> inv.getArgument(0));

        PaymentDtos.CreatePaymentOrderResponse orderRes = paymentService.createPaymentOrder(
                customer, new PaymentDtos.CreatePaymentOrderRequest("ride-pos-1", PaymentMethod.RAZORPAY, "idem-pos")
        );
        assertNotNull(orderRes.razorpayOrderId());
        assertEquals(new BigDecimal("60.38"), orderRes.amount());
        assertEquals(PaymentStatus.PENDING, orderRes.status());

        String rzpPayId = "pay_live_123";
        String payload = orderRes.razorpayOrderId() + "|" + rzpPayId;
        javax.crypto.Mac mac = javax.crypto.Mac.getInstance("HmacSHA256");
        mac.init(new javax.crypto.spec.SecretKeySpec("secret_key".getBytes(java.nio.charset.StandardCharsets.UTF_8), "HmacSHA256"));
        String sig = java.util.HexFormat.of().formatHex(mac.doFinal(payload.getBytes(java.nio.charset.StandardCharsets.UTF_8)));

        when(paymentRepository.findById("pay-pos-1")).thenReturn(Optional.of(pending));

        PaymentDtos.PaymentReceiptDto receipt = paymentService.verifyPayment(
                customer,
                new PaymentDtos.VerifyPaymentRequest("pay-pos-1", rzpPayId, orderRes.razorpayOrderId(), sig, false)
        );

        assertEquals(PaymentStatus.SUCCESS, receipt.status());
        assertEquals(PaymentMethod.RAZORPAY, receipt.method());
        assertEquals(new BigDecimal("60.38"), receipt.totalAmount());
    }
    }
}
