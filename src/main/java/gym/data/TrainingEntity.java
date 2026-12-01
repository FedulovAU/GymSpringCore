package gym.data;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "training")
@NoArgsConstructor
@Getter
@Setter
public class TrainingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false, updatable = false)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "trainee_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_training_trainee"))
    @OnDelete(action = OnDeleteAction.CASCADE)
    private TraineeEntity trainee;

    @ManyToOne(optional = false)
    @JoinColumn(name = "trainer_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_training_trainer"))
    @OnDelete(action = OnDeleteAction.RESTRICT)
    private TrainerEntity trainer;

    @Column(name = "training_name", nullable = false, length = 255)
    private String trainingName;

    @ManyToOne(optional = false)
    @JoinColumn(name = "training_type_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_training_type"))
    @OnDelete(action = OnDeleteAction.RESTRICT)
    private TrainingTypeEntity trainingType;

    @Column(name = "training_date", nullable = false)
    private LocalDateTime trainingDate;

    @Column(name = "training_duration", nullable = false)
    private int trainingDurationMinutes;

    @Override
    public int hashCode() {
        return Objects.hash(trainee, trainer, trainingDate, trainingType, trainingDurationMinutes);
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof TrainingEntity other)) {
            return false;
        }

        return trainee.equals(other.getTrainee()) &&
                trainer.equals(other.getTrainer()) &&
                trainingDate.equals(other.getTrainingDate()) &&
                trainingType.equals(other.getTrainingType()) &&
                trainingDurationMinutes == other.getTrainingDurationMinutes();
    }
}
