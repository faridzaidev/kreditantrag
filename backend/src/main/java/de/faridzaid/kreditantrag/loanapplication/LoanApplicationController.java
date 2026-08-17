package de.faridzaid.kreditantrag.loanapplication;

import de.faridzaid.kreditantrag.security.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/api/v1/loan-applications")
public class LoanApplicationController {

    private final LoanApplicationService service;
    private final CurrentUserProvider currentUser;

    public LoanApplicationController(LoanApplicationService service, CurrentUserProvider currentUser) {
        this.service = service;
        this.currentUser = currentUser;
    }

    @PostMapping
    public ResponseEntity<LoanApplicationResponse> create(@Valid @RequestBody CreateLoanApplicationRequest request) {
        var created = service.create(request, currentUser.get());
        var location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    public PageResponse<LoanApplicationResponse> list(
            @RequestParam(required = false) LoanApplicationStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return service.list(status, page, size, currentUser.get());
    }

    @GetMapping("/{id}")
    public LoanApplicationResponse get(@PathVariable UUID id) {
        return service.get(id, currentUser.get());
    }

    @PutMapping("/{id}")
    public LoanApplicationResponse update(@PathVariable UUID id,
                                          @Valid @RequestBody UpdateLoanApplicationRequest request) {
        return service.update(id, request, currentUser.get());
    }

    @PostMapping("/{id}/transitions")
    public LoanApplicationResponse transition(@PathVariable UUID id, @Valid @RequestBody TransitionRequest request) {
        return service.transition(id, request, currentUser.get());
    }

    @GetMapping("/{id}/history")
    public List<StatusHistoryResponse> history(@PathVariable UUID id) {
        return service.history(id);
    }
}
