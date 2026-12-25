package org.mycode.offlinedataservice.service;

import org.mycode.common.model.dto.MessageRequest;
import org.mycode.common.model.vo.MessageResponse;
import org.mycode.offlinedataservice.model.dto.OfflineMessageRequest;

import java.util.List;
import java.util.Map;

public interface MessageService {

    void saveMessageToMySQL(MessageRequest messageRequest);

    Map<Long, List<MessageResponse>> getOfflineMessages(OfflineMessageRequest request);
}
