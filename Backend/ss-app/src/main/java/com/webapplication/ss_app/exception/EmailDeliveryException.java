package com.webapplication.ss_app.exception;

/**
 * El correo no pudo entregarse al proveedor SMTP. Se diferencia de
 * EmailNotVerifiedException para no devolver un 403 de "email no verificado"
 * cuando el problema es de infraestructura.
 */
public class EmailDeliveryException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public EmailDeliveryException(String message, Throwable cause) {
		super(message, cause);
	}
}
