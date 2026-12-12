package de.spricom.zaster2.entities;

import lombok.*;

import java.io.Serializable;
import java.time.Instant;

/**
 * Primary key of {@link OkxFuturePositionEntity}. OKX reuses a {@code posId} until 30 days after the last full
 * close, so a position is identified by its id together with its creation time.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class OkxFuturePositionId implements Serializable {
    private Long posId;
    private Instant createdAt;
}
