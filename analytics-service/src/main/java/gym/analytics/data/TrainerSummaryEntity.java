package gym.analytics.data;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Month;
import java.time.Year;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@NoArgsConstructor
@Getter
@Setter
public class TrainerSummaryEntity {
    private final Map<Year, Map<Month, AtomicLong>> durationMinutes = new ConcurrentHashMap<>();

    private volatile String username;

    private volatile String firstName;

    private volatile String lastName;

    private volatile boolean active;
}
