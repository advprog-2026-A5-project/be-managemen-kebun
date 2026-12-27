package id.ac.ui.cs.advprog.kebun.dto;

import id.ac.ui.cs.advprog.kebun.model.Kebun;

import java.util.Optional;

// kebunId is part of the contract with the other services but kebun has no separate id yet, so it is always null.
public record SupirKebunAssignmentResponse(
        Long supirId, String kebunId, String kebunCode, String kebunName, boolean active) {

    public static SupirKebunAssignmentResponse of(Long supirId, Optional<Kebun> kebun) {
        return new SupirKebunAssignmentResponse(
                supirId,
                null,
                kebun.map(Kebun::code).orElse(null),
                kebun.map(Kebun::name).orElse(null),
                kebun.isPresent());
    }
}
