package com.eventmgmt;

import com.eventmgmt.dto.EventForm;
import com.eventmgmt.model.*;
import com.eventmgmt.repository.*;
import com.eventmgmt.service.EventService;
import com.eventmgmt.service.SettingService;
import com.eventmgmt.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests verifying event lifecycle, ownership guards, ticket tier validation,
 * attendee registration, and organizer messaging against an in-memory H2 database.
 */
@SpringBootTest
@Transactional
class EventServiceTest {

    @Autowired private EventService eventService;
    @Autowired private UserService userService;
    @Autowired private SettingService settings;
    @Autowired private TicketRepository tickets;
    @Autowired private RegistrationRepository registrations;
    @Autowired private EventMessageRepository messages;

    private User organizer;
    private User otherOrganizer;
    private User attendee;

    @BeforeEach
    void setUp() {
        organizer = userService.create("Org One", "org1-" + System.nanoTime() + "@test.local", "secret123", Role.ORGANIZER);
        otherOrganizer = userService.create("Org Two", "org2-" + System.nanoTime() + "@test.local", "secret123", Role.ORGANIZER);
        attendee = userService.create("Att One", "att1-" + System.nanoTime() + "@test.local", "secret123", Role.ATTENDEE);
    }

    private EventForm sampleForm(String title) {
        EventForm form = new EventForm();
        form.setTitle(title);
        form.setDescription("Hands-on technical session covering Spring Boot and JPA.");
        form.setEventDate(LocalDateTime.now().plusDays(10));
        form.setVenue("Main Auditorium");
        return form;
    }

    @Test
    void createRespectsAutoApproveSetting() {
        settings.set("events.autoApprove", "false");
        Event pending = eventService.create(sampleForm("Pending Conf"), organizer);
        assertEquals(EventStatus.PENDING, pending.getStatus());

        settings.set("events.autoApprove", "true");
        Event approved = eventService.create(sampleForm("Instant Conf"), organizer);
        assertEquals(EventStatus.APPROVED, approved.getStatus());
    }

    @Test
    void getOwnedBlocksNonOwnerOrganizer() {
        Event event = eventService.create(sampleForm("Owned Event"), organizer);
        assertThrows(IllegalArgumentException.class, () -> eventService.getOwned(event.getId(), otherOrganizer));
    }

    @Test
    void ticketCreationValidatesInputsAndPreventsDeletingReservedTicket() {
        Event event = eventService.create(sampleForm("Ticketed Event"), organizer);
        assertThrows(IllegalArgumentException.class,
                () -> eventService.addTicket(event.getId(), organizer, "Bad Price", BigDecimal.ZERO, 10));

        eventService.addTicket(event.getId(), organizer, "Standard", new BigDecimal("250.00"), 50);
        Ticket saved = tickets.findByEventOrderByPriceAsc(event).get(0);
        assertEquals(50, saved.getAvailable());

        saved.setReserved(2);
        tickets.save(saved);
        assertThrows(IllegalArgumentException.class, () -> eventService.deleteTicket(saved.getId(), organizer));
    }

    @Test
    void registerAndBroadcastMessageWorkflow() {
        settings.set("events.autoApprove", "false");
        Event event = eventService.create(sampleForm("Community Meetup"), organizer);
        assertThrows(IllegalArgumentException.class, () -> eventService.register(event.getId(), attendee));

        eventService.setStatus(event.getId(), EventStatus.APPROVED);
        eventService.register(event.getId(), attendee);
        assertTrue(registrations.existsByEventAndAttendee(event, attendee));
        assertThrows(IllegalArgumentException.class, () -> eventService.register(event.getId(), attendee));

        eventService.sendMessage(event.getId(), organizer, "Doors open at 9:30 AM.");
        assertEquals(1, messages.findByEventOrderByCreatedAtDesc(event).size());

        eventService.unregister(event.getId(), attendee);
        assertFalse(registrations.existsByEventAndAttendee(event, attendee));
    }
}
