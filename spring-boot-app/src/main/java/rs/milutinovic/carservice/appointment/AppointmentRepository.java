package rs.milutinovic.carservice.appointment;

import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    boolean existsByBayIdAndAppointmentDateAndTimeSlotAndStatusNot(
            Long bayId, LocalDate appointmentDate, String timeSlot, AppointmentStatus status);

    boolean existsByMechanicIdAndAppointmentDateAndTimeSlotAndStatusNot(
            Long mechanicId, LocalDate appointmentDate, String timeSlot, AppointmentStatus status);

    List<Appointment> findByAppointmentDateAndStatusNot(LocalDate appointmentDate, AppointmentStatus status);

    List<Appointment> findByAppointmentDateBetweenAndReminderSentFalseAndStatusNot(
            LocalDate start, LocalDate end, AppointmentStatus status);

    List<Appointment> findAllByOrderByAppointmentDateAscTimeSlotAsc();
}