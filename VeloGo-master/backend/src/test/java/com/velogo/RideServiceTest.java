package com.velogo;

import com.velogo.domain.*;
import com.velogo.domain.enums.PaymentMethod;
import com.velogo.domain.enums.PaymentStatus;
import com.velogo.domain.enums.RideStatus;
import com.velogo.domain.enums.Role;
import com.velogo.domain.enums.VehicleCategory;
import com.velogo.domain.enums.VerificationStatus;
import com.velogo.dto.RideDtos;
import com.velogo.exception.BadRequestException;
import com.velogo.exception.ForbiddenException;
import com.velogo.repository.*;
import com.velogo.service.*;
import com.velogo.websocket.RideEventPublisher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RideServiceTest {

    @Mock private RideRepository rideRepository;
    @Mock private RideStatusHistoryRepository historyRepository;
    @Mock private CaptainProfileRepository captainRepository;
    @Mock private CustomerProfileRepository customerProfileRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private RoutingService routingService;
    @Mock private FareCalculationService fareCalculationService;
    @Mock private MatchingService matchingService;
    @Mock private NotificationService notificationService;
    @Mock private RideEventPublisher eventPublisher;
    @Mock private SubscriptionService subscriptionService;
    @Mock private CorporateService corporateService;
    @Mock private FareConfigurationRepository fareConfigRepository;
    @Mock private CompanyRepository companyRepository;

    @InjectMocks private RideService rideService;

    private User customer;
    private User captainUser;
    private CaptainProfile captainProfile;
    private Vehicle vehicle;

    @BeforeEach
    void setUp() {
        customer = User.builder()
                .id("cust-1")
                .email("cust@velogo.com")
                .phone("+919876543210")
                .fullName("Customer One")
                .role(Role.ROLE_CUSTOMER)
                .active(true)
                .build();

        captainUser = User.builder()
                .id("capt-u-1")
                .email("captain@velogo.com")
                .phone("+919876543220")
                .fullName("Captain Rahul")
                .role(Role.ROLE_CAPTAIN)
                .active(true)
                .build();

        captainProfile = CaptainProfile.builder()
                .id("capt-1")
                .user(captainUser)
                .drivingLicenseNumber("DL-123")
                .verificationStatus(VerificationStatus.APPROVED)
                .online(true)
                .available(true)
                .ratingAvg(new BigDecimal("4.90"))
                .totalRides(10)
                .totalEarnings(new BigDecimal("1000.00"))
                .build();

        vehicle = Vehicle.builder()
                .id("veh-1")
                .captain(captainProfile)
                .category(VehicleCategory.BIKE)
                .model("Honda Activa")
                .registrationNumber("KA-01-AB-1234")
                .color("Yellow")
                .build();

        captainProfile.setVehicle(vehicle);
    }

    @Test
    void testCaptainAcceptsRideSuccessfully() {
        Ride ride = Ride.builder()
                .id("ride-123")
                .customer(customer)
                .vehicleCategory(VehicleCategory.BIKE)
                .status(RideStatus.SEARCHING)
                .pickupAddress("MG Road")
                .pickupLatitude(new BigDecimal("12.9716"))
                .pickupLongitude(new BigDecimal("77.5946"))
                .destAddress("Indiranagar")
                .destLatitude(new BigDecimal("12.9785"))
                .destLongitude(new BigDecimal("77.6010"))
                .distanceKm(new BigDecimal("4.5"))
                .durationMinutes(15)
                .estimatedFare(new BigDecimal("85.00"))
                .otpCode("5678")
                .build();

        when(captainRepository.findByUserId("capt-u-1")).thenReturn(Optional.of(captainProfile));
        when(rideRepository.findById("ride-123")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(i -> i.getArgument(0));

        RideDtos.RideDto dto = rideService.captainAcceptRide("capt-u-1", "ride-123");

        assertNotNull(dto);
        assertEquals(RideStatus.ACCEPTED, dto.status());
        assertFalse(captainProfile.isAvailable()); // Captain marked busy
        verify(eventPublisher, times(1)).publishRideUpdate(eq("ride-123"), any());
    }

    @Test
    void testCaptainStartTripValidatesOtpCorrectly() {
        Ride ride = Ride.builder()
                .id("ride-123")
                .customer(customer)
                .captain(captainProfile)
                .vehicleCategory(VehicleCategory.BIKE)
                .status(RideStatus.ARRIVED)
                .otpCode("9876")
                .pickupAddress("MG Road")
                .pickupLatitude(new BigDecimal("12.9716"))
                .pickupLongitude(new BigDecimal("77.5946"))
                .destAddress("Indiranagar")
                .destLatitude(new BigDecimal("12.9785"))
                .destLongitude(new BigDecimal("77.6010"))
                .distanceKm(new BigDecimal("4.5"))
                .durationMinutes(15)
                .estimatedFare(new BigDecimal("85.00"))
                .build();

        when(rideRepository.findById("ride-123")).thenReturn(Optional.of(ride));

        // Wrong OTP should throw BadRequestException
        assertThrows(BadRequestException.class, () ->
                rideService.captainStartTrip("capt-u-1", "ride-123", "0000")
        );

        // Correct OTP should transition to IN_PROGRESS
        when(rideRepository.save(any(Ride.class))).thenAnswer(i -> i.getArgument(0));
        RideDtos.RideDto dto = rideService.captainStartTrip("capt-u-1", "ride-123", "9876");

        assertEquals(RideStatus.IN_PROGRESS, dto.status());
    }

    @Test
    void testCaptainCompletesTripReleasesAvailability() {
        Ride ride = Ride.builder()
                .id("ride-123")
                .customer(customer)
                .captain(captainProfile)
                .vehicleCategory(VehicleCategory.BIKE)
                .status(RideStatus.IN_PROGRESS)
                .otpCode("9876")
                .pickupAddress("MG Road")
                .pickupLatitude(new BigDecimal("12.9716"))
                .pickupLongitude(new BigDecimal("77.5946"))
                .destAddress("Indiranagar")
                .destLatitude(new BigDecimal("12.9785"))
                .destLongitude(new BigDecimal("77.6010"))
                .distanceKm(new BigDecimal("4.5"))
                .durationMinutes(15)
                .estimatedFare(new BigDecimal("85.00"))
                .build();

        captainProfile.setAvailable(false);

        when(rideRepository.findById("ride-123")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(i -> i.getArgument(0));
        when(customerProfileRepository.findByUserId("cust-1")).thenReturn(Optional.empty());

        RideDtos.RideDto dto = rideService.captainCompleteTrip("capt-u-1", "ride-123");

        assertEquals(RideStatus.COMPLETED, dto.status());
        assertTrue(captainProfile.isAvailable()); // Captain freed up
        assertEquals(11, captainProfile.getTotalRides());
        assertEquals(new BigDecimal("1085.00"), captainProfile.getTotalEarnings());
    }

    @Test
    void testCustomerCancelsRide_ReleasesCaptainAndSetsCancelled() {
        captainProfile.setAvailable(false);
        Ride ride = Ride.builder()
                .id("ride-cancel-1")
                .customer(customer)
                .captain(captainProfile)
                .status(RideStatus.ACCEPTED)
                .build();

        when(rideRepository.findById("ride-cancel-1")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(i -> i.getArgument(0));

        RideDtos.RideDto cancelled = rideService.cancelRide("cust-1", "ride-cancel-1", "Changed my mind");

        assertEquals(RideStatus.CANCELLED, cancelled.status());
        assertEquals("Changed my mind", cancelled.cancellationReason());
        assertEquals("CUSTOMER", cancelled.cancelledBy());
        assertTrue(captainProfile.isAvailable()); // Captain freed up
        verify(captainRepository).save(captainProfile);
        verify(eventPublisher).publishRideUpdate(eq("ride-cancel-1"), any());
    }

    @Test
    void testCancelRide_ThrowsForbiddenWhenUserNotParticipant() {
        Ride ride = Ride.builder()
                .id("ride-cancel-2")
                .customer(customer)
                .captain(captainProfile)
                .status(RideStatus.ACCEPTED)
                .build();

        when(rideRepository.findById("ride-cancel-2")).thenReturn(Optional.of(ride));

        assertThrows(ForbiddenException.class, () ->
                rideService.cancelRide("unauthorized-user-999", "ride-cancel-2", "Cancel attempt")
        );
        verify(rideRepository, never()).save(any());
    }

    @Test
    void testCancelRide_ThrowsBadRequestWhenTripInProgress() {
        Ride ride = Ride.builder()
                .id("ride-cancel-3")
                .customer(customer)
                .captain(captainProfile)
                .status(RideStatus.IN_PROGRESS)
                .build();

        when(rideRepository.findById("ride-cancel-3")).thenReturn(Optional.of(ride));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                rideService.cancelRide("cust-1", "ride-cancel-3", "Too slow")
        );
        assertTrue(ex.getMessage().contains("Cannot cancel a trip that is already in progress"));
    }

    @Test
    void testCaptainArriveAtPickup_TransitionsToArrived() {
        Ride ride = Ride.builder()
                .id("ride-arrived-1")
                .customer(customer)
                .captain(captainProfile)
                .status(RideStatus.ACCEPTED)
                .otpCode("4321")
                .build();

        when(rideRepository.findById("ride-arrived-1")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(i -> i.getArgument(0));

        RideDtos.RideDto dto = rideService.captainArriveAtPickup("capt-u-1", "ride-arrived-1");

        assertEquals(RideStatus.ARRIVED, dto.status());
        verify(notificationService).sendNotification(eq("cust-1"), contains("Arrived"), contains("4321"), any());
        verify(eventPublisher).publishRideUpdate(eq("ride-arrived-1"), any());
    }

    @Test
    void testCaptainArriveAtPickup_ThrowsBadRequestWhenInvalidStatus() {
        Ride ride = Ride.builder()
                .id("ride-arrived-2")
                .customer(customer)
                .captain(captainProfile)
                .status(RideStatus.COMPLETED)
                .build();

        when(rideRepository.findById("ride-arrived-2")).thenReturn(Optional.of(ride));

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                rideService.captainArriveAtPickup("capt-u-1", "ride-arrived-2")
        );
        assertTrue(ex.getMessage().contains("Cannot mark arrival for ride in status"));
    }

    @Test
    void testBookRide_ThrowsBadRequestWhenActiveRideAlreadyExists() {
        Ride activeRide = Ride.builder()
                .id("active-ride-1")
                .customer(customer)
                .status(RideStatus.ACCEPTED)
                .build();

        when(rideRepository.findActiveRidesForCustomer("cust-1")).thenReturn(List.of(activeRide));

        RideDtos.BookRideRequest req = new RideDtos.BookRideRequest(
                new BigDecimal("12.9716"), new BigDecimal("77.5946"), "MG Road",
                new BigDecimal("12.9352"), new BigDecimal("77.6245"), "Koramangala",
                VehicleCategory.BIKE, com.velogo.domain.enums.PaymentMethod.CASH, null,
                false, null, null, null, null, false
        );

        BadRequestException ex = assertThrows(BadRequestException.class, () ->
                rideService.bookRide(customer, req)
        );

        assertTrue(ex.getMessage().contains("already have an active ride in progress"));
    }

    @Test
    void testBookRide_ZeroFarePromoKeepsPaymentPendingAndSkipsSubscriptionEvaluation() {
        when(rideRepository.findActiveRidesForCustomer("cust-1")).thenReturn(Collections.emptyList());
        when(routingService.getRoute(any(), any(), any(), any())).thenReturn(
                new RoutingService.RouteInfo(new BigDecimal("2.00"), 8, List.of(), List.of())
        );
        when(fareCalculationService.calculateFare(eq(VehicleCategory.BIKE), any(), anyInt(), eq("FREERIDE")))
                .thenReturn(new FareCalculationService.FareBreakdown(
                        new BigDecimal("25.00"), new BigDecimal("18.00"), new BigDecimal("12.00"),
                        new BigDecimal("5.00"), new BigDecimal("60.00"), new BigDecimal("60.00"),
                        BigDecimal.ZERO, BigDecimal.ZERO, "FREERIDE"
                ));
        when(matchingService.findNearbyCaptains(eq(VehicleCategory.BIKE), any(), any()))
                .thenReturn(Collections.emptyList());
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));

        org.mockito.ArgumentCaptor<Payment> paymentCaptor = org.mockito.ArgumentCaptor.forClass(Payment.class);

        RideDtos.BookRideRequest req = new RideDtos.BookRideRequest(
                new BigDecimal("12.9716"), new BigDecimal("77.5946"), "MG Road",
                new BigDecimal("12.9352"), new BigDecimal("77.6245"), "Koramangala",
                VehicleCategory.BIKE, PaymentMethod.RAZORPAY, "FREERIDE",
                false, null, null, null, null, false
        );

        RideDtos.RideDto dto = rideService.bookRide(customer, req);

        assertEquals(BigDecimal.ZERO, dto.finalFare());
        verify(subscriptionService, never()).evaluateSubscriptionDiscount(any(), any());
        verify(paymentRepository).save(paymentCaptor.capture());
        Payment savedPayment = paymentCaptor.getValue();
        assertEquals(BigDecimal.ZERO, savedPayment.getAmount());
        assertEquals(PaymentStatus.PENDING, savedPayment.getStatus());
        assertEquals(PaymentMethod.RAZORPAY, savedPayment.getMethod());
        assertNull(savedPayment.getRazorpayOrderId());
    }

    @Test
    void testCaptainCompleteTrip_SettlesZeroFarePromoRideWithoutExternalPayment() {
        Ride ride = Ride.builder()
                .id("ride-free-1")
                .customer(customer)
                .captain(captainProfile)
                .vehicleCategory(VehicleCategory.BIKE)
                .status(RideStatus.IN_PROGRESS)
                .estimatedFare(BigDecimal.ZERO)
                .finalFare(BigDecimal.ZERO)
                .couponCode("FREERIDE")
                .distanceKm(new BigDecimal("2.00"))
                .durationMinutes(8)
                .build();
        Payment pending = Payment.builder()
                .id("pay-free-1")
                .ride(ride)
                .customer(customer)
                .amount(BigDecimal.ZERO)
                .method(PaymentMethod.RAZORPAY)
                .status(PaymentStatus.PENDING)
                .build();

        when(rideRepository.findById("ride-free-1")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerProfileRepository.findByUserId("cust-1")).thenReturn(Optional.empty());
        when(paymentRepository.findByRideId("ride-free-1")).thenReturn(Optional.of(pending));

        RideDtos.RideDto completed = rideService.captainCompleteTrip("capt-u-1", "ride-free-1");

        assertEquals(RideStatus.COMPLETED, completed.status());
        assertEquals(BigDecimal.ZERO, completed.finalFare());
        assertEquals(PaymentStatus.SUCCESS, pending.getStatus());
        assertEquals(PaymentMethod.PROMO_FREE, pending.getMethod());
        assertNull(pending.getRazorpayOrderId());
        assertNull(pending.getRazorpaySignature());
        assertEquals("promo_free_ride-free-1", pending.getRazorpayPaymentId());
        assertNotNull(pending.getCompletedAt());
        verify(paymentRepository).save(pending);
    }

    @Test
    void testCaptainCompleteTrip_PositiveCouponRideRemainsPendingPayment() {
        Ride ride = Ride.builder()
                .id("ride-paid-1")
                .customer(customer)
                .captain(captainProfile)
                .vehicleCategory(VehicleCategory.BIKE)
                .status(RideStatus.IN_PROGRESS)
                .estimatedFare(new BigDecimal("60.38"))
                .finalFare(new BigDecimal("60.38"))
                .couponCode("VELO50")
                .distanceKm(new BigDecimal("5.00"))
                .durationMinutes(15)
                .build();
        Payment pending = Payment.builder()
                .id("pay-paid-1")
                .ride(ride)
                .customer(customer)
                .amount(new BigDecimal("60.38"))
                .method(PaymentMethod.RAZORPAY)
                .status(PaymentStatus.PENDING)
                .build();

        when(rideRepository.findById("ride-paid-1")).thenReturn(Optional.of(ride));
        when(rideRepository.save(any(Ride.class))).thenAnswer(inv -> inv.getArgument(0));
        when(customerProfileRepository.findByUserId("cust-1")).thenReturn(Optional.empty());
        when(paymentRepository.findByRideId("ride-paid-1")).thenReturn(Optional.of(pending));

        RideDtos.RideDto completed = rideService.captainCompleteTrip("capt-u-1", "ride-paid-1");

        assertEquals(RideStatus.COMPLETED, completed.status());
        assertEquals(PaymentStatus.PENDING, pending.getStatus());
        assertEquals(PaymentMethod.RAZORPAY, pending.getMethod());
        verify(paymentRepository, never()).save(any());
    }
    }
}
