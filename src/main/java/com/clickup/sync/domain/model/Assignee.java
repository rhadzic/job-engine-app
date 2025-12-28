package com.clickup.sync.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Domain value object representing a task assignee.
 */
@Data
@NoArgsConstructor
public class Assignee {
    private String userId;
    private String username;
    private String email;

    public Assignee(String userId, String username, String email) {
        this.userId = userId;
        this.username = username;
        this.email = email;
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private String userId;
        private String username;
        private String email;

        public Builder userId(String userId) {
            this.userId = userId;
            return this;
        }

        public Builder username(String username) {
            this.username = username;
            return this;
        }

        public Builder email(String email) {
            this.email = email;
            return this;
        }

        public Assignee build() {
            return new Assignee(userId, username, email);
        }
    }
}


