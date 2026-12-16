package com.webapplication.ss_app.util;

import java.time.LocalDate;
import java.time.Period;

import com.webapplication.ss_app.exception.BusinessRuleException;

/**
 * RF-39: la edad publica siempre se calcula desde la fecha de nacimiento
 * privada; nunca se acepta una edad editada manualmente.
 */
public final class AgeCalculator {

	public static final int MIN_AGE = 18;

	private AgeCalculator() {
	}

	public static Integer age(LocalDate birthDate) {
		if (birthDate == null) {
			return null;
		}
		return Period.between(birthDate, LocalDate.now()).getYears();
	}

	public static boolean isAdult(LocalDate birthDate) {
		Integer age = age(birthDate);
		return age != null && age >= MIN_AGE;
	}

	public static void validateAdult(LocalDate birthDate) {
		if (birthDate == null) {
			throw new BusinessRuleException("La fecha de nacimiento es obligatoria");
		}
		if (birthDate.isAfter(LocalDate.now())) {
			throw new BusinessRuleException("La fecha de nacimiento no puede estar en el futuro");
		}
		if (!isAdult(birthDate)) {
			throw new BusinessRuleException("Debes ser mayor de edad (18+)");
		}
	}
}
