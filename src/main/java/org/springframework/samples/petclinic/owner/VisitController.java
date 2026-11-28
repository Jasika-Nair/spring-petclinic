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
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.samples.petclinic.vet.Vet;
import org.springframework.samples.petclinic.vet.VetRepository;
import org.springframework.stereotype.Controller;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;

import jakarta.validation.Valid;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * @author Juergen Hoeller
 * @author Ken Krebs
 * @author Arjen Poutsma
 * @author Michael Isvy
 * @author Dave Syer
 * @author Wick Dynex
 */
@Controller
class VisitController {

	/** Start time of the first 30-minute slot of the day. */
	static final LocalTime FIRST_SLOT = LocalTime.of(9, 0);

	/** Start time of the last slot of the day (it ends at 17:00). */
	static final LocalTime LAST_SLOT = LocalTime.of(16, 30);

	static final int SLOT_MINUTES = 30;

	private final OwnerRepository owners;

	private final VetRepository vets;

	private final AppointmentRepository appointments;

	public VisitController(OwnerRepository owners, VetRepository vets, AppointmentRepository appointments) {
		this.owners = owners;
		this.vets = vets;
		this.appointments = appointments;
	}

	/**
	 * All bookable start times: 09:00, 09:30 ... 16:30.
	 */
	static List<LocalTime> timeSlots() {
		List<LocalTime> slots = new ArrayList<>();
		for (LocalTime slot = FIRST_SLOT; !slot.isAfter(LAST_SLOT); slot = slot.plusMinutes(SLOT_MINUTES)) {
			slots.add(slot);
		}
		return slots;
	}

	/**
	 * The name stored on a visit for a given vet. The booking template builds the very
	 * same string for each dropdown option value, so keep both in sync.
	 */
	private static String doctorName(Vet vet) {
		return "Dr. " + vet.getFirstName() + " " + vet.getLastName();
	}

	@InitBinder
	public void setAllowedFields(WebDataBinder dataBinder) {
		dataBinder.setDisallowedFields("id", "*.id");
	}

	/**
	 * Called before each and every @RequestMapping annotated method. 2 goals: - Make sure
	 * we always have fresh data - Since we do not use the session scope, make sure that
	 * Pet object always has an id (Even though id is not part of the form fields)
	 * @param petId
	 * @return Pet
	 */
	@ModelAttribute("visit")
	public Visit loadPetWithVisit(@PathVariable("ownerId") int ownerId, @PathVariable("petId") int petId,
			Map<String, Object> model) {
		Optional<Owner> optionalOwner = owners.findById(ownerId);
		Owner owner = optionalOwner.orElseThrow(() -> new IllegalArgumentException(
				"Owner not found with id: " + ownerId + ". Please ensure the ID is correct "));

		Pet pet = owner.getPet(petId);
		if (pet == null) {
			throw new IllegalArgumentException(
					"Pet with id " + petId + " not found for owner with id " + ownerId + ".");
		}
		model.put("pet", pet);
		model.put("owner", owner);

		Visit visit = new Visit();
		pet.addVisit(visit);
		return visit;
	}

	/**
	 * Veterinarians offered in the "Select Specialist Doctor" dropdown. Also re-added to
	 * the model when the form is redisplayed after a validation error.
	 */
	@ModelAttribute("vets")
	public List<Vet> populateVets() {
		return this.vets.findAll()
			.stream()
			.sorted(Comparator.comparing(Vet::getLastName, Comparator.nullsLast(String::compareToIgnoreCase))
				.thenComparing(Vet::getFirstName, Comparator.nullsLast(String::compareToIgnoreCase)))
			.toList();
	}

	@ModelAttribute("timeSlots")
	public List<LocalTime> populateTimeSlots() {
		return timeSlots();
	}

	@ModelAttribute("minVisitDate")
	public LocalDate minVisitDate() {
		return LocalDate.now().plusDays(1);
	}

	// Spring MVC calls method loadPetWithVisit(...) before initNewVisitForm is
	// called
	@GetMapping("/owners/{ownerId}/pets/{petId}/visits/new")
	public String initNewVisitForm() {
		return "pets/createOrUpdateVisitForm";
	}

	// Spring MVC calls method loadPetWithVisit(...) before processNewVisitForm is
	// called
	@PostMapping("/owners/{ownerId}/pets/{petId}/visits/new")
	public String processNewVisitForm(@ModelAttribute Owner owner, @PathVariable int petId, @Valid Visit visit,
			BindingResult result, RedirectAttributes redirectAttributes) {
		if (visit.getDate() != null && !visit.getDate().isAfter(LocalDate.now())) {
			result.rejectValue("date", "typeMismatch.visitDate");
		}

		String doctor = visit.getDoctorName();
		if (doctor == null || doctor.isBlank()) {
			result.rejectValue("doctorName", "required", "is required");
		}
		else if (populateVets().stream().noneMatch(vet -> doctorName(vet).equals(doctor))) {
			result.rejectValue("doctorName", "doctor.invalid", "unknown doctor");
		}

		if (visit.getVisitTime() == null) {
			if (!result.hasFieldErrors("visitTime")) {
				result.rejectValue("visitTime", "required", "is required");
			}
		}
		else if (!timeSlots().contains(visit.getVisitTime())) {
			result.rejectValue("visitTime", "typeMismatch.visitTime", "choose a time slot");
		}

		if (isDoctorSlotTaken(visit, result)) {
			result.rejectValue("visitTime", "doctorSlotTaken", "this doctor is already booked at that time");
		}

		if (result.hasErrors()) {
			return "pets/createOrUpdateVisitForm";
		}

		owner.addVisit(petId, visit);
		this.owners.save(owner);
		redirectAttributes.addFlashAttribute("message", "Your visit has been booked");
		return "redirect:/owners/{ownerId}";
	}

	/**
	 * True if the chosen doctor already has a visit at the chosen date and time. Only
	 * checked when date, doctor and time are all valid, otherwise there is nothing to
	 * compare.
	 */
	private boolean isDoctorSlotTaken(Visit visit, BindingResult result) {
		if (visit.getDate() == null || result.hasFieldErrors("date") || result.hasFieldErrors("doctorName")
				|| result.hasFieldErrors("visitTime")) {
			return false;
		}
		return this.appointments.countDoctorBookings(visit.getDoctorName(), visit.getDate(),
				visit.getVisitTime()) > 0;
	}

}
