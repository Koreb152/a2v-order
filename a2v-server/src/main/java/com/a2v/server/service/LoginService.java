package com.a2v.server.service;

import java.util.Map;

public interface LoginService {

    Map<String, Object> login(String username, String password);

    Map<String, Object> refresh(String token);

    Map<String, Object> me(String username);

}
