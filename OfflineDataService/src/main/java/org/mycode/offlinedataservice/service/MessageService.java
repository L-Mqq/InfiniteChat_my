package org.mycode.offlinedataservice.service;

import org.mycode.common.model.dto.MessageRequest;

public interface MessageService {

    void saveMessageToMySQL(MessageRequest messageRequest);
}
