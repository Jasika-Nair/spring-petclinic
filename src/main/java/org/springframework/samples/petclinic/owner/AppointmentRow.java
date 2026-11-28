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

/**
 * One row of the Appointments table: a visit together with its pet and owner.
 *
 * @param date the date of the visit
 * @param time the start time of the visit, or null for visits booked before time slots
 * @param description the reason for the visit
 * @param ownerId the id of the owner (used for the link to the owner page)
 * @param firstName the owner's first name
 * @param lastName the owner's last name
 * @param telephone the owner's telephone number
 * @param petName the name of the pet
 * @param petType the type of the pet (cat, dog, ...), or null if not set
 * @param doctorName the doctor chosen for the visit (for example "Dr. Linda Douglas"), or
 * null
 */
public record AppointmentRow(LocalDate date, LocalTime time, String description, Integer ownerId, String firstName,
		String lastName, String telephone, String petName, String petType, String doctorName) {

}
