package gym.analytics.data.storage;

import gym.analytics.data.TrainerSummaryEntity;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

@Component
public class TrainerSummaryStorage {
    private final ConcurrentHashMap<String, TrainerSummaryEntity> items = new ConcurrentHashMap<>();

    public TrainerSummaryEntity computeIfAbsent(
            String username,
            Function<String, TrainerSummaryEntity> factory) {
        return items.computeIfAbsent(username, factory);
    }

    public Optional<TrainerSummaryEntity> get(String username) {
        return Optional.ofNullable(items.get(username));
    }
}
