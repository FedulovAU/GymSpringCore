package gym.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

public record Trainers(@Schema(example = Examples.TRAINERS) List<Trainer> trainers) {
}
