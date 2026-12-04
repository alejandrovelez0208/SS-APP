package com.webapplication.ss_app.service.interfaz;

import java.util.List;

import org.springframework.data.domain.Page;

import com.webapplication.ss_app.dtos.UserDetailDto;
import com.webapplication.ss_app.dtos.UserDto;
import com.webapplication.ss_app.dtos.enums.Role;
import com.webapplication.ss_app.dtos.request.UserRequest;
import com.webapplication.ss_app.dtos.response.MessageResponse;
import com.webapplication.ss_app.dtos.response.UserOverviewDto;

public interface UserService {

	MessageResponse createUser(UserRequest request);

	List<UserDto> getAllUsers();

	Page<UserDto> getUsersPage(String search, Boolean enabled, Role role, int page, int size);

	UserOverviewDto getUsersOverview();

	UserDetailDto getUserDetail(Long id);

	UserDto updateStatus(Long id, Boolean enabled);
}
