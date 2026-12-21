package gym.configuration.openapi;

import io.swagger.v3.oas.annotations.media.Schema;

import java.net.URI;

@Schema(description = ApiDescriptions.PROBLEM)
public record Problem(
        @Schema(description = ApiDescriptions.PROBLEM_TYPE)
        URI type,

        @Schema(description = ApiDescriptions.PROBLEM_TITLE)
        String title,

        @Schema(description = ApiDescriptions.PROBLEM_STATUS)
        int status,

        @Schema(description = ApiDescriptions.PROBLEM_DETAIL)
        String detail,

        @Schema(description = ApiDescriptions.PROBLEM_INSTANCE)
        URI instance,

        @Schema(description = ApiDescriptions.TRACE_ID, example = "5130ce0d-9d30-47c3-9296-312f816c8792")
        String traceId) {
}
