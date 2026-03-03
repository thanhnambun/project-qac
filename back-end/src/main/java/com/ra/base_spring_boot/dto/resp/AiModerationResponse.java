package com.ra.base_spring_boot.dto.resp;

import lombok.*;

@Getter
@Setter
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AiModerationResponse {
    private boolean isToxic;
    private String reason;
}
