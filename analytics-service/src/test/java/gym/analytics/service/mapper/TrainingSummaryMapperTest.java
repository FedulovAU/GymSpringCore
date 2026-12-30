package gym.analytics.service.mapper;

import gym.analytics.enums.ActionType;
import gym.analytics.dto.request.TrainingEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainingSummaryMapperTest {
    private TrainingSummaryMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new TrainingSummaryMapper();
    }

    private static TrainingEvent event(String firstName, boolean isActive) {
        return new TrainingEvent(
                "Anna_Lee",
                firstName,
                "Lee",
                isActive,
                LocalDateTime.of(2030, 1, 15, 18, 0),
                45,
                ActionType.ADD);
    }

    @Test
    void toTrainerSummaryEntity_event_copiesTrainerProfileAndLeavesTotalsEmpty() {
        var summary = mapper.toTrainerSummaryEntity(event("Anna", true));

        assertEquals("Anna_Lee", summary.getUsername());
        assertEquals("Anna", summary.getFirstName());
        assertEquals("Lee", summary.getLastName());
        assertTrue(summary.isActive());
        assertTrue(summary.getDurationMinutes().isEmpty());
    }

    @Test
    void updateProfile_renamedAndDeactivatedTrainer_overwritesProfileAndKeepsUsername() {
        var summary = mapper.toTrainerSummaryEntity(event("Anna", true));

        mapper.updateProfile(summary, event("Anne", false));

        assertEquals("Anna_Lee", summary.getUsername());
        assertEquals("Anne", summary.getFirstName());
        assertFalse(summary.isActive());
    }
}
