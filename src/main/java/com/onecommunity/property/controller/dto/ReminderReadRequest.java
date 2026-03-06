package com.onecommunity.property.controller.dto;

import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class ReminderReadRequest {
    private List<Long> reminderIds;
}
