package com.eventsphere.dao;

import com.eventsphere.model.Booking;
import com.eventsphere.model.Event;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class BookingDAOTest {

    @Test
    void rejectsInvalidBookingInputsBeforeTouchingDatabase() throws Exception {
        AtomicBoolean connected = new AtomicBoolean(false);
        BookingDAO dao = new BookingDAO(() -> {
            connected.set(true);
            throw new AssertionError("Should not open DB connection on invalid input");
        });

        Event pastEvent = validEvent();
        pastEvent.setEventDate(LocalDate.now().minusDays(1));
        assertFalse(dao.createPendingBooking(pastEvent, validBooking()));
        assertFalse(connected.get());

        Event badWindow = validEvent();
        badWindow.setStartTime(LocalTime.of(14, 0));
        badWindow.setEndTime(LocalTime.of(12, 0));
        assertFalse(dao.createPendingBooking(badWindow, validBooking()));
        assertFalse(connected.get());
    }

    @Test
    void rollsBackWhenVenueHasTimeConflict() throws Exception {
        List<String> txEvents = new ArrayList<>();
        Connection conn = fakeConnection(txEvents, true, true);
        BookingDAO dao = new BookingDAO(() -> conn);

        boolean created = dao.createPendingBooking(validEvent(), validBooking());

        assertFalse(created);
        assertTrue(txEvents.contains("rollback"), "Conflict must roll back transaction");
        assertFalse(txEvents.contains("commit"));
    }

    @Test
    void rollsBackWhenPromoIsExhaustedInsideTransaction() throws Exception {
        List<String> txEvents = new ArrayList<>();
        Connection conn = fakeConnection(txEvents, false, false);
        BookingDAO dao = new BookingDAO(() -> conn);

        Booking booking = validBooking();
        booking.setPromoId(42);
        booking.setDiscountAmount(new BigDecimal("100.00"));

        boolean created = dao.createPendingBooking(validEvent(), booking);

        assertFalse(created, "Exhausted promo must fail booking creation");
        assertTrue(txEvents.contains("rollback"), "Exhausted promo must roll back transaction");
        assertFalse(txEvents.contains("commit"));
    }

    @Test
    void commitsWhenSlotIsFreeAndPromoRedeemsAtomically() throws Exception {
        List<String> txEvents = new ArrayList<>();
        Connection conn = fakeConnection(txEvents, false, true);
        BookingDAO dao = new BookingDAO(() -> conn);

        Booking booking = validBooking();
        booking.setPromoId(42);
        booking.setDiscountAmount(new BigDecimal("100.00"));

        boolean created = dao.createPendingBooking(validEvent(), booking);

        assertTrue(created);
        assertTrue(txEvents.contains("commit"));
        assertFalse(txEvents.contains("rollback"));
    }

    private static Event validEvent() {
        Event event = new Event();
        event.setName("Annual Gala");
        event.setEventType("Corporate");
        event.setEventDate(LocalDate.now().plusDays(10));
        event.setStartTime(LocalTime.of(10, 0));
        event.setEndTime(LocalTime.of(12, 0));
        event.setExpectedGuests(50);
        return event;
    }

    private static Booking validBooking() {
        Booking booking = new Booking();
        booking.setVenueId(1);
        booking.setCustomerId(7);
        return booking;
    }

    private static Connection fakeConnection(List<String> txEvents, boolean hasConflict, boolean promoAvailable) {
        return (Connection) Proxy.newProxyInstance(
                Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "setAutoCommit", "close" -> null;
                    case "commit" -> {
                        txEvents.add("commit");
                        yield null;
                    }
                    case "rollback" -> {
                        txEvents.add("rollback");
                        yield null;
                    }
                    case "prepareStatement" -> fakeStatement((String) args[0], hasConflict, promoAvailable);
                    default -> null;
                });
    }

    private static PreparedStatement fakeStatement(String sql, boolean hasConflict, boolean promoAvailable) {
        return (PreparedStatement) Proxy.newProxyInstance(
                PreparedStatement.class.getClassLoader(),
                new Class<?>[]{PreparedStatement.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "close", "setInt", "setString", "setDate", "setTime", "setBigDecimal", "setNull" -> null;
                    case "executeQuery" -> fakeResultSet(sql, hasConflict);
                    case "executeUpdate" -> {
                        if (sql.startsWith("UPDATE promocodes")) {
                            yield promoAvailable ? 1 : 0;
                        }
                        yield 1;
                    }
                    case "getGeneratedKeys" -> fakeGeneratedKeyResultSet();
                    default -> null;
                });
    }

    private static ResultSet fakeResultSet(String sql, boolean hasConflict) {
        final int[] row = {0};
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> {
                    if ("close".equals(method.getName())) {
                        return null;
                    }
                    if ("next".equals(method.getName())) {
                        if (sql.contains("FROM venues")) {
                            return row[0]++ == 0;
                        }
                        if (sql.contains("FROM venue_blackouts")) {
                            return false;
                        }
                        if (sql.contains("COUNT(*)")) {
                            return row[0]++ == 0;
                        }
                        return row[0]++ == 0;
                    }
                    if ("getInt".equals(method.getName())) {
                        String col = (String) args[0];
                        return switch (col) {
                            case "id" -> 1;
                            case "max_capacity" -> 200;
                            case "created_by" -> 1;
                            case "next_number" -> 1;
                            default -> hasConflict ? 1 : 0;
                        };
                    }
                    if ("getBoolean".equals(method.getName())) {
                        return true;
                    }
                    if ("getBigDecimal".equals(method.getName())) {
                        return new BigDecimal("500.00");
                    }
                    if ("getString".equals(method.getName())) {
                        return "Grand Hall";
                    }
                    return null;
                });
    }

    private static ResultSet fakeGeneratedKeyResultSet() {
        final int[] row = {0};
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class<?>[]{ResultSet.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "next" -> row[0]++ == 0;
                    case "getInt" -> 101;
                    case "close" -> null;
                    default -> null;
                });
    }
}
