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
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
class AppointmentController {

	private final AppointmentRepository appointments;

	AppointmentController(AppointmentRepository appointments) {
		this.appointments = appointments;
	}

	@GetMapping("/appointments")
	public String listAppointments(@RequestParam(name = "date",
			required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date, Model model) {
		List<AppointmentRow> rows = (date != null) ? appointments.findAppointmentsByDate(date)
				: appointments.findAllAppointments();
		model.addAttribute("appointments", rows);
		model.addAttribute("selectedDate", date);
		return "appointments/appointmentList";
	}

}