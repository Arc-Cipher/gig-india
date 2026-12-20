package com.gigindia.app.identity.dto;

import com.gigindia.app.identity.domain.Role;
import com.gigindia.app.identity.domain.User;
import lombok.Getter;

@Getter
public class UserResponse {

    private final Long id;
    private final String email;
    private final String fullName;
    private final String phone;
    private final String avatarUrl;
    private final Role role;

    public UserResponse(User user) {
        this.id = user.getId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.phone = user.getPhone();
        this.avatarUrl = user.getAvatarUrl();
        this.role = user.getRole();
    }
}
