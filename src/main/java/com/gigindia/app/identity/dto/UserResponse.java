package com.gigindia.app.identity.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.gigindia.app.identity.domain.Role;
import com.gigindia.app.identity.domain.User;
import lombok.Getter;

@Getter
@JsonInclude(JsonInclude.Include.NON_NULL)
public class UserResponse {

    private final Long id;
    private final String email;
    private final String fullName;
    private final String phone;
    private final String avatarUrl;
    private final Role role;

    public UserResponse(User user) {
        this(user, true);
    }

    public UserResponse(User user, boolean includePrivateContact) {
        this.id = user.getId();
        this.email = includePrivateContact ? user.getEmail() : null;
        this.fullName = user.getFullName();
        this.phone = includePrivateContact ? user.getPhone() : null;
        this.avatarUrl = user.getAvatarUrl();
        this.role = user.getRole();
    }

    public static UserResponse publicView(User user) {
        return new UserResponse(user, false);
    }
}
