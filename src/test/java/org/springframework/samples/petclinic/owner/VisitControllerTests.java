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

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledInNativeImage;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.test.context.aot.DisabledInAotMode;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

/**
 * Test class for {@link VisitController}
 *
 * @author Colin But
 * @author Wick Dynex
 */
@WebMvcTest(VisitController.class)
@DisabledInNativeImage
@DisabledInAotMode
class VisitControllerTests {

	private static final int TEST_OWNER_ID = 1;

	private static final int TEST_PET_ID = 1;

	@Autowired
	private MockMvc mockMvc;

	private static final String TEST_DOCTOR = "Dr. Linda Douglas";

	@MockitoBean
	private OwnerRepository owners;

	@MockitoBean
	private VetRepository vets;

	@MockitoBean
	private AppointmentRepository appointments;

	private static final LocalDate TOMORROW = LocalDate.now().plusDays(1);

	@BeforeEach
	void init() {
		Vet vet = new Vet();
		vet.setFirstName("Linda");
		vet.setLastName("Douglas");
		given(this.vets.findAll()).willReturn(List.of(vet));

		Owner owner = new Owner();
		Pet pet = new Pet();
		owner.addPet(pet);
		pet.setId(TEST_PET_ID);
		given(this.owners.findById(TEST_OWNER_ID)).willReturn(Optional.of(owner));
	}

	@Test
	void initNewVisitForm() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormSuccess() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("name", "George")
				.param("doctorName", TEST_DOCTOR)
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("visitTime", "10:00")
				.param("description", "Visit Description"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
	}

	@Test
	void processNewVisitFormHasErrors() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID).param("name",
					"George"))
			.andExpect(model().attributeHasErrors("visit"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenVisitDateIsNotInFuture() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("name", "George")
				.param("date", LocalDate.now().toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrors("visit", "date"))
			.andExpect(model().attributeHasFieldErrorCode("visit", "date", "typeMismatch.visitDate"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenDescriptionIsTooLong() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("name", "George")
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "a".repeat(256)))
			.andExpect(model().attributeHasFieldErrors("visit", "description"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void initNewVisitFormListsDoctors() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("vets"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenDoctorIsMissing() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrors("visit", "doctorName"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void processNewVisitFormHasErrorsWhenDoctorIsUnknown() throws Exception {
		mockMvc
			.perform(post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
				.param("doctorName", "Dr. Nobody")
				.param("date", LocalDate.now().plusDays(1).toString())
				.param("description", "Visit Description"))
			.andExpect(model().attributeHasFieldErrorCode("visit", "doctorName", "doctor.invalid"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
	}

	@Test
	void initNewVisitFormListsTimeSlots() throws Exception {
		mockMvc.perform(get("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID))
			.andExpect(status().isOk())
			.andExpect(model().attributeExists("timeSlots"));
	}

	@Test
	void timeSlotsAreEvery30MinutesFrom0900To1630() {
		List<LocalTime> slots = VisitController.timeSlots();
		assertThat(slots).hasSize(16)
			.startsWith(LocalTime.of(9, 0), LocalTime.of(9, 30))
			.endsWith(LocalTime.of(16, 0), LocalTime.of(16, 30));
	}

	private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder book(String time) {
		var request = post("/owners/{ownerId}/pets/{petId}/visits/new", TEST_OWNER_ID, TEST_PET_ID)
			.param("doctorName", TEST_DOCTOR)
			.param("date", TOMORROW.toString())
			.param("description", "Visit Description");
		if (time != null) {
			request.param("visitTime", time);
		}
		return request;
	}

	@Test
	void processNewVisitFormHasErrorsWhenTimeIsMissing() throws Exception {
		mockMvc.perform(book(null))
			.andExpect(model().attributeHasFieldErrorCode("visit", "visitTime", "required"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
		verify(this.owners, never()).save(any(Owner.class));
	}

	@ParameterizedTest
	@ValueSource(strings = { "08:00", "08:30", "09:15", "16:45", "17:00" })
	void processNewVisitFormHasErrorsWhenTimeIsNotASlot(String time) throws Exception {
		mockMvc.perform(book(time))
			.andExpect(model().attributeHasFieldErrorCode("visit", "visitTime", "typeMismatch.visitTime"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
		verify(this.owners, never()).save(any(Owner.class));
	}

	@Test
	void processNewVisitFormHasErrorsWhenDoctorIsAlreadyBooked() throws Exception {
		given(this.appointments.countDoctorBookings(TEST_DOCTOR, TOMORROW, LocalTime.of(10, 0))).willReturn(1L);

		mockMvc.perform(book("10:00"))
			.andExpect(model().attributeHasFieldErrorCode("visit", "visitTime", "doctorSlotTaken"))
			.andExpect(status().isOk())
			.andExpect(view().name("pets/createOrUpdateVisitForm"));
		verify(this.owners, never()).save(any(Owner.class));
	}

	@Test
	void processNewVisitFormAcceptsAnotherSlotOfTheSameDoctor() throws Exception {
		given(this.appointments.countDoctorBookings(TEST_DOCTOR, TOMORROW, LocalTime.of(10, 0))).willReturn(1L);

		mockMvc.perform(book("10:30"))
			.andExpect(status().is3xxRedirection())
			.andExpect(view().name("redirect:/owners/{ownerId}"));
		verify(this.owners).save(any(Owner.class));
	}

}
