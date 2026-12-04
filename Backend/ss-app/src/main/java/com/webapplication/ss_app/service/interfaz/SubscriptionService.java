package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import com.webapplication.ss_app.dtos.response.PlanDto;
import com.webapplication.ss_app.dtos.response.SubscriptionDto;
import com.webapplication.ss_app.entity.Account;

public interface SubscriptionService {

	List<PlanDto> getPlans();

	SubscriptionDto getMySubscription(String email);

	int maxProfilesFor(Account account);

	SubscriptionDto getForAccount(Account account);
}
