package com.company.enrollment.users.dto.out;

import com.company.enrollment.users.domain.Users;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserGetResponse {
    private Long id;
    private String username;

    public static UserGetResponse from(Users user) {
        return UserGetResponse.builder()
                .id(user.getId())
                .username(user.getUsername())
                .build();
    }
}
