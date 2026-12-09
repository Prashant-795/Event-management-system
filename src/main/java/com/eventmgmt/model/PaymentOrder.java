package com.eventmgmt.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity tracking a server-side payment order (Razorpay Checkout or Direct UPI)
 * while ticket inventory is temporarily reserved awaiting payment verification.
 * <p>
 * Typical statuses: {@code PENDING}, {@code UPI_AWAITING_PAYMENT}, {@code UPI_REVIEW},
 * {@code PAID}, {@code REJECTED}, and {@code EXPIRED}.
 */
@Entity
@Table(name = "payment_orders")
public class PaymentOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String razorpayOrderId;

    @ManyToOne(optional = false)
    private Ticket ticket;

    @ManyToOne(optional = false)
    private User attendee;

    @Column(nullable = false)
    private int quantity;

    /** Server-computed order total in paise to prevent client-side amount tampering. */
    @Column(nullable = false)
    private long amountPaise;

    @Column(nullable = false, length = 20)
    private String status = "PENDING";

    @Column(length = 100)
    private String razorpayPaymentId;

    @Column(length = 40)
    private String paymentMethod = "RAZORPAY";

    @Column(length = 80, unique = true)
    private String upiTransactionId;

    @Column(length = 100)
    private String ticketReference;

    @Column(nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime completedAt;

    public PaymentOrder() {}

    public Long getId() { return id; }
    public String getRazorpayOrderId() { return razorpayOrderId; }
    public void setRazorpayOrderId(String razorpayOrderId) { this.razorpayOrderId = razorpayOrderId; }
    public Ticket getTicket() { return ticket; }
    public void setTicket(Ticket ticket) { this.ticket = ticket; }
    public User getAttendee() { return attendee; }
    public void setAttendee(User attendee) { this.attendee = attendee; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public long getAmountPaise() { return amountPaise; }
    public void setAmountPaise(long amountPaise) { this.amountPaise = amountPaise; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getRazorpayPaymentId() { return razorpayPaymentId; }
    public void setRazorpayPaymentId(String razorpayPaymentId) { this.razorpayPaymentId = razorpayPaymentId; }
    public String getPaymentMethod() { return paymentMethod; }
    public void setPaymentMethod(String paymentMethod) { this.paymentMethod = paymentMethod; }
    public String getUpiTransactionId() { return upiTransactionId; }
    public void setUpiTransactionId(String upiTransactionId) { this.upiTransactionId = upiTransactionId; }
    public String getTicketReference() { return ticketReference; }
    public void setTicketReference(String ticketReference) { this.ticketReference = ticketReference; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
