package com.lostfound.backend.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.lostfound.backend.ai.AiClient;
import com.lostfound.backend.ai.MatchTaskPublisher;
import com.lostfound.backend.auth.UserContext;
import com.lostfound.backend.auth.UserContext.LoginUser;
import com.lostfound.backend.common.BusinessException;
import com.lostfound.backend.dto.SeekPostDtos.MatchView;
import com.lostfound.backend.entity.MatchRecord;
import com.lostfound.backend.entity.SeekPost;
import com.lostfound.backend.repository.LostItemRepository;
import com.lostfound.backend.repository.MatchRecordRepository;
import com.lostfound.backend.repository.SeekPostRepository;
import com.lostfound.backend.repository.SysUserRepository;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SeekPostServiceTest {

    private SeekPostRepository seekPostRepository;
    private MatchRecordRepository matchRecordRepository;
    private SeekPostService service;

    @BeforeEach
    void setUp() {
        seekPostRepository = mock(SeekPostRepository.class);
        matchRecordRepository = mock(MatchRecordRepository.class);
        service = new SeekPostService(
                seekPostRepository,
                mock(SysUserRepository.class),
                mock(LostItemRepository.class),
                matchRecordRepository,
                mock(MatchTaskPublisher.class),
                mock(AiClient.class));
        UserContext.set(new LoginUser(1L, "owner", "USER"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    private SeekPost post() {
        SeekPost post = new SeekPost();
        post.setId(10L);
        post.setUserId(1L);
        post.setTitle("寻找水杯");
        post.setDescription("水杯");
        post.setStatus("SEARCHING");
        return post;
    }

    private MatchRecord record() {
        MatchRecord record = new MatchRecord();
        record.setId(5L);
        record.setSeekPostId(10L);
        record.setLostItemId(88L);
        record.setScore(new BigDecimal("90.00"));
        record.setReason("名称相符");
        record.setSource("hybrid");
        record.setCreatedAt(LocalDateTime.now());
        return record;
    }

    @Test
    void ownerCanSubmitFeedback() {
        MatchRecord record = record();
        when(seekPostRepository.findById(10L)).thenReturn(Optional.of(post()));
        when(matchRecordRepository.findById(5L)).thenReturn(Optional.of(record));
        when(matchRecordRepository.findBySeekPostIdOrderByScoreDesc(10L)).thenReturn(List.of(record));

        MatchView view = service.feedback(10L, 5L, "useful");

        assertEquals("USEFUL", view.feedback());
        assertEquals("USEFUL", record.getFeedback());
        verify(matchRecordRepository).save(record);
    }

    @Test
    void strangerCannotSubmitFeedback() {
        UserContext.set(new LoginUser(2L, "stranger", "USER"));
        when(seekPostRepository.findById(10L)).thenReturn(Optional.of(post()));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.feedback(10L, 5L, "USEFUL"));
        assertEquals(403, ex.getCode());
    }

    @Test
    void rejectsUnknownFeedbackValueAndWrongMatch() {
        MatchRecord record = record();
        when(seekPostRepository.findById(10L)).thenReturn(Optional.of(post()));
        when(matchRecordRepository.findById(5L)).thenReturn(Optional.of(record));

        BusinessException badValue = assertThrows(BusinessException.class, () -> service.feedback(10L, 5L, "MAYBE"));
        assertEquals(400, badValue.getCode());

        record.setSeekPostId(99L);
        BusinessException wrongMatch = assertThrows(BusinessException.class, () -> service.feedback(10L, 5L, "USEFUL"));
        assertEquals(400, wrongMatch.getCode());
    }
}
