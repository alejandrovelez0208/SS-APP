package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import lombok.Data;

@Data
public class DiditSessionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	/**
	 * Si se envía, la sesión verifica a la persona del perfil. Si no, verifica al
	 * responsable de la cuenta.
	 */
	private Long profileId;
}
