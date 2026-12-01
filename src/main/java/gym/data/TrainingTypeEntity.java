package gym.data;

import gym.enums.TrainingType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.Immutable;

import java.util.Objects;

@Entity
@Immutable
@Table(name = "training_type", uniqueConstraints = {
        @UniqueConstraint(name = "uq_training_type_name", columnNames = {"training_type_name"})
})
@NoArgsConstructor
@Getter
@Setter
public class TrainingTypeEntity {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "training_type_name", nullable = false, length = 255)
    private TrainingType trainingType;

    @Override
    public int hashCode() {
        return Objects.hash(trainingType);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof TrainingTypeEntity other)) {
            return false;
        }

        return trainingType.equals(other.getTrainingType());
    }
}
