package com.example.ops.module.auth.service;

import com.example.ops.module.auth.dto.LoginDTO;
import com.example.ops.module.auth.vo.LoginVO;
import com.example.ops.module.auth.vo.ProfileVO;

public interface AuthService {
    LoginVO login(LoginDTO dto);
    ProfileVO profile();
    void logout();
}
