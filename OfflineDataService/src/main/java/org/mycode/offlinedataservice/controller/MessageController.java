package org.mycode.offlinedataservice.controller;

import jakarta.annotation.Resource;
import org.mycode.common.common.BaseResponse;
import org.mycode.common.common.ResultUtils;
import org.mycode.common.model.vo.MessageResponse;
import org.mycode.offlinedataservice.model.dto.HistoryMessageRequest;
import org.mycode.offlinedataservice.model.dto.OfflineMessageRequest;
import org.mycode.offlinedataservice.model.dto.SessionSummaryRequest;
import org.mycode.offlinedataservice.service.MessageService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/message")
public class MessageController {

    @Resource
    private MessageService messageService;

    /**
     * 获取离线消息（用户上线后调用）
     *
     * @return Map<sessionId, List<消息>>
     */
    @PostMapping("/offline")
    public BaseResponse<Map<Long, List<MessageResponse>>> getOfflineMessages(
            @RequestBody OfflineMessageRequest request) {
        return ResultUtils.success(messageService.getOfflineMessages(request));
    }

    /**
     * 获取历史消息（往上翻页）
     */
    @PostMapping("/history")
    public BaseResponse<List<MessageResponse>> getHistoryMessages(
            @RequestBody HistoryMessageRequest request) {
        return ResultUtils.success(messageService.getHistoryMessages(request));
    }

    @PostMapping("/summary")
    public BaseResponse<String> chatSummary(@RequestBody SessionSummaryRequest sessionSummaryRequest) {
        return ResultUtils.success(messageService.getSummary(sessionSummaryRequest));
    }
}