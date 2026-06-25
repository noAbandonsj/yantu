package com.yantu.service;

import com.yantu.dto.LoginUserDTO;

public interface AuthService {

    LoginUserDTO register(String username, String password, String nickname, String email);

    LoginUserDTO login(String username, String password);
}
