package com.eventmgmt.config;

import com.eventmgmt.model.*;
import com.eventmgmt.repository.*;
import com.eventmgmt.service.SettingService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Seeds default settings, demo accounts and sample events on first start. */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository users;
    private final EventRepository events;
    private final TicketRepository tickets;
    private final TicketPurchaseRepository purchases;
    private final RegistrationRepository registrations;
    private final EventMessageRepository messages;
    private final ActivityLogRepository logs;
    private final SettingService settings;
    private final PasswordEncoder encoder;

    public DataInitializer(UserRepository users, EventRepository events, TicketRepository tickets,
                           TicketPurchaseRepository purchases, RegistrationRepository registrations,
                           EventMessageRepository messages, ActivityLogRepository logs,
                           SettingService settings, PasswordEncoder encoder) {
        this.users = users;
        this.events = events;
        this.tickets = tickets;
        this.purchases = purchases;
        this.registrations = registrations;
        this.messages = messages;
        this.logs = logs;
        this.settings = settings;
        this.encoder = encoder;
    }

    @Override
    public void run(String... args) {
        settings.setDefault("site.name", "EventHub");
        settings.setDefault("registration.open", "true");
        settings.setDefault("events.autoApprove", "false");
        settings.setDefault("support.email", "support@eventhub.local");

        if (users.count() > 0) return;

        createUser("Admin", "admin@eventhub.com", "admin123", Role.ADMIN, "Delhi");
        User organizer = createUser("Olivia Organizer", "organizer@eventhub.com", "organizer123", Role.ORGANIZER, "Bengaluru");
        User attendee = createUser("Aarav Attendee", "attendee@eventhub.com", "attendee123", Role.ATTENDEE, "New Delhi");

        Event workshop = createEvent(
                "Java & Spring Boot Workshop",
                "A hands-on one-day workshop building a full-stack web application with Spring Boot, JPA, and Thymeleaf.",
                LocalDateTime.now().plusDays(14).withHour(10).withMinute(0).withSecond(0).withNano(0),
                "Tech Hub Auditorium, Delhi NCR",
                EventStatus.APPROVED,
                organizer);
        Ticket general = createTicket(workshop, "General Admission", new BigDecimal("499.00"), 100, 2);
        createTicket(workshop, "VIP", new BigDecimal("1499.00"), 20, 0);

        Event summit = createEvent(
                "Cloud & AI Developer Summit",
                "Architecture deep-dives, database scaling strategies, and live demos covering microservices and modern UI design.",
                LocalDateTime.now().plusDays(28).withHour(9).withMinute(30).withSecond(0).withNano(0),
                "Convention Center, Bengaluru",
                EventStatus.APPROVED,
                organizer);
        createTicket(summit, "Standard Pass", new BigDecimal("799.00"), 150, 0);

        createEvent(
                "UI/UX & Responsive Design Bootcamp",
                "Interactive workshop on CSS Grid, mobile-first layouts, accessibility, and design tokens.",
                LocalDateTime.now().plusDays(40).withHour(11).withMinute(0).withSecond(0).withNano(0),
                "Innovation Lab, Pune",
                EventStatus.PENDING,
                organizer);

        Registration reg = new Registration();
        reg.setEvent(workshop);
        reg.setAttendee(attendee);
        registrations.save(reg);

        TicketPurchase demoPurchase = new TicketPurchase();
        demoPurchase.setTicket(general);
        demoPurchase.setAttendee(attendee);
        demoPurchase.setQuantity(2);
        demoPurchase.setTotalAmount(new BigDecimal("998.00"));
        demoPurchase.setPaymentMethod("UPI");
        demoPurchase.setReference("TKT-DEMO2026");
        purchases.save(demoPurchase);

        EventMessage welcomeMsg = new EventMessage();
        welcomeMsg.setEvent(workshop);
        welcomeMsg.setSender(organizer);
        welcomeMsg.setContent("Welcome aboard! Please bring your laptop with JDK 17 and Maven installed for the hands-on lab.");
        messages.save(welcomeMsg);

        logs.save(new ActivityLog("Aarav Attendee registered for \"Java & Spring Boot Workshop\""));
        logs.save(new ActivityLog("System initialized sample events and demo accounts"));
    }

    private User createUser(String name, String email, String rawPassword, Role role, String city) {
        User u = new User();
        u.setName(name);
        u.setEmail(email);
        u.setPassword(encoder.encode(rawPassword));
        u.setRole(role);
        u.setCity(city);
        return users.save(u);
    }

    private Event createEvent(String title, String description, LocalDateTime date,
                              String venue, EventStatus status, User organizer) {
        Event e = new Event();
        e.setTitle(title);
        e.setDescription(description);
        e.setEventDate(date);
        e.setVenue(venue);
        e.setStatus(status);
        e.setOrganizer(organizer);
        return events.save(e);
    }

    private Ticket createTicket(Event event, String name, BigDecimal price, int quantity, int sold) {
        Ticket t = new Ticket();
        t.setEvent(event);
        t.setName(name);
        t.setPrice(price);
        t.setQuantity(quantity);
        t.setSold(sold);
        return tickets.save(t);
    }
}
