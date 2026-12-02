package com.sebatrejo.resem.backend.api;

import com.sebatrejo.resem.backend.service.ReservationService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/recintos")
public class RecintoController {

    private final ReservationService reservationService;

    public RecintoController(ReservationService reservationService) {
        this.reservationService = reservationService;
    }

    @GetMapping
    public List<RecintoResponse> list() {
        return reservationService.listRecintos();
    }

    @GetMapping("/{id}")
    public RecintoResponse get(@PathVariable String id) {
        return reservationService.getRecinto(id);
    }

    @GetMapping("/{id}/disponibilidad")
    public RecintoDisponibilidadResponse availability(
            @PathVariable String id,
            @RequestParam String desde,
            @RequestParam String hasta
    ) {
        return reservationService.getRecintoAvailability(id, desde, hasta);
    }
}