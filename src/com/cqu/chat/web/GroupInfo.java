package com.cqu.chat.web;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 群组信息模型。
 */
public class GroupInfo {
    private final String groupId;
    private final String groupName;
    private final String creator;
    private final Set<String> members = Collections.synchronizedSet(new LinkedHashSet<>());

    public GroupInfo(String groupId, String groupName, String creator, List<String> initialMembers) {
        this.groupId = groupId;
        this.groupName = groupName;
        this.creator = creator;
        this.members.add(creator);
        if (initialMembers != null) {
            this.members.addAll(initialMembers);
        }
    }

    public String getGroupId() {
        return groupId;
    }

    public String getGroupName() {
        return groupName;
    }

    public String getCreator() {
        return creator;
    }

    public boolean hasMember(String username) {
        return members.contains(username);
    }

    public boolean removeMember(String username) {
        return members.remove(username);
    }

    public List<String> getMembersSnapshot() {
        synchronized (members) {
            return new ArrayList<>(members);
        }
    }

    public int size() {
        return members.size();
    }
}
