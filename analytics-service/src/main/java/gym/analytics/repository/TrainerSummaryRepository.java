package gym.analytics.repository;

import gym.analytics.data.TrainerSummaryEntity;
import gym.analytics.data.storage.TrainerSummaryStorage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.time.Month;
import java.time.Year;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Slf4j
@Repository
public class TrainerSummaryRepository {
    private final TrainerSummaryStorage storage;

    public TrainerSummaryRepository(TrainerSummaryStorage storage) {
        this.storage = storage;
    }

    public TrainerSummaryEntity save(TrainerSummaryEntity summary) {
        return storage.computeIfAbsent(summary.getUsername(), username -> summary);
    }

    public Optional<TrainerSummaryEntity> findByUsername(String username) {
        return storage.get(username);
    }

    public long addDurationMinutes(TrainerSummaryEntity summary, Year year, Month month, long minutes) {
        var total = summary.getDurationMinutes()
                .computeIfAbsent(year, presentYear -> new ConcurrentHashMap<>())
                .computeIfAbsent(month, presentMonth -> new AtomicLong());

        var previous = total.getAndAccumulate(minutes, (current, delta) -> Math.max(0, current + delta));
        if (previous + minutes < 0) {
            log.warn("Deduction exceeds the recorded total, truncated to zero, year={}, month={}, minutes={}.",
                    year, month, minutes);
        }

        return Math.max(0, previous + minutes);
    }
}
