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
import static org.mockito.Mockito.when;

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
        assertEquals(PaymentStatus.FAILED, pending.getStatus());
    }
}
