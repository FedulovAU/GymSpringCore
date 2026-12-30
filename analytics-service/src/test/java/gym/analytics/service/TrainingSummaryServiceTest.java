package gym.analytics.service;

import gym.analytics.data.TrainerSummaryEntity;
import gym.analytics.dto.request.TrainingEvent;
import gym.analytics.dto.request.TrainingEvents;
import gym.analytics.enums.ActionType;
import gym.analytics.repository.TrainerSummaryRepository;
import gym.analytics.service.exception.SummaryNotFoundException;
import gym.analytics.service.mapper.TrainingSummaryMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.time.Month;
import java.time.Year;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TrainingSummaryServiceTest {
    private static final String USERNAME = "Anna_Lee";
    private static final int DURATION = 45;

    @Mock
    private TrainerSummaryRepository trainerSummaryRepository;

    private TrainingSummaryService service;

    @BeforeEach
    void setUp() {
        service = new TrainingSummaryService(trainerSummaryRepository, new TrainingSummaryMapper());
    }

    private static TrainingEvent event(ActionType actionType) {
        return new TrainingEvent(
                USERNAME,
                "Anna",
                "Lee",
                true,
                LocalDateTime.of(2030, 1, 15, 18, 0),
                DURATION,
                actionType);
    }

    @Test
    void recordTraining_addAction_savesSummaryAndAddsTheDuration() {
        when(trainerSummaryRepository.save(any())).then(returnsFirstArg());

        service.recordTraining(event(ActionType.ADD));

        verify(trainerSummaryRepository).save(argThat((TrainerSummaryEntity summary) ->
                summary.getUsername().equals(USERNAME) && summary.getFirstName().equals("Anna")));
        verify(trainerSummaryRepository).addDurationMinutes(
                any(), eq(Year.of(2030)), eq(Month.JANUARY), eq((long) DURATION));
        verify(trainerSummaryRepository, never()).findByUsername(any());
    }

    @Test
    void recordTraining_deleteActionForKnownTrainer_subtractsTheDuration() {
        var stored = new TrainerSummaryEntity();
        stored.setUsername(USERNAME);
        when(trainerSummaryRepository.findByUsername(USERNAME)).thenReturn(Optional.of(stored));
        when(trainerSummaryRepository.save(any())).thenReturn(stored);

        service.recordTrainings(new TrainingEvents(List.of(event(ActionType.DELETE))));

        verify(trainerSummaryRepository).findByUsername(USERNAME);
        verify(trainerSummaryRepository).addDurationMinutes(
                eq(stored), eq(Year.of(2030)), eq(Month.JANUARY), eq((long) -DURATION));
    }

    @Test
    void recordTraining_deleteActionForUnknownTrainer_throwsAndRecordsNothing() {
        when(trainerSummaryRepository.findByUsername(USERNAME)).thenReturn(Optional.empty());
        var event = event(ActionType.DELETE);

        assertThrows(SummaryNotFoundException.class, () -> service.recordTraining(event));

        verify(trainerSummaryRepository).findByUsername(USERNAME);
        verify(trainerSummaryRepository, never()).save(any());
        verify(trainerSummaryRepository, never()).addDurationMinutes(any(), any(), any(), anyLong());
    }
}
