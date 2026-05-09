package com.chronos.JobService.dto;

import com.chronos.JobService.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@NoArgsConstructor
@AllArgsConstructor
@Setter
@Getter
public class UserEntity {
    private Long userId;
    private String name;
    private String email;
    private Role role;
    private String password;
    private boolean verified; // renamed from isVerified to avoid getter name issues
}
