package com.eventmgmt.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * JPA entity linking an attendee {@link User} to an {@link Event} with a database
 * unique constraint preventing duplicate registrations for the same attendee and event.
 */
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "attendee_id"}))
public class Registration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    private Event event;

    @ManyToOne(optional = false)
    private User attendee;

    private LocalDateTime createdAt = LocalDateTime.now();

    public Registration() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Event getEvent() { return event; }
    public void setEvent(Event event) { this.event = event; }
    public User getAttendee() { return attendee; }
    public void setAttendee(User attendee) { this.attendee = attendee; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

}
