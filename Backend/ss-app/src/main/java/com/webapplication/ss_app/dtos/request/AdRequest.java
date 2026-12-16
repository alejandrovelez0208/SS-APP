package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

import com.webapplication.ss_app.dtos.enums.Orientation;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class AdRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private Long profileId;

	@Size(max = 70, message = "El título no puede superar 70 caracteres")
	private String title;

	private String city;
	private String zoneSlug;

	@Size(max = 200, message = "El resumen no puede superar 200 caracteres")
	private String summary;

	@Size(max = 2000, message = "La descripción no puede superar 2000 caracteres")
	private String description;

	@DecimalMin(value = "0", message = "La tarifa no puede ser negativa")
	private BigDecimal priceFrom;

	private String currency;
	private Boolean availableAllDay;
	private LocalTime scheduleFrom;
	private LocalTime scheduleTo;
	private Long coverPhotoId;
	private List<Long> photoIds;
	private Set<Long> serviceIds;
	private Set<Long> modalityIds;

	// RF-38: atributos de la persona copiados al anuncio y editables por anuncio.
	private String hairColor;
	private Integer heightCm;
	private Integer weightKg;
	private Orientation orientation;
	private Integer bustCm;
	private Integer waistCm;
	private Integer hipsCm;

	/** RF-38: copia explicitamente los datos fisicos del perfil al anuncio. */
	private Boolean refreshFromProfile;
}
