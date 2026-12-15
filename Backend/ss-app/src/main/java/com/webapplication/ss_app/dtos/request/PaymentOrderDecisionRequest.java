package com.webapplication.ss_app.dtos.request;

import java.io.Serializable;

import lombok.Data;

@Data
public class PaymentOrderDecisionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private boolean approved;

	private String note;
}
