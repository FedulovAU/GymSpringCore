package gym.analytics.repository;

import gym.analytics.data.TrainerSummaryEntity;
import gym.analytics.data.storage.TrainerSummaryStorage;
import org.springframework.stereotype.Repository;

import java.time.Month;
import java.time.Year;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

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
        return summary.getDurationMinutes()
                .computeIfAbsent(year, presentYear -> new ConcurrentHashMap<>())
                .computeIfAbsent(month, presentMonth -> new AtomicLong())
                .addAndGet(minutes);
    }
}
