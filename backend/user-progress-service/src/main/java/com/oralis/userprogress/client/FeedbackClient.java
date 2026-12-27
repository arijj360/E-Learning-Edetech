package com.oralis.userprogress.client;

import com.oralis.userprogress.dto.FeedbackDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "feedback-service")
public interface FeedbackClient {

    @GetMapping("/api/feedbacks/user/{userId}")
    List<FeedbackDto> getFeedbacksByUserId(@PathVariable("userId") Long userId);

    /**
     * Synchronous relation: when a user is deleted, his feedbacks are removed immediately.
     */
    @DeleteMapping("/api/feedbacks/user/{userId}")
    void deleteFeedbacksByUserId(@PathVariable("userId") Long userId);
}
