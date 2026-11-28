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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Test class for {@link AppointmentController}
 */
@WebMvcTest(AppointmentController.class)
@DisabledInNativeImage
@DisabledInAotMode
class AppointmentControllerTests {

	private static final LocalDate TEST_DATE = LocalDate.of(2026, 11, 25);

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AppointmentRepository appointments;

	private AppointmentRow row() {
		return new AppointmentRow(TEST_DATE, LocalTime.of(10, 0), "rabies shot", 1, "George", "Franklin", "6085551023",
				"Leo", "cat", "Dr. James Carter");
	}

	/** An old visit that was booked before time slots existed. */
	private AppointmentRow oldRow() {
		return new AppointmentRow(TEST_DATE, null, "rabies shot", 1, "George", "Franklin", "6085551023", "Leo", "cat",
				null);
	}

	// TC: rows with and without time / doctor are both shown
	@Test
	void testShowAppointmentsWithAndWithoutTime() throws Exception {
		given(this.appointments.findUpcomingAppointments(any(LocalDate.class)))
			.willReturn(List.of(row(), oldRow()));

		this.mockMvc.perform(get("/appointments"))
			.andExpect(status().isOk())
			.andExpect(model().attribute("appointments", List.of(row(), oldRow())))
			.andExpect(view().name("appointments/appointmentList"));
	}

	@Test
	void testShowAllAppointments() throws Exception {
		given(this.appointments.findAllAppointments()).willReturn(List.of(row()));

		this.mockMvc.perform(get("/appointments"))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("appointments"))
			.andExpect(view().name("appointments/appointmentList"));
	}

	@Test
	void testShowAppointmentsWhenEmpty() throws Exception {
		given(this.appointments.findAllAppointments()).willReturn(List.of());

		this.mockMvc.perform(get("/appointments"))
			.andExpect(status().isOk())
			.andExpect(view().name("appointments/appointmentList"));
	}

	@Test
	void testFilterAppointmentsByDate() throws Exception {
		given(this.appointments.findAppointmentsByDate(TEST_DATE)).willReturn(List.of(row()));

		this.mockMvc.perform(get("/appointments").param("date", "2026-11-25"))
			.andExpect(status().isOk())
			.andExpect(model().attribute("selectedDate", TEST_DATE))
			.andExpect(model().attributeExists("appointments"))
			.andExpect(view().name("appointments/appointmentList"));
	}

	@Test
	void testFilterWithEmptyDateShowsAll() throws Exception {
		given(this.appointments.findAllAppointments()).willReturn(List.of(row()));

		this.mockMvc.perform(get("/appointments").param("date", ""))
			.andExpect(status().isOk())
			.andExpect(view().name("appointments/appointmentList"));
	}

}
