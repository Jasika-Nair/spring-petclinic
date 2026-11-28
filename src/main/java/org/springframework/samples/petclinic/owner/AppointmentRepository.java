/*
 * Copyright 2012-2025 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.springframework.samples.petclinic.owner;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-only repository that lists visits together with their pet and owner.
 */
public interface AppointmentRepository extends Repository<Owner, Integer> {

	/**
	 * Retrieve all visits with their pet and owner details, earliest date first.
	 * @return a list of {@link AppointmentRow}s (empty if there are no visits)
	 */
	@Query("""
			SELECT new org.springframework.samples.petclinic.owner.AppointmentRow(
				v.date, v.visitTime, v.description, o.id, o.firstName, o.lastName, o.telephone, p.name, t.name,
				v.doctorName)
			FROM Owner o
			JOIN o.pets p
			JOIN p.visits v
			LEFT JOIN p.type t
			ORDER BY v.date, v.visitTime, o.lastName, p.name
			""")
	List<AppointmentRow> findAllAppointments();

	/**
	 * Retrieve upcoming visits (today and future dates) with their pet and owner details.
	 */
	@Query("""
			SELECT new org.springframework.samples.petclinic.owner.AppointmentRow(
				v.date, v.visitTime, v.description, o.id, o.firstName, o.lastName, o.telephone, p.name, t.name,
				v.doctorName)
			FROM Owner o
			JOIN o.pets p
			JOIN p.visits v
			LEFT JOIN p.type t
			WHERE v.date >= :today
			ORDER BY v.date ASC, v.visitTime ASC, o.lastName, p.name
			""")
	List<AppointmentRow> findUpcomingAppointments(@Param("today") LocalDate today);

	/**
	 * Retrieve past visits (before today) with their pet and owner details.
	 */
	@Query("""
			SELECT new org.springframework.samples.petclinic.owner.AppointmentRow(
				v.date, v.visitTime, v.description, o.id, o.firstName, o.lastName, o.telephone, p.name, t.name,
				v.doctorName)
			FROM Owner o
			JOIN o.pets p
			JOIN p.visits v
			LEFT JOIN p.type t
			WHERE v.date < :today
			ORDER BY v.date DESC, v.visitTime DESC, o.lastName, p.name
			""")
	List<AppointmentRow> findPastAppointments(@Param("today") LocalDate today);

	/**
	 * Retrieve the visits on one given date, with their pet and owner details.
	 * @param date the date to filter by
	 * @return a list of {@link AppointmentRow}s (empty if none on that date)
	 */
	@Query("""
			SELECT new org.springframework.samples.petclinic.owner.AppointmentRow(
				v.date, v.visitTime, v.description, o.id, o.firstName, o.lastName, o.telephone, p.name, t.name,
				v.doctorName)
			FROM Owner o
			JOIN o.pets p
			JOIN p.visits v
			LEFT JOIN p.type t
			WHERE v.date = :date
			ORDER BY v.visitTime, o.lastName, p.name
			""")
	List<AppointmentRow> findAppointmentsByDate(@Param("date") LocalDate date);

	/**
	 * Count the visits that a doctor already has at a given date and time. Used to block
	 * double booking.
	 * @param doctorName the doctor's name as stored on the visit (for example "Dr. Linda
	 * Douglas")
	 * @param date the date of the new visit
	 * @param visitTime the start time of the new visit
	 * @return the number of existing visits (0 means the slot is free)
	 */
	@Transactional(readOnly = true)
	@Query("""
			SELECT COUNT(v) FROM Visit v
			WHERE v.doctorName = :doctorName AND v.date = :date AND v.visitTime = :visitTime
			""")
	long countDoctorBookings(@Param("doctorName") String doctorName, @Param("date") LocalDate date,
			@Param("visitTime") LocalTime visitTime);

}
