package org.mycode.offlinedataservice.service;

import org.mycode.common.model.dto.MessageRequest;
import org.mycode.common.model.vo.MessageResponse;
import org.mycode.offlinedataservice.model.dto.HistoryMessageRequest;
import org.mycode.offlinedataservice.model.dto.OfflineMessageRequest;
import org.mycode.offlinedataservice.model.dto.SessionSummaryRequest;

import java.util.List;
import java.util.Map;

public interface MessageService {

    void saveMessageToMySQL(MessageRequest messageRequest);

    Map<Long, List<MessageResponse>> getOfflineMessages(OfflineMessageRequest request);

    /**
     * 获取历史消息（冷热融合查询）
     */
    List<MessageResponse> getHistoryMessages(HistoryMessageRequest request);

    String getSummary(SessionSummaryRequest sessionSummaryRequest);
}
