package com.loadloop.dto;

import com.loadloop.entity.Load;

/**
 * View model combining a Load with dynamic matching metadata for a Truck Owner.
 */
public record LoadCardView(
        Load load,
        int matchScore,
        String matchReason,
        boolean eligible
) {
}
