package de.faridzaid.kreditantrag.loanapplication;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** Same limits as {@link CreateLoanApplicationRequest}, plus the version the client last read. */
public record UpdateLoanApplicationRequest(
        @NotBlank @Size(min = 2, max = 120) String applicantName,
        @NotNull @DecimalMin("1000.00") @DecimalMax("1000000.00") @Digits(integer = 7, fraction = 2) BigDecimal amount,
        @NotNull @Min(6) @Max(360) Integer termMonths,
        @NotNull LoanPurpose purpose,
        @NotNull Long version) {
}
