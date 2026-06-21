package com.trace.server.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
public class UsersFile {

    private long nextId = 1;
    private List<UserRecord> users = new ArrayList<>();
}
