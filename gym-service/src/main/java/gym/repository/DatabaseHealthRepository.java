package gym.repository;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DatabaseHealthRepository {

    private final JdbcTemplate jdbcTemplate;

    public DatabaseHealthRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public List<String> findTableNames() {
        return jdbcTemplate.queryForList(
                "select table_name from information_schema.tables where table_schema = current_schema()",
                String.class);
    }

    public long countTrainingTypes() {
        return jdbcTemplate.queryForObject("select count(*) from training_type", Long.class);
    }

    public void ping() {
        jdbcTemplate.execute("select 1");
    }
}
