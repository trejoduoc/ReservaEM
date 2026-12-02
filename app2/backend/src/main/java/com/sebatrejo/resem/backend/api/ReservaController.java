package com.sebatrejo.resem.backend.api;

import com.sebatrejo.resem.backend.security.AuthenticatedUser;
import com.sebatrejo.resem.backend.service.ReservationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/reservas")
public class ReservaController {

    private final ReservationService reservationService;

    public ReservaController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<ReservaResponse> list(@AuthenticationPrincipal AuthenticatedUser user) {
        return reservationService.listReservations(user);
    }

    @GetMapping("/{id}")
    public ReservaResponse get(@PathVariable String id, @AuthenticationPrincipal AuthenticatedUser user) {
        return reservationService.getReservation(id, user);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ReservaResponse create(
            @Valid @RequestBody ReservaRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return reservationService.createReservation(request, user);
    }

    @PatchMapping("/{id}/estado")
    public ReservaResponse changeStatus(
            @PathVariable String id,
            @Valid @RequestBody ReservaStatusRequest request,
            @AuthenticationPrincipal AuthenticatedUser user
    ) {
        return reservationService.changeStatus(id, request.estado(), user);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable String id, @AuthenticationPrincipal AuthenticatedUser user) {
        reservationService.deleteReservation(id, user);
    }
}