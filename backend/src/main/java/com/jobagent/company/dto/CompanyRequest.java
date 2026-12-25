
package com.jobagent.company.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CompanyRequest(

        @NotBlank(message = "Company name is required")
        @Size(max = 150, message = "Company name must not exceed 150 characters")
        String name,

        @Size(max = 500)
        @Pattern(
                regexp = "^(https?://)?([\\w-]+\\.)+[\\w-]{2,}(:\\d+)?(/.*)?$",
                message = "Invalid company website URL"
        )
        String website,

        @Size(max = 1000)
        String description,

        @Size(max = 150)
        String industry,

        @Size(max = 100)
        String location,

        @Size(max = 500)
        @Pattern(
                regexp = "^(https?://)?([\\w-]+\\.)+[\\w-]{2,}(:\\d+)?(/.*)?$",
                message = "Invalid logo URL"
        )
        String logoUrl
) {}
