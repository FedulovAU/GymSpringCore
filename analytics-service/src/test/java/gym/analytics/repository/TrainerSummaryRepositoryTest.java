package gym.analytics.repository;

import gym.analytics.data.TrainerSummaryEntity;
import gym.analytics.data.storage.TrainerSummaryStorage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Month;
import java.time.Year;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerSummaryRepositoryTest {
    private TrainerSummaryRepository repository;

    @BeforeEach
    void setUp() {
        repository = new TrainerSummaryRepository(new TrainerSummaryStorage());
    }

    private static TrainerSummaryEntity summary(String username) {
        var summary = new TrainerSummaryEntity();
        summary.setUsername(username);
        summary.setFirstName("Anna");
        summary.setLastName("Lee");
        summary.setActive(true);
        return summary;
    }

    @Test
    void save_sameUsernameTwice_keepsTheStoredInstanceWithItsTotals() {
        var stored = repository.save(summary("Anna_Lee"));
        repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, 45);

        var again = repository.save(summary("Anna_Lee"));

        assertSame(stored, again);
        assertEquals(45, again.getDurationMinutes().get(Year.of(2030)).get(Month.JANUARY).get());
    }

    @Test
    void addDurationMinutes_addThenDeleteInSameMonth_accumulatesIntoOneTotal() {
        var stored = repository.save(summary("Anna_Lee"));

        repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, 45);
        repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, 30);
        var total = repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, -45);

        assertEquals(30, total);
        assertEquals(1, stored.getDurationMinutes().size());
        assertTrue(repository.findByUsername("Anna_Lee").isPresent());
    }

    @Test
    void addDurationMinutes_deductionExceedsTheRecordedTotal_truncatesToZero() {
        var stored = repository.save(summary("Anna_Lee"));
        repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, 60);

        var total = repository.addDurationMinutes(stored, Year.of(2030), Month.JANUARY, -120);

        assertEquals(0, total);
        assertEquals(0, stored.getDurationMinutes().get(Year.of(2030)).get(Month.JANUARY).get());
    }
}
