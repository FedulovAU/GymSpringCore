package gym.dto.request;

import java.time.LocalDate;

public interface Period {
    LocalDate fromDate();

    LocalDate toDate();
}
