package com.eventmgmt;

import com.eventmgmt.dto.EventForm;
import com.eventmgmt.model.*;
import com.eventmgmt.repository.*;
import com.eventmgmt.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.TestPropertySource;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

/**
 * Integration tests covering direct-UPI ticket reservation & manual approval/rejection,
 * Razorpay order verification with mocked gateway responses, and inventory release.
 */
@SpringBootTest
@Transactional
@TestPropertySource(properties = {
        "razorpay.key-id=rzp_test_unit",
        "razorpay.key-secret=unit_test_secret",
        "razorpay.route-enabled=true"
})
class PaymentServiceTest {

    @Autowired private PaymentService paymentService;
    @Autowired private EventService eventService;
    @Autowired private UserService userService;
    @Autowired private TicketRepository tickets;
    @Autowired private PaymentOrderRepository orders;
    @Autowired private RegistrationRepository registrations;

    @MockBean private RazorpayGateway gateway;

    private User organizer;
    private User attendee;
    private Ticket ticket;

    @BeforeEach
    void setUp() {
        doNothing().when(gateway).requireConfigured();
        organizer = userService.create("Pay Org", "payorg-" + System.nanoTime() + "@test.local", "secret123", Role.ORGANIZER);
        organizer.setUpiId("organizer@upi");
        organizer.setRazorpayRouteAccountId("acc_test12345");
        organizer.setRazorpayRouteApproved(true);
        userService.save(organizer);

        attendee = userService.create("Pay Att", "payatt-" + System.nanoTime() + "@test.local", "secret123", Role.ATTENDEE);

        EventForm form = new EventForm();
        form.setTitle("Paid Summit");
        form.setDescription("Full-day paid conference.");
        form.setEventDate(LocalDateTime.now().plusDays(7));
        form.setVenue("Expo Center");
        Event event = eventService.create(form, organizer);
        eventService.setStatus(event.getId(), EventStatus.APPROVED);
        eventService.addTicket(event.getId(), organizer, "Pass", new BigDecimal("500.00"), 10);
        ticket = tickets.findByEventOrderByPriceAsc(event).get(0);
    }

    @Test
    void directUpiApproveFlowIssuesTicketAndAutoRegistersAttendee() {
        PaymentOrder order = paymentService.createDirectUpiOrder(ticket.getId(), attendee, 2);
        assertEquals("UPI_AWAITING_PAYMENT", order.getStatus());
        assertEquals(8, tickets.findById(ticket.getId()).orElseThrow().getAvailable());

        String utr = "UTR" + System.nanoTime();
        paymentService.submitDirectUpiReference(order.getId(), attendee, utr);
        assertEquals("UPI_REVIEW", orders.findById(order.getId()).orElseThrow().getStatus());

        TicketPurchase purchase = paymentService.approveDirectUpiPayment(order.getId(), organizer);
        assertTrue(purchase.getReference().startsWith("TKT-"));
        assertEquals(new BigDecimal("1000.00"), purchase.getTotalAmount());

        Ticket refreshed = tickets.findById(ticket.getId()).orElseThrow();
        assertEquals(2, refreshed.getSold());
        assertEquals(0, refreshed.getReserved());
        assertEquals(8, refreshed.getAvailable());
        assertTrue(registrations.existsByEventAndAttendee(ticket.getEvent(), attendee));
    }

    @Test
    void directUpiRejectFlowReleasesReservedInventory() {
        PaymentOrder order = paymentService.createDirectUpiOrder(ticket.getId(), attendee, 3);
        paymentService.submitDirectUpiReference(order.getId(), attendee, "REJ" + System.nanoTime());

        paymentService.rejectDirectUpiPayment(order.getId(), organizer);
        assertEquals("REJECTED", orders.findById(order.getId()).orElseThrow().getStatus());
        Ticket refreshed = tickets.findById(ticket.getId()).orElseThrow();
        assertEquals(0, refreshed.getReserved());
        assertEquals(10, refreshed.getAvailable());
    }

    @Test
    void razorpayCreateAndVerifyFlowCompletesCapturedOrder() throws Exception {
        String rzpOrderId = "order_unit_" + System.nanoTime();
        String rzpPaymentId = "pay_unit_" + System.nanoTime();
        when(gateway.createOrder(anyMap())).thenReturn(Map.of("id", rzpOrderId));
        when(gateway.fetchPayment(rzpPaymentId)).thenReturn(Map.of(
                "id", rzpPaymentId,
                "order_id", rzpOrderId,
                "status", "captured",
                "amount", 50000L,
                "currency", "INR",
                "method", "upi"
        ));

        PaymentOrder order = paymentService.createOrder(ticket.getId(), attendee, 1);
        assertEquals("PENDING", order.getStatus());

        String sig = hmacHex(rzpOrderId + "|" + rzpPaymentId, "unit_test_secret");
        TicketPurchase purchase = paymentService.verifyAndComplete(rzpOrderId, rzpPaymentId, sig, attendee);
        assertEquals("UPI", purchase.getPaymentMethod());
        assertEquals("PAID", orders.findById(order.getId()).orElseThrow().getStatus());
        assertEquals(1, tickets.findById(ticket.getId()).orElseThrow().getSold());
    }

    private String hmacHex(String payload, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }
}
